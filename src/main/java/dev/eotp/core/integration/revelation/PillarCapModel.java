package dev.eotp.core.integration.revelation;

import dev.eotp.core.EOTPCore;
import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class PillarCapModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<Boolean> HIDDEN=new ModelProperty<>();
    private static final Set<String> CAPS=Set.of("kubejs:neptune_block","kubejs:valkyrie_block","kubejs:phoenix_block","deep_aether:stratus_block");
    private PillarCapModel(BakedModel original){super(original);}
    @SubscribeEvent public static void bake(ModelEvent.ModifyBakingResult event){
        event.getModels().replaceAll((id,model)->CAPS.contains(id.id().toString()) && !id.variant().equals("inventory")
                ?new PillarCapModel(model):model);
    }
    @Override public ModelData getModelData(BlockAndTintGetter level,BlockPos pos,BlockState state,ModelData data){
        var base=super.getModelData(level,pos,state,data);
        if(AltarLights.hidden(pos) && !(level instanceof com.lowdragmc.lowdraglib2.utils.virtuallevel.TrackedDummyWorld))
            return base.derive().with(HIDDEN,true).build();
        return base;
    }
    @Override public List<BakedQuad> getQuads(BlockState state,Direction face,RandomSource random,ModelData data,RenderType type){
        return data.has(HIDDEN)?List.of():super.getQuads(state,face,random,data,type);
    }
}
