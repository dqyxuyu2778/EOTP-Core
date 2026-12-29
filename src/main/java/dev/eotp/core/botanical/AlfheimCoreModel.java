package dev.eotp.core.botanical;

import dev.eotp.core.EOTPCore;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/** Model data is local to a chunk rebuild. Geometry and sprite references expire at the next bake. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class AlfheimCoreModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<Joint> JOIN = new ModelProperty<>();
    private static final ChunkRenderTypeSet LAYERS = ChunkRenderTypeSet.of(RenderType.solid(), RenderType.cutout());
    private final Map<Decal,List<BakedQuad>> faces = new ConcurrentHashMap<>();
    private final boolean active;
    private final Direction.Axis locked;
    private record Joint(BlockState veneer, Direction.Axis across, String family) {}
    private record Decal(String family,Direction face) {}

    private AlfheimCoreModel(BakedModel original, String variant) {
        super(original);
        active = variant.contains("state=on_");
        locked = !active ? null : variant.contains("on_z") ? Direction.Axis.X : Direction.Axis.Z;
    }

    @SubscribeEvent public static void bake(ModelEvent.ModifyBakingResult event) {
        event.getModels().replaceAll((id,model) -> id.id().toString().equals("botania:alfheim_portal")
                && id.variant().contains("state=") ? new AlfheimCoreModel(model,id.variant()) : model);
    }

    public static String family(BlockState state) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        var style = GatewayStyle.veneer(key);
        if (style != null) return style.name();
        if (!"botania".equals(key.getNamespace())) return null;
        String path = key.getPath();
        if (path.contains("livingwood") && (path.endsWith("_log") || path.endsWith("livingwood"))) return "living";
        if (path.contains("dreamwood") && (path.endsWith("_log") || path.endsWith("dreamwood"))) return "dream";
        return null;
    }

    static ModelData preview(BlockState veneer) {
        var material = family(veneer);
        return material == null ? ModelData.EMPTY : ModelData.builder().with(JOIN,new Joint(veneer, Direction.Axis.X, material)).build();
    }

    private static Joint pair(BlockAndTintGetter view,BlockPos pos,Direction dir) {
        var left = view.getBlockState(pos.relative(dir));
        var right = view.getBlockState(pos.relative(dir.getOpposite()));
        if (left.getBlock() != right.getBlock()) return null;
        String family = family(left);
        if (family == null) return null;
        return new Joint(left, dir.getAxis(), family);
    }
    @Override public ModelData getModelData(BlockAndTintGetter view,BlockPos pos,BlockState state,ModelData data) {
        var base = super.getModelData(view,pos,state,data);
        var joint = locked == Direction.Axis.Z ? null : pair(view,pos,Direction.EAST);
        if (joint == null && locked != Direction.Axis.X) joint = pair(view,pos,Direction.SOUTH);
        return joint == null ? base : base.derive().with(JOIN,joint).build();
    }
    @Override public ChunkRenderTypeSet getRenderTypes(BlockState state,RandomSource rand,ModelData data) {
        return data.has(JOIN) ? LAYERS : super.getRenderTypes(state,rand,data);
    }

    @Override public List<BakedQuad> getQuads(BlockState state,Direction face,RandomSource rand,ModelData data,RenderType type) {
        var joint = data.get(JOIN);
        if (joint == null) return super.getQuads(state,face,rand,data,type);
        boolean rune = face != null && face.getAxis().isHorizontal() && face.getAxis() != joint.across;
        if (type == RenderType.cutout()) return rune ? decal(joint.family,face,state) : List.of();
        if (type != null && type != RenderType.solid()) return List.of();
        var model = Minecraft.getInstance().getBlockRenderer().getBlockModel(joint.veneer);
        var quads = model.getQuads(joint.veneer,face,rand,ModelData.EMPTY,null);
        if (type != null || !rune) return quads;
        var both = new ArrayList<>(quads);
        both.addAll(decal(joint.family,face,state));
        return both;
    }

    private List<BakedQuad> decal(String family, Direction face, BlockState state) {
        return faces.computeIfAbsent(new Decal(family,face), key -> {
            var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                    .apply(EOTPCore.id("block/alfheim_core/" + family + (active ? "_active" : "")));
            var overlay = new ArrayList<BakedQuad>();
            for (var quad : originalModel.getQuads(state,face,RandomSource.create(0L),ModelData.EMPTY,null)) {
                var data = quad.getVertices().clone();
                int stride = data.length / 4;
                for (int i=0; i<data.length; i+=stride) {
                    float x=Float.intBitsToFloat(data[i]), y=Float.intBitsToFloat(data[i+1]), z=Float.intBitsToFloat(data[i+2]);
                    float u = switch(face) {
                        case NORTH -> 1-x;
                        case EAST -> 1-z;
                        case WEST -> z;
                        default -> x;
                    };
                    data[i] = Float.floatToRawIntBits(x+face.getStepX()*.0015f);
                    data[i+2] = Float.floatToRawIntBits(z+face.getStepZ()*.0015f);
                    data[i+4] = Float.floatToRawIntBits(sprite.getU(u));
                    data[i+5] = Float.floatToRawIntBits(sprite.getV(1-y));
                    if (active) data[i+6] = 0xF000F0;
                }
                overlay.add(new BakedQuad(data,-1,face,sprite,!active,!active));
            }
            return List.copyOf(overlay);
        });
    }
}
