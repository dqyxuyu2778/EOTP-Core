package dev.eotp.forks.betterend;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.AddPackFindersEvent;

public final class ChorusSettings {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue CHANGE_MODEL = BUILDER.define("cosmetic.change_chorus_plant", true);
    private static final ModConfigSpec SPEC = BUILDER.build();
    public static final TagKey<Block> NYLIUM = tag("chorus_support");
    public static final TagKey<Block> END_STONES = tag("end_stones");

    private static TagKey<Block> tag(String name) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("betterend", "betterend/" + name));
    }

    public static void register(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.STARTUP, SPEC);
        bus.addListener((AddPackFindersEvent event) -> {
            if (event.getPackType() == PackType.CLIENT_RESOURCES && CHANGE_MODEL.get()) {
                event.addPackFinders(ResourceLocation.fromNamespaceAndPath("betterend", "resourcepacks/chorus"),
                        PackType.CLIENT_RESOURCES, Component.literal("BetterEnd_EOTP Chorus"), PackSource.BUILT_IN,
                        true, Pack.Position.TOP);
            }
        });
    }
}
