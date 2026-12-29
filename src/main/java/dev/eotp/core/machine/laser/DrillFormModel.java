package dev.eotp.core.machine.laser;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.EOTPCore;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.*;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class DrillFormModel extends BakedModelWrapper<BakedModel> {
    private static final ModelResourceLocation FRAME=ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(EOTPCore.MOD_ID, "block/laser_drill_frame"));
    private static final ModelResourceLocation LENS=ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(EOTPCore.MOD_ID, "block/laser_drill_lens"));

    private DrillFormModel(BakedModel model){super(model);}
    @SubscribeEvent public static void register(ModelEvent.RegisterAdditional event){
        event.register(FRAME);event.register(LENS);
    }
    @SubscribeEvent public static void bake(ModelEvent.ModifyBakingResult event) {
        wrapPillarModels(event.getModels(), FluidLaserDrill.PILLAR.get());
    }

    // Keep inventory, standalone, glass and unrelated models completely untouched.
    static void wrapPillarModels(Map<ModelResourceLocation, BakedModel> models, Block pillar) {
        for (var state : pillar.getStateDefinition().getPossibleStates()) {
            models.computeIfPresent(BlockModelShaper.stateToModelLocation(state),
                    (key, model) -> model instanceof DrillFormModel ? model : new DrillFormModel(model));
        }
    }

    @Override public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        // Do not lose the anchor flag when the underlying multipart wall gathers its own data.
        if (data.has(DrillEntity.FORMED_ANCHOR)) return data;
        return super.getModelData(level, pos, state, data);
    }

    @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand, ModelData data, RenderType type) {
        return data.has(DrillEntity.FORMED_ANCHOR) ? List.of() : super.getQuads(state, side, rand, data, type);
    }

    static void drawFrame(PoseStack pose,MultiBufferSource buffers,int light){
        draw(FRAME,pose,buffers,light);
    }
    private static void draw(ModelResourceLocation id,PoseStack pose,MultiBufferSource buffers,int light){
        var mc=Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),buffers.getBuffer(Sheets.cutoutBlockSheet()),
                null,mc.getModelManager().getModel(id),1,1,1,light,OverlayTexture.NO_OVERLAY);
    }
}
