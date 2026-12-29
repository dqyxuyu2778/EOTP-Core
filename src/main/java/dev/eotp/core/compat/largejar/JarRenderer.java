package dev.eotp.core.compat.largejar;

import dev.eotp.core.compat.aurora.*;
import com.hollingsworth.arsnouveau.common.block.SourceJar;
import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class JarRenderer implements BlockEntityRenderer<JarController> {
    private static final ResourceLocation SOURCE=ResourceLocation.fromNamespaceAndPath("ars_nouveau","block/mana_still");
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(LargeJar.CONTROLLER.get(), ctx->new JarRenderer());
    }
    @Override public AABB getRenderBoundingBox(JarController jar) {
        return new AABB(jar.getBlockPos()).inflate(1,0,1).expandTowards(0,3,0);
    }
    @Override public void render(JarController jar,float tick,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        int stage=jar.fillStage();
        if(stage==0 || jar.getLevel()==null) return;
        var state=BlockRegistry.SOURCE_JAR.get().defaultBlockState().setValue(SourceJar.fill,stage);
        var kind=jar.tank().kind();
        state=state.setValue(AuroraLink.AURORA,kind==null ? 0 : kind.jarState);
        var contents=kind==null ? SOURCE : kind.texture();
        var model=Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        var out=buffers.getBuffer(Sheets.cutoutBlockSheet());
        var sample=jar.getBlockPos().above(2);
        int innerLight=LevelRenderer.getLightColor(jar.getLevel(),sample);
        pose.pushPose();
        pose.translate(.5,9/16d,.5);
        pose.scale(3.92f,42f/11,3.92f);
        pose.translate(-.5,-2/16d,-.5);
        for(var quad:model.getQuads(state,null,RandomSource.create(42))) {
            if (!quad.getSprite().contents().name().equals(contents)) continue;
            float shade=jar.getLevel().getShade(quad.getDirection(),quad.isShade());
            out.putBulkData(pose.last(),quad,shade,shade,shade,1,innerLight,overlay);
        }
        pose.popPose();
    }
}
