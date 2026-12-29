package dev.eotp.core.integration.creeponia;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Vanilla motion, fuse and detonation. Only the resulting holes can annihilate. */
final class CreeponiaPrimedTnt extends PrimedTnt {
    private static final String IGNITER = "EotpIgniter";
    private final CreeponiaTntBlock block;
    @Nullable private UUID igniterId;
    @Nullable private LivingEntity igniter;

    CreeponiaPrimedTnt(EntityType<? extends CreeponiaPrimedTnt> type, Level level, CreeponiaTntBlock block) {
        super(type, level);
        this.block = block;
        setBlockState(block.defaultBlockState());
    }

    // The vanilla coordinate constructor hardcodes EntityType.TNT, so use the typed constructor.
    void prime(BlockPos pos, BlockState state, @Nullable LivingEntity owner) {
        setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        xo = getX();
        yo = getY();
        zo = getZ();
        double angle = level().random.nextDouble() * (float) (Math.PI * 2.0);
        setDeltaMovement(-Math.sin(angle) * 0.02, 0.2F, -Math.cos(angle) * 0.02);
        setBlockState(state);
        this.igniter = owner;
        this.igniterId = owner == null ? null : owner.getUUID();
    }

    // The registered entity type is authoritative, including after a load or /data merge.
    @Override
    public void setBlockState(BlockState state) {
        super.setBlockState(state.is(block) ? state : block.defaultBlockState());
    }

    @Nullable
    @Override
    public LivingEntity getOwner() {
        if (igniter == null && igniterId != null && level() instanceof ServerLevel server) {
            if (server.getEntity(igniterId) instanceof LivingEntity living) igniter = living;
            else igniter = server.getServer().getPlayerList().getPlayer(igniterId);
        }
        return igniter;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (igniterId != null) tag.putUUID(IGNITER, igniterId);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        igniterId = tag.hasUUID(IGNITER) ? tag.getUUID(IGNITER) : null;
        igniter = null;
    }
}
