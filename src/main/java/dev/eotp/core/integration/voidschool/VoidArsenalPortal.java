package dev.eotp.core.integration.voidschool;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import java.util.UUID;

/** One persistent gate per array slot; native spell volleys authorize each shot. */
public final class VoidArsenalPortal extends Entity {
    private static final EntityDataAccessor<Integer> THEME=SynchedEntityData.defineId(VoidArsenalPortal.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> WEAPON=SynchedEntityData.defineId(VoidArsenalPortal.class,EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Vector3f> DIRECTION=SynchedEntityData.defineId(VoidArsenalPortal.class,EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Long> SHOT_AT=SynchedEntityData.defineId(VoidArsenalPortal.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> FIRED=SynchedEntityData.defineId(VoidArsenalPortal.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> CLOSE_AGE=SynchedEntityData.defineId(VoidArsenalPortal.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OPEN_DELAY=SynchedEntityData.defineId(VoidArsenalPortal.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OPEN_COLOR=SynchedEntityData.defineId(VoidArsenalPortal.class,EntityDataSerializers.INT);
    private UUID ownerId;
    private Vec3 aim=Vec3.ZERO;
    private float damage;
    private int color;
    private FrontalSalvo pending;
    private static final int FIRE_EVENT = 80;
    private int lastFlashTick = -100;
    private int lastFlashColor;
    public float firingAge(float partialTick) { return tickCount - lastFlashTick + partialTick; }
    public int firingColor() { return VoidArsenalContent.color(lastFlashColor); }
    @Override public void handleEntityEvent(byte event) {
        if (event >= FIRE_EVENT && event < FIRE_EVENT + 7) {
            lastFlashTick = tickCount;
            lastFlashColor = event - FIRE_EVENT;
        } else {
            super.handleEntityEvent(event);
        }
    }
    public VoidArsenalPortal(EntityType<? extends VoidArsenalPortal> type,Level level){super(type,level);noPhysics=true;}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){b.define(THEME,0);b.define(WEAPON,ItemStack.EMPTY);b.define(DIRECTION,new Vector3f(0,0,1));b.define(SHOT_AT,-1L);b.define(FIRED,false);b.define(CLOSE_AGE,0);b.define(OPEN_DELAY,0);b.define(OPEN_COLOR,0);}
    public int openingDelay(){return entityData.get(OPEN_DELAY);}
    public int openingColor(){return entityData.get(OPEN_COLOR);}
    // Entity age is monotonic; world game time can jump on client time synchronization packets.
    public double openingAge(float partial){return tickCount+partial-openingDelay();}
    public boolean isOpen(){return openingAge(0)>=VoidArsenalGeometry.OPEN_TICKS;}
    public void scheduleOpening(int delay,int color){entityData.set(OPEN_DELAY,Math.max(0,delay));entityData.set(OPEN_COLOR,Math.floorMod(color,7));}
    public int theme(){return entityData.get(THEME);}
    public ItemStack weapon(){return entityData.get(WEAPON);}
    public Vec3 direction(){return new Vec3(entityData.get(DIRECTION));}
    public long shotAt(){return entityData.get(SHOT_AT);}
    public boolean fired(){return entityData.get(FIRED);}
    public int closingAge(){return entityData.get(CLOSE_AGE);}
    private void face(Vec3 target){Vec3 d=target.subtract(position()).normalize();if(d.lengthSqr()>0)entityData.set(DIRECTION,d.toVector3f());}
    public void initialize(LivingEntity owner,Vec3 aim,ItemStack weapon,int theme){ownerId=owner.getUUID();this.aim=aim;entityData.set(WEAPON,weapon.copyWithCount(1));entityData.set(THEME,Math.floorMod(theme,VoidArsenalContent.PORTAL_THEMES));scheduleOpening(0,theme);face(aim);}
    void queueShot(Vec3 aim,ItemStack weapon,float damage,int color,int delay,FrontalSalvo volley){
        if(closingAge()>0||!isOpen())return;
        pending=volley;this.aim=aim;this.damage=damage;this.color=Math.floorMod(color,7);
        entityData.set(WEAPON,weapon.copyWithCount(1));entityData.set(FIRED,false);entityData.set(SHOT_AT,level().getGameTime()+delay);face(aim);
    }
    public void close(){if(closingAge()==0){entityData.set(CLOSE_AGE,Math.max(1,tickCount));entityData.set(SHOT_AT,-1L);}}
    @Override public void tick(){
        super.tick();if(level().isClientSide())return;
        var server=(net.minecraft.server.level.ServerLevel)level();var entity=ownerId==null?null:server.getEntity(ownerId);
        if(!(entity instanceof LivingEntity owner)||!owner.isAlive()||VoidRingCasting.equipped(owner).isEmpty()){close();}
        else {
            var magic=MagicData.getPlayerMagicData(owner);
            if(!magic.isCasting()||!VoidArsenalSpell.ID.toString().equals(magic.getCastingSpellId()))close();
            if(closingAge()==0&&!fired()&&shotAt()>=0){
                if(level().getGameTime()>=shotAt()){
                    entityData.set(FIRED,true);var blade=new VoidArsenalBlade(VoidArsenalContent.BLADE.get(),level());
                    blade.setOwner(owner);blade.setPos(position().add(direction().scale(.7)));blade.setWeapon(weapon());blade.setDamage(damage);blade.setColorIndex(color);
                    blade.setTheme(theme());blade.setDestination(aim);blade.group(pending);pending=null;
                    blade.shoot(direction());
                    if (server.addFreshEntity(blade)) {
                        server.broadcastEntityEvent(this, (byte) (FIRE_EVENT + color));
                    }
                }
            }
        }
        if(closingAge()>0&&tickCount-closingAge()>=6)discard();
        if(tickCount>72020)discard();
    }
    @Override public boolean shouldBeSaved(){return false;}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
}
