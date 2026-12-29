package dev.eotp.core.dimension.end;

import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class IceStarBlocks {
    static final DeferredBlock<IceBlock> ICE = ForkContent.BLOCKS.register("betterend/emerald_ice",
        () -> new IceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ICE)));
    static final DeferredBlock<AncientEmeraldIceBlock> ANCIENT = ForkContent.BLOCKS.register("betterend/ancient_emerald_ice", AncientEmeraldIceBlock::new);
    private static final ForkContent.RegistryGroup<ParticleType<?>> PARTICLES = ForkContent.create(Registries.PARTICLE_TYPE);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLAKE = PARTICLES.register("betterend/snowflake", () -> new SimpleParticleType(false));
    private static final ForkContent.RegistryGroup<SoundEvent> SOUNDS = ForkContent.create(Registries.SOUND_EVENT);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PETAL = PARTICLES.register("betterend/tenanea_petal", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FIREFLY = PARTICLES.register("betterend/firefly", () -> new SimpleParticleType(false));
    static {
        SOUNDS.register("betterend/ambient.glowing_grasslands", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/ambient.glowing_grasslands")));
        SOUNDS.register("betterend/ambient.dust_wastelands", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.parse("betterend:betterend/ambient.dust_wastelands")));
    }

    static Block denseIce() { return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("betterend:betterend/basic/dense_emerald_ice")); }
    static Block snow() { return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("betterend:betterend/basic/dense_snow")); }
    public static void register(IEventBus bus) {
        ForkContent.ITEMS.registerSimpleBlockItem(ICE);
        ForkContent.ITEMS.registerSimpleBlockItem(ANCIENT);
        PARTICLES.register(bus);
        SOUNDS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) -> {
            if(event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS) {
                event.accept(ICE.get());
                event.accept(ANCIENT.get());
            }
        });
    }
}
