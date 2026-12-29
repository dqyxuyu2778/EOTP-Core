package dev.eotp.core.botanical;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import velrondevs.botania.common.block.mana.ManaPoolBlock;
import velrondevs.botania.common.block.block_entity.mana.ManaPoolBlockEntity;

/** Normal pool model, configurable fabulous capacity. The native type calls this factory on chunk load too. */
public final class BrinyBaronPoolBlock extends ManaPoolBlock {
    BrinyBaronPoolBlock(Properties properties) {
        super(Variant.DEFAULT, properties);
    }

    @Override public ManaPoolBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Pool(pos, state);
    }

    private static final class Pool extends ManaPoolBlockEntity {
        Pool(BlockPos pos, BlockState state) { super(pos, state); }

        @Override public int getMaxMana() {
            // Botania syncs the effective maximum in its native packet. Never multiply it again.
            int synced = super.getMaxMana();
            if (level != null && level.isClientSide && synced > 0) return synced;
            return ManaTier.first(ManaPoolBlockEntity.getCapacity(Variant.FABULOUS));
        }

        @Override public void receiveMana(int delta) {
            // A large network fill must not make the native signed addition wrap to zero.
            super.receiveMana(delta > 0 ? Math.min(delta, Math.max(0, getMaxMana() - getCurrentMana())) : delta);
        }
    }
}
