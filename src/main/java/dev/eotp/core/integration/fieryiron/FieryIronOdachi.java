package dev.eotp.core.integration.fieryiron;

import com.github.L_Ender.cataclysm.client.model.entity.Ignis_Model;
import com.github.L_Ender.cataclysm.client.render.entity.Ignis_Renderer;
import com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.Ignis_Entity;
import com.github.L_Ender.lionfishapi.client.model.tools.AdvancedModelBox;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.EOTPCore;
import java.util.ArrayDeque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;

final class FieryIronOdachi extends RenderLayer<Ignis_Entity, Ignis_Model> {
    private static final ModelResourceLocation MODEL =
            ModelResourceLocation.standalone(EOTPCore.id("entity/fiery_iron_odachi"));
    private final List<AdvancedModelBox> handChain;

    FieryIronOdachi(Ignis_Renderer renderer, AdvancedModelBox sword) {
        super(renderer);
        var chain = new ArrayDeque<AdvancedModelBox>();
        for (var part = sword; part != null; part = part.getParent()) chain.addFirst(part);
        handChain = List.copyOf(chain);
        // Retain Cataclysm's tip locator and all animated bones, including the barrage's sword pivot.
        clearOldBlade(sword);
    }

    private static void clearOldBlade(AdvancedModelBox part) {
        part.cubeList.clear();
        for (var child : part.childModels) {
            if (child instanceof AdvancedModelBox bone) clearOldBlade(bone);
        }
    }

    static void registerModel(ModelEvent.RegisterAdditional event) {
        event.register(MODEL);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, Ignis_Entity boss,
                       float swing, float swingAmount, float partialTick, float age, float yaw, float pitch) {
        if (boss.isInvisible()) return;
        pose.pushPose();
        for (int i = 0; i < handChain.size(); i++) {
            var part = handChain.get(i);
            if (!part.showModel) {
                pose.popPose();
                return;
            }
            part.translateAndRotate(pose);
            if (!part.scaleChildren && i + 1 < handChain.size()) {
                pose.scale(1 / Math.max(part.xScale, 0.0001F), 1 / Math.max(part.yScale, 0.0001F),
                        1 / Math.max(part.zScale, 0.0001F));
            }
        }
        var client = Minecraft.getInstance();
        client.getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(Sheets.cutoutBlockSheet()), null, client.getModelManager().getModel(MODEL),
                1, 1, 1, light, LivingEntityRenderer.getOverlayCoords(boss, 0));
        pose.popPose();
    }
}
