package dev.eotp.core.engraving;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.eotp.core.EOTPCore;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.event.AddPackFindersEvent;

@EventBusSubscriber(modid = EOTPCore.MOD_ID, value = Dist.CLIENT)
public final class EngravingClient implements BlockEntityRenderer<LaserEngraverEntity> {
    private static final ModelResourceLocation HEAD = model("laser_engraver_head");
    private static final ModelResourceLocation EXTENDED_HEAD = model("extended_laser_engraver_head");
    private static final Map<String, ModelResourceLocation> PLATES = new HashMap<>();
    private static ModelResourceLocation model(String name) {
        return ModelResourceLocation.standalone(EOTPCore.id("block/" + name));
    }

    @SubscribeEvent public static void screens(RegisterMenuScreensEvent e) {
        e.register(Circuits.MENU.get(), EngravingScreen::new);
        e.register(Circuits.LASER_MENU.get(), LaserPanel::new);
    }

    @SubscribeEvent public static void maskResources(AddPackFindersEvent event) {
        if (!Circuits.GENERATED_MASKS.isEmpty()) PhotomaskPack.add(event);
    }

    @SubscribeEvent public static void models(ModelEvent.RegisterAdditional e) {
        e.register(HEAD);
        e.register(EXTENDED_HEAD);
        PLATES.clear();
        for (var key : Circuits.TYPES.keySet()) {
            var location = model((Circuits.GENERATED_MASKS.contains(key) ? "generated_mask/" : "photomask_") + key);
            e.register(location);
            PLATES.put(key, location);
        }
    }

    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(Circuits.LASER_ENTITY.get(), context -> new EngravingClient());
        e.registerBlockEntityRenderer(Circuits.EXTENDED_ENTITY.get(), context -> new EngravingClient());
    }

    private static void drawPiece(ModelResourceLocation key, PoseStack pose, MultiBufferSource buffers,
                                  int light, int overlay) {
        var mc = Minecraft.getInstance();
        var model = mc.getModelManager().getModel(key);
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()),
                null, model, 1F, 1F, 1F, light, overlay, ModelData.EMPTY, null);
    }

    @Override public void render(LaserEngraverEntity machine, float partial, PoseStack pose, MultiBufferSource buffers,
                                 int light, int overlay) {
        var facing = machine.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        pose.pushPose();
        pose.translate(.5F, 0F, .5F);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate(-.5F, 0F, -.5F);
        for (int i=0; i<machine.lanes; ++i) {
            pose.pushPose();
            drawLane(machine, i, partial, pose, buffers, light, overlay);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void drawLane(LaserEngraverEntity machine, int lane, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light, int overlay) {
        boolean quad = machine.lanes == 4;
        int base = 4 * lane;
        float cx = quad ? 5F + 6F*(lane%2) : 8F;
        float cz = quad ? 5F + 6F*(lane/2) : 9F;
        float sizeFactor = quad ? .52F : 1F;
        float maskScale = quad ? .28F : .5F;
        var pattern = machine.design(lane);
        var mc = Minecraft.getInstance();
        if (pattern != null) {
            pose.pushPose();
            var model = PLATES.get(pattern.key());
            if (model != null) {
                pose.translate(cx/16F - maskScale/2, (quad?15.25F:15.11F)/16F, (quad?cz:8F)/16F - maskScale/2);
                pose.scale(maskScale,maskScale,maskScale);
                drawPiece(model, pose, buffers, light, overlay);
            } else renderFlat(machine, base + LaserEngraverEntity.MASK, pose, buffers, light, overlay, 15.45F, cx, quad?cz:8F, sizeFactor);
            pose.popPose();
        }

        var stack = machine.displayStack(base + LaserEngraverEntity.BOARD);
        if (!stack.isEmpty()) {
            pose.pushPose();
            var plate = stack.getItem() instanceof net.minecraft.world.item.BlockItem item && item.getBlock() instanceof CircuitBoard b
                    ? b.design : Circuits.external(stack);
            if (plate != null) {
                var size = plate.plate();
                float w = 7.1F / size.width;
                float d = Math.min(w, 6.15F / size.bedDepth);
                pose.translate(cx/16F, 4.78F/16F, cz/16F);
                pose.scale(w * sizeFactor, .247F, d * sizeFactor);
                pose.translate(-.5F, 0, -.5F);
                mc.getBlockRenderer().renderSingleBlock(Circuits.PLACED.get(plate.key()).get().defaultBlockState(), pose,
                        buffers, light, overlay, ModelData.EMPTY, null);
            } else renderFlat(machine, base + LaserEngraverEntity.BOARD, pose, buffers, light, overlay, 5.1F, cx, cz, sizeFactor);
            pose.popPose();
        }

        float dx=0, dz=0;
        boolean active = machine.active(lane) && pattern != null;
        if (active) {
            var motion = pattern.motion();
            float t = Math.min(motion.size() - .0001F, machine.fraction(lane, partial) * motion.size());
            int i = (int)t, segment = motion.get(i);
            int from = segment/25, to = segment%25;
            dx = (Mth.lerp(t-i, from%5, to%5)-2)*1.06F;
            dz = (Mth.lerp(t-i, from/5, to/5)-2)*.87F;
        }
        pose.pushPose();
        dx *= sizeFactor;
        dz *= sizeFactor;
        pose.translate((cx - 8F + dx) / 16,0,(cz - 9F) / 16);
        drawPiece(quad ? EXTENDED_HEAD : HEAD,pose,buffers,light,overlay);
        pose.popPose();
        if (active) {
            pose.scale(1F/16,1F/16,1F/16);
            pose.translate(cx+dx,0F,cz);
            var vc=buffers.getBuffer(RenderType.debugQuads());
            // World-depth-tested volume. No camera-facing particle plane or timing tied to frame rate.
            shaft(vc,pose,.052F,dz,0xffffffff);
            shaft(vc,pose,.126F,dz,0xd8000000 | pattern.color());
            shaft(vc,pose,.205F,dz,0x37000000 | pattern.color());
            impact(vc,pose,.32F,dz,5.865F,0xb8000000 | pattern.color());
            impact(vc,pose,.145F,dz,5.88F,0xffffffff);
            impact(vc,pose,.54F,0,8.815F,0xff000000 | pattern.color());
        }
    }

    private static void renderFlat(LaserEngraverEntity machine, int slot, PoseStack pose, MultiBufferSource buffers,
                                   int light, int overlay, float y, float x, float z, float scale) {
        pose.translate(x/16, y/16, z/16);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.scale(.45F*scale,.45F*scale,.45F*scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(machine.displayStack(slot), ItemDisplayContext.FIXED,
                light,overlay,pose,buffers,machine.getLevel(),0);
    }

    private static void shaft(VertexConsumer v, PoseStack pose, float radius, float dz, int color) {
        for (int i=0; i<8; ++i) {
            float a=i*Mth.PI/4,b=(i+1)*Mth.PI/4;
            float x=Mth.cos(a)*radius, z=Mth.sin(a)*radius, xx=Mth.cos(b)*radius, zz=Mth.sin(b)*radius;
            v.addVertex(pose.last(), x, 8.82F, z).setColor(color);
            v.addVertex(pose.last(), xx, 8.82F, zz).setColor(color);
            v.addVertex(pose.last(), xx, 5.84F, zz+dz).setColor(color);
            v.addVertex(pose.last(), x, 5.84F, z+dz).setColor(color);
        }
    }
    private static void impact(VertexConsumer v, PoseStack pose, float r, float z, float y, int color) {
        v.addVertex(pose.last(), -r,y,z-r).setColor(color);
        v.addVertex(pose.last(), r,y,z-r).setColor(color);
        v.addVertex(pose.last(), r,y,z+r).setColor(color);
        v.addVertex(pose.last(), -r,y,z+r).setColor(color);
    }
}
