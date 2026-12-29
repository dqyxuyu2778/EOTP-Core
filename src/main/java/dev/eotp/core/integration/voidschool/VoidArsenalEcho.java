package dev.eotp.core.integration.voidschool;

import io.redspace.ironsspellbooks.entity.spells.EchoingStrikeEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;

/** Native pre-sword Echoing Strike: tracking, 20-tick detonation, radius, LOS and damage are inherited. */
public final class VoidArsenalEcho extends EchoingStrikeEntity {
    private static final EntityDataAccessor<Integer> COLOR=SynchedEntityData.defineId(VoidArsenalEcho.class,EntityDataSerializers.INT);
    public VoidArsenalEcho(EntityType<? extends Projectile> type,Level level){super(type,level);}
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder){super.defineSynchedData(builder);builder.define(COLOR,0);}
    public void setColorIndex(int color){entityData.set(COLOR,Math.floorMod(color,7));}
    public int colorIndex(){return entityData.get(COLOR);}
    @Override protected void addAdditionalSaveData(CompoundTag tag){super.addAdditionalSaveData(tag);tag.putInt("VoidColor",colorIndex());}
    @Override protected void readAdditionalSaveData(CompoundTag tag){super.readAdditionalSaveData(tag);setColorIndex(tag.getInt("VoidColor"));}
    @Override public boolean shouldBeSaved(){return false;}
}
