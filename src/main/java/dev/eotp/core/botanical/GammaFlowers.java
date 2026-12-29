package dev.eotp.core.botanical;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.optical.LensBeam;
import dev.eotp.core.optical.LensCatalog;
import java.util.function.Supplier;
import net.lpcamors.optical.blocks.optical_source.BeamHelper.BeamProperties;
import net.lpcamors.optical.blocks.optical_source.GenericOpticalSourceBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.registries.DeferredBlock;
import velrondevs.botania.api.block_entity.GeneratingFlowerBlockEntity;
import velrondevs.botania.api.block_entity.RadiusDescriptor;
import velrondevs.botania.common.block.FloatingSpecialFlowerBlock;
import velrondevs.botania.common.block.SpecialFlowerBlock;
import velrondevs.botania.common.item.block.SpecialFlowerBlockItem;
import velrondevs.botania.registry.BotaniaBlocks;

/** Loaded only when Botania and Create Optical are present. */
final class GammaFlowers {
    private GammaFlowers() {}
    private static final DeferredBlock<Ground> GROUND = EOTPCore.BLOCKS.register("gamma_flower", Ground::new);
    private static final DeferredBlock<Floating> FLOATING = EOTPCore.BLOCKS.register("floating_gamma_flower", Floating::new);
    static final Supplier<BlockEntityType<Generator>> TYPE = EOTPCore.ENTITIES.register("gamma_flower",
            () -> BlockEntityType.Builder.of(Generator::new, GROUND.get(), FLOATING.get()).build(null));

    static void register() {
        for (DeferredBlock<? extends Block> block : java.util.List.of(GROUND, FLOATING))
            EOTPCore.ITEMS.register(block.getId().getPath(), () -> new SpecialFlowerBlockItem(block.get(), new Item.Properties()));
    }

    static void display(CreativeModeTab.Output output) {
        output.accept(GROUND.get());
        output.accept(FLOATING.get());
    }

    private static final class Ground extends SpecialFlowerBlock implements Receiver {
        Ground() {
            super(MobEffects.LUCK, 64, BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY)
                    .offsetType(BlockBehaviour.OffsetType.NONE), () -> TYPE.get());
        }
    }

    private static final class Floating extends FloatingSpecialFlowerBlock implements Receiver {
        Floating() { super(BotaniaBlocks.FLOATING_PROPS, () -> TYPE.get()); }
    }

    private interface Receiver extends GenericOpticalSourceBlockEntity.IBeamActivator {
        @Override default boolean canReceive(Level world, BlockState state, BlockPos pos, BeamProperties ray) {
            return LensBeam.visibleWithAttribute(ray, LensCatalog.MANA_ALUMINUM);
        }

        @Override default BeamProperties transformProperties(Level world, BlockState state, BlockPos pos, BeamProperties ray,
                GenericOpticalSourceBlockEntity source, int range) {
            // Optical traces every live section each server tick. OnReceive/OnUpdate only run on changes.
            if (world instanceof ServerLevel && canReceive(world, state, pos, ray)
                    && world.getBlockEntity(pos) instanceof Generator flower && !flower.isRemoved())
                flower.illuminate(world.getGameTime());
            return ray;
        }

        @Override default AABB getNonVisibleAABB(Level level, BlockState state, BlockPos pos) { return CENTERED_OFFSET; }
        @Override default void onReceiveBeam(Level level, BlockState state, BlockPos pos, BeamProperties ray) {}
        @Override default void onUpdateBeam(Level level, BlockState state, BlockPos pos, BeamProperties ray) {}
        @Override default void onRemoveBeam(Level level, BlockState state, BlockPos pos, BeamProperties ray) {}
    }

    static final class Generator extends GeneratingFlowerBlockEntity {
        private final GammaCharge charge = new GammaCharge();

        Generator(BlockPos pos, BlockState state) { super(TYPE.get(), pos, state); }

        void illuminate(long tick) {
            int before = getMana();
            int generated = charge.accept(tick, before);
            if (generated == 0) return;
            addMana(generated);
            if (before == 0 || getMana() == getMaxMana() || tick % 10 == 0) sync();
        }

        @Override public int getMaxMana() { return GammaCharge.CAPACITY; }
        @Override public int getColor() { return 0x83e9ff; }
        @Override public RadiusDescriptor getRadius() { return RadiusDescriptor.Rectangle.square(getEffectivePos(), 0); }
    }
}
