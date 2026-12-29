package dev.eotp.core.integration.hymn;

import dev.eotp.core.EOTPCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.*;

public final class HymnCrystalDrop extends ItemEntity {
    public static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, EOTPCore.MOD_ID);
    public static final DeferredHolder<EntityType<?>, EntityType<HymnCrystalDrop>> TYPE = TYPES.register("rising_hymn_crystal",
            () -> EntityType.Builder.<HymnCrystalDrop>of(HymnCrystalDrop::new, MobCategory.MISC)
                    .sized(.25F, .25F).clientTrackingRange(8).updateInterval(2).build("eotp_core:rising_hymn_crystal"));
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(HymnCrystalDrop.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> BASE = SynchedEntityData.defineId(HymnCrystalDrop.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TOP = SynchedEntityData.defineId(HymnCrystalDrop.class, EntityDataSerializers.FLOAT);
    static final int RISE = 113, HOVER = 100;

    public HymnCrystalDrop(EntityType<? extends HymnCrystalDrop> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(START, 0L); data.define(BASE, 0F); data.define(TOP, 0F);
    }

    private boolean sceneClock;
    public static HymnCrystalDrop preview(Level level, ItemStack stack, Vec3 origin, double top) {
        var result = form(level, stack, origin, top);
        result.sceneClock = true;
        return result;
    }

    static HymnCrystalDrop form(Level level, ItemStack stack, Vec3 origin, double top) {
        var result = new HymnCrystalDrop(TYPE.get(), level);
        result.setItem(stack);
        result.setPos(origin);
        result.setDeltaMovement(Vec3.ZERO);
        result.setNoGravity(true);
        result.setNoPickUpDelay();
        result.setUnlimitedLifetime(); // Vanilla excludes these entities from ground-stack merging.
        result.entityData.set(START, level.getGameTime());
        result.entityData.set(BASE, (float) origin.y);
        result.entityData.set(TOP, (float) Math.max(origin.y + 4.5, top));
        return result;
    }

    float elapsed(float partial) {
        // Ponder advances entity ticks as the scene plays, including when the underlying world is paused.
        return sceneClock ? tickCount + partial : Math.max(0, level().getGameTime() - entityData.get(START) + partial);
    }

    @Override public float getSpin(float partial) { return elapsed(partial) * .0675F; }

    @Override public void tick() {
        float age = elapsed(0);
        if (age <= RISE + HOVER && isNoGravity()) {
            baseTick();
            setDeltaMovement(Vec3.ZERO);
            double u = Math.min(1, age / RISE);
            double y = entityData.get(BASE) + (entityData.get(TOP) - entityData.get(BASE)) * u*u*(3-2*u);
            if (age > RISE) y += .035 * (Math.cos(4*Math.PI*(age-RISE)/HOVER)-1);
            setPos(getX(), y, getZ());
            return;
        }
        if (isNoGravity()) {
            setNoGravity(false);
            setExtendedLifetime();
        }
        super.tick();
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("FlightAge", Math.max(0L, level().getGameTime()-entityData.get(START)));
        tag.putFloat("RiseFrom", entityData.get(BASE));
        tag.putFloat("HoverAt", entityData.get(TOP));
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(START, level().getGameTime()-tag.getLong("FlightAge"));
        entityData.set(BASE, tag.getFloat("RiseFrom"));
        entityData.set(TOP, tag.getFloat("HoverAt"));
    }
}
