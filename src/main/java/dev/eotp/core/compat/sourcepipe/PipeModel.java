package dev.eotp.core.compat.sourcepipe;

import dev.eotp.core.EOTPCore;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.List;

/** A chunk-build-time override of the six straight arms. The multipart hub remains the original model. */
@EventBusSubscriber(modid = EOTPCore.MOD_ID, value = Dist.CLIENT)
public final class PipeModel extends BakedModelWrapper<BakedModel> {
    private static final ModelResourceLocation PULL = endpoint("pull"), PUSH = endpoint("push");
    private static final Direction[] SIDES = Direction.values();
    private final Meshes valves;

    private static ModelResourceLocation endpoint(String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(
                EOTPCore.MOD_ID, "block/source_pipe/" + name));
    }

    @SubscribeEvent public static void register(ModelEvent.RegisterAdditional event) {
        if (!ModList.get().isLoaded("ars_nouveau")) return;
        event.register(PULL);
        event.register(PUSH);
    }

    @SubscribeEvent public static void bake(ModelEvent.ModifyBakingResult event) {
        if (!ModList.get().isLoaded("ars_nouveau")) return;
        var models = event.getModels();
        var pull = models.get(PULL);
        var push = models.get(PUSH);
        if (pull == null || push == null) return;
        // The two standalone models are baked by NeoForge. Share only this reload's 12 rotations.
        var fresh = new Meshes(pull, push);
        for (var state : SourcePipe.BLOCK.get().getStateDefinition().getPossibleStates()) {
            models.computeIfPresent(BlockModelShaper.stateToModelLocation(state), (id, model) ->
                    new PipeModel(model instanceof PipeModel old ? old.originalModel : model, fresh));
        }
    }

    PipeModel(BakedModel base, BakedModel pull, BakedModel push) { this(base, new Meshes(pull, push)); }
    private PipeModel(BakedModel base, Meshes meshes) { super(base); valves = meshes; }

    private record Meshes(List<List<BakedQuad>> pull, List<List<BakedQuad>> push) {
        Meshes(BakedModel inlet, BakedModel outlet) { this(rotations(inlet), rotations(outlet)); }

        static List<List<BakedQuad>> rotations(BakedModel model) {
            // Unculled north-facing endpoint, same render layer as the shell.
            var north = model.getQuads(null, null, RandomSource.create(0L), ModelData.EMPTY, null);
            List<List<BakedQuad>> result = new ArrayList<>(6);
            for (Direction d : SIDES) {
                var rotation = switch (d) {
                    case DOWN -> BlockModelRotation.X90_Y0;
                    case UP -> BlockModelRotation.X270_Y0;
                    case NORTH -> BlockModelRotation.X0_Y0;
                    case SOUTH -> BlockModelRotation.X0_Y180;
                    case WEST -> BlockModelRotation.X0_Y270;
                    case EAST -> BlockModelRotation.X0_Y90;
                };
                var transform = rotation.getRotation().blockCenterToCorner();
                var convert = QuadTransformers.applying(transform);
                List<BakedQuad> quads = new ArrayList<>(north.size());
                for (BakedQuad q : north) {
                    // process() clones the vertex buffer. Preserve the original material and UVs.
                    var copy = convert.process(q);
                    quads.add(new BakedQuad(copy.getVertices(), q.getTintIndex(), transform.rotateTransform(q.getDirection()),
                            q.getSprite(), q.isShade(), q.hasAmbientOcclusion()));
                }
                result.add(List.copyOf(quads));
            }
            return List.copyOf(result);
        }
    }

    @Override public ModelData getModelData(BlockAndTintGetter view, BlockPos pos, BlockState state, ModelData data) {
        var inherited = super.getModelData(view, pos, state, data);
        var key = data.get(PipeFaces.APPEARANCE);
        return key == null || key.equals(inherited.get(PipeFaces.APPEARANCE)) ? inherited
                : inherited.derive().with(PipeFaces.APPEARANCE, key).build();
    }

    @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random,
                                              ModelData data, RenderType layer) {
        var base = super.getQuads(state, side, random, data, layer);
        Integer key = data.get(PipeFaces.APPEARANCE);
        // The stock arm faces are unculled and occur only on the shell's own render layer.
        if (key == null || side != null || base.isEmpty()) return base;
        int replace = 0;
        for (Direction d : SIDES) {
            PipeMode mode = PipeFaces.mode(key, d);
            if (mode == PipeMode.PULL || mode == PipeMode.PUSH) replace |= 1 << d.ordinal();
        }
        if (replace == 0) return base;
        List<BakedQuad> merged = new ArrayList<>(base.size() + 16);
        int removed = 0;
        for (var quad : base) {
            int arm = armBit(quad);
            if ((arm & replace) == 0) merged.add(quad);
            else removed |= arm;
        }
        // A stale snapshot cannot create an arm absent from this exact multipart state/layer.
        if (removed == 0) return base;
        for (Direction d : SIDES) {
            if ((removed & (1 << d.ordinal())) == 0) continue;
            var rotated = PipeFaces.mode(key,d) == PipeMode.PULL ? valves.pull : valves.push;
            merged.addAll(rotated.get(d.ordinal()));
        }
        return merged;
    }

    // All hub vertices lie in [4,12]^3. A stock lateral arm quad extends strictly beyond
    // the hub on exactly one axis. Use a tolerance for floating-point quarter-turn rounding.
    private static int armBit(BakedQuad quad) {
        int[] data = quad.getVertices();
        for (int v = 0; v < 4; v++) {
            int offset = v * IQuadTransformer.STRIDE + IQuadTransformer.POSITION;
            float x = Float.intBitsToFloat(data[offset]);
            float y = Float.intBitsToFloat(data[offset + 1]);
            float z = Float.intBitsToFloat(data[offset + 2]);
            if (y < .24999f) return 1 << Direction.DOWN.ordinal();
            if (y > .75001f) return 1 << Direction.UP.ordinal();
            if (z < .24999f) return 1 << Direction.NORTH.ordinal();
            if (z > .75001f) return 1 << Direction.SOUTH.ordinal();
            if (x < .24999f) return 1 << Direction.WEST.ordinal();
            if (x > .75001f) return 1 << Direction.EAST.ordinal();
        }
        return 0;
    }
}
