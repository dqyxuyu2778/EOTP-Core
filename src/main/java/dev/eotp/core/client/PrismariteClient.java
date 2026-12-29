package dev.eotp.core.client;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.crystals.CrystalTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

@EventBusSubscriber(modid = EOTPCore.MOD_ID, value = Dist.CLIENT)
public final class PrismariteClient {
    @SubscribeEvent public static void colors(RegisterColorHandlersEvent.Block event){
        CrystalTypes.fixedBlockColors().forEach((block,color) -> event.register((state,level,pos,index) -> index==0 ? 0xff000000 | color : -1,block));
        BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("regions_unexplored","prismarite_cluster")).ifPresent(nativeCluster -> {
            var prototype = nativeCluster.defaultBlockState();
            var colors = event.getBlockColors();
            var blocks = CrystalTypes.rainbowBlocks().toArray(Block[]::new);
            if (blocks.length > 0) {
                event.register((state, level, pos, index) -> colors.getColor(prototype, level, pos, index), blocks);
            }
        });
    }
    @SubscribeEvent public static void items(RegisterColorHandlersEvent.Item event){
        CrystalTypes.fixedBlockColors().forEach((block,color) -> event.register((stack,index) -> index==0 ? 0xff000000 | color : -1,block));
    }
}
