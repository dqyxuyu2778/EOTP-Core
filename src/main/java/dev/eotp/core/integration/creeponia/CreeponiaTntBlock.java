package dev.eotp.core.integration.creeponia;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

final class CreeponiaTntBlock extends TntBlock {
    private final CreeponiaContent.Family family;

    CreeponiaTntBlock(CreeponiaContent.Family family) {
        super(BlockBehaviour.Properties.ofFullCopy(Blocks.TNT));
        this.family = family;
    }

    // The vanilla fire registry is keyed by identity. Delegate its odds without editing that registry.
    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return Blocks.TNT.defaultBlockState().getFlammability(level, pos, face);
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return Blocks.TNT.defaultBlockState().getFireSpreadSpeed(level, pos, face);
    }

    // Inherited redstone, item, fire, projectile and unstable-break hooks already remove the block.
    @Override
    public void onCaughtFire(BlockState state, Level level, BlockPos pos,
                             @Nullable Direction face, @Nullable LivingEntity igniter) {
        if (level instanceof ServerLevel server && prime(server, pos, state, igniter, false))
            server.gameEvent(igniter, GameEvent.PRIME_FUSE, pos);
    }

    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        if (level instanceof ServerLevel server)
            prime(server, pos, defaultBlockState(), explosion.getIndirectSourceEntity(), true);
    }

    private boolean prime(ServerLevel level, BlockPos pos, BlockState state,
                          @Nullable LivingEntity owner, boolean chained) {
        CreeponiaPrimedTnt entity = family.primed.get().create(level);
        if (entity == null) return false;
        entity.prime(pos, state, owner);
        if (chained) {
            int fuse = entity.getFuse();
            entity.setFuse(level.random.nextInt(fuse / 4) + fuse / 8);
        }
        if (!level.addFreshEntity(entity)) return false;
        if (!chained) level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    DefaultDispenseItemBehavior dispenseBehavior() {
        return new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                BlockPos pos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                if (prime(source.level(), pos, defaultBlockState(), null, false)) {
                    source.level().gameEvent(null, GameEvent.ENTITY_PLACE, pos);
                    stack.shrink(1);
                }
                return stack;
            }
        };
    }
}
