package dev.eotp.core.compat.grape;

import com.github.ysbbbbbb.kaleidoscopetavern.api.event.PlantGrapeEvent;
import com.github.ysbbbbbb.kaleidoscopetavern.block.plant.*;
import net.minecraft.core.registries.*;
import net.minecraft.sounds.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;

public final class TavernGrapes {
    public static void register(IEventBus modBus) {
        modBus.addListener(TavernGrapes::registerBlocks);
        modBus.addListener(TavernGrapes::validate);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, TavernGrapes::plant);
    }
    private static void registerBlocks(RegisterEvent event) {
        event.register(Registries.BLOCK, registry -> {
            for (var variety : GrapeVarieties.all()) {
                GrowPerTickProbability growth = (state, level, pos, random) -> variety.chance();
                var crop = new GrapeCropBlock(growth, () -> BuiltInRegistries.ITEM.get(variety.harvest()).getDefaultInstance());
                registry.register(variety.crop(), crop);
                registry.register(variety.trellis(), new GrapevineTrellisBlock(growth, crop::defaultBlockState));
            }
        });
    }
    private static void validate(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for (var variety : GrapeVarieties.all()) {
                if (!BuiltInRegistries.ITEM.containsKey(variety.harvest()))
                    throw new IllegalArgumentException("Unknown harvest " + variety.harvest() + " for " + variety.id());
                if (!variety.soil().tag() && !BuiltInRegistries.BLOCK.containsKey(variety.soil().id()))
                    throw new IllegalArgumentException("Unknown substrate " + variety.soil().id() + " for " + variety.id());
            }
        });
    }
    private static void plant(PlantGrapeEvent event) {
        var level = event.level();
        var pos = event.pos();
        var soil = level.getBlockState(pos.below());
        for (var variety : GrapeVarieties.all()) {
            if (!variety.soil().matches(soil)) continue;
            event.setCanceled(true);
            if (!level.isClientSide && level.setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.get(variety.trellis()).withPropertiesOf(event.state()))) {
                level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1, 1);
                event.player().getItemInHand(event.hand()).consume(1, event.player());
            }
            return;
        }
    }
    private TavernGrapes() {}
}
