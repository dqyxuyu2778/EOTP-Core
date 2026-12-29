package dev.eotp.core.compat.artifice;

import dev.eotp.core.EOTPCore;
import io.redspace.irons_artifice.api.BulletImpactEvent;
import io.redspace.irons_artifice.api.GunAboutToShootEvent;
import io.redspace.irons_artifice.client.sounds.GunShotSoundSettings;
import io.redspace.irons_artifice.data.*;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.gun.*;
import io.redspace.irons_artifice.item.*;
import io.redspace.irons_artifice.item.animation_adjuster.AnimationAdjuster;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.*;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.WeakHashMap;

public final class MagicBulletGun {
    public static final int WINDUP_TICKS = 14;
    public static DeferredItem<GunItem> ITEM;
    public static DeferredItem<GunItem> GATLING;
    public static DeferredItem<GunItem> TRINITY_REVOLVER;
    public static final int TRINITY_SHOT = 7;
    public static final int GATLING_SHOT = 4;
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, EOTPCore.MOD_ID);
    private static final DeferredHolder<SoundEvent,SoundEvent> SHOT = sound("magic_bullet_fire");
    private static final DeferredHolder<SoundEvent,SoundEvent> CHARGE = sound("magic_bullet_charge");
    private static final DeferredHolder<SoundEvent,SoundEvent> TRINITY_FIRE = sound("trinity_revolver_fire");
    private static final DeferredHolder<SoundEvent,SoundEvent> TRINITY_RELOAD = sound("trinity_revolver_reload");
    private static final DeferredHolder<SoundEvent,SoundEvent> TRINITY_EQUIP = sound("trinity_revolver_equip");
    public static final int GATLING_RELEASE = 5;
    public static final int GATLING_HIT = 6;
    private static final WeakHashMap<LivingEntity, Boolean> activeGatlings = new WeakHashMap<>();
    static boolean finishGatlingBurst(LivingEntity shooter) {
        return activeGatlings.remove(shooter) != null;
    }
    private static final java.util.List<DeferredHolder<SoundEvent, SoundEvent>> ODIN_RELOAD =
            java.util.stream.IntStream.range(0, 5).mapToObj(i -> sound("odin_reload_" + i)).toList();
    private static ReloadCueStack odinReload() {
        float[] times = {.20f, 1.13f, 1.67f, 3.67f, 4.24f};
        ReloadCue[] cues = new ReloadCue[times.length];
        for (int i = 0; i < times.length; i++)
            cues[i] = new ReloadCue(times[i], PlayableSound.standard(ODIN_RELOAD.get(i)));
        return ReloadCueStack.of(cues);
    }
    // Iron's empty ParticleStack supplies a yellow tracer. The Gatling draws its own bolt.
    private static final class GatlingTrail extends ParticleStack {
        private boolean hasExplicitTrail;

        @Override
        public void add(ParticleOptions particle) {
            super.add(particle);
            hasExplicitTrail = true;
        }

        @Override
        public List<ParticleOptions> getParticles() {
            return hasExplicitTrail ? super.getParticles() : List.of();
        }

        @Override
        public GatlingTrail copy() {
            var copy = new GatlingTrail();
            getParticles().forEach(copy::add);
            getAccents().forEach(copy::addAccent);
            return copy;
        }
    }

    private record Charge(ItemStack gun, ServerLevel level, long due) {}
    private static final WeakHashMap<LivingEntity,Charge> charges = new WeakHashMap<>();
    private static LivingEntity releasing;

    private static DeferredHolder<SoundEvent,SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(EOTPCore.id(name)));
    }
    public static void register(IEventBus bus) {
        SOUNDS.register(bus);
        ITEM = EOTPCore.ITEMS.register("magic_bullet", () -> {
            GunProfile m = Guns.MUSKET;
            var profile = GunProfile.builder(m.magazineCapacity(), m.modifierSlots(), m.reloadTimeTicks(), m.fireMode(), m.armPoseKind(), () -> {
                var map = m.baseProfile().deepCopy();
                var nativeSounds = map.getOrCreate(ShotComponents.GUNSHOT_SOUND);
                map.set(ShotComponents.GUNSHOT_SOUND, new GunShotSoundStack(
                        new GunShotSoundSettings(SHOT, 1, 1, -1, 0, 64), nativeSounds.getDryFireSound()));
                return map;
            }).reloadCues(m.reloadCues()).equipSound(m.equipSound()).fireCycleCues(m.fireCycleCues())
                .topLoadConfig(m.topLoadConfig()).occupancy(m.occupancyOverrides())
                .animationAdjusters(m.animationAdjusters().toArray(AnimationAdjuster[]::new)).build();
            return new GunItem(new Item.Properties().stacksTo(1), profile) {
                @Override public void createGeoRenderer(java.util.function.Consumer<software.bernie.geckolib.animatable.client.GeoRenderProvider> sink) {
                    sink.accept(new dev.eotp.core.client.MagicBulletItemRenderer());
                }
            };
        });
        GATLING = EOTPCore.ITEMS.register("magic_bullet_gatling", () -> {
            GunProfile rifle = Guns.CLOCKWORK_RIFLE;
            var profile = GunProfile.builder(100, rifle.modifierSlots(), 100,
                    rifle.fireMode(), rifle.armPoseKind(), () -> {
                        var shot = rifle.baseProfile().deepCopy();
                        shot.set(ShotComponents.FIRE_DELAY, Value.of(2));
                        shot.set(ShotComponents.PARTICLE_TRAIL, new GatlingTrail());
                        shot.set(ShotComponents.MUZZLE_FLASH, new MuzzleFlashSettings(
                                EnumSet.noneOf(MuzzleFlashType.class), new ArrayList<>(), new HashSet<>(), new HashSet<>()));
                        shot.set(ShotComponents.CAMERA_RECOIL_MULTIPLIER, Value.of(.48));
                        var sounds = shot.getOrCreate(ShotComponents.GUNSHOT_SOUND);
                        shot.set(ShotComponents.GUNSHOT_SOUND, new GunShotSoundStack(
                                GunShotSoundSettings.of(net.minecraft.sounds.SoundEvents.EMPTY, 1, 1, -1, 0, 64), sounds.getDryFireSound()));
                        return shot;
                    }).reloadCues(odinReload()).equipSound(rifle.equipSound())
                    .fireCycleCues(rifle.fireCycleCues()).topLoadConfig(rifle.topLoadConfig())
                    .occupancy(rifle.occupancyOverrides()).build();
            return new GunItem(new Item.Properties().stacksTo(1), profile) {
                @Override public void createGeoRenderer(java.util.function.Consumer<software.bernie.geckolib.animatable.client.GeoRenderProvider> sink) {
                    sink.accept(new dev.eotp.core.client.MagicBulletItemRenderer(true));
                }
            };
        });
        TRINITY_REVOLVER = EOTPCore.ITEMS.register("trinity_revolver", () -> {
            var revolver = Guns.BLACKPOWDER_REVOLVER;
            var profile = GunProfile.builder(6, revolver.modifierSlots(), 51,
                    revolver.fireMode(), revolver.armPoseKind(), () -> {
                        var shot = revolver.baseProfile().deepCopy();
                        shot.set(ShotComponents.CAMERA_RECOIL, RecoilProfile.of(5.40f, .02f, 1.70f, 0));
                        shot.set(ShotComponents.DAMAGE, Value.of(20));
                        shot.set(ShotComponents.FIRE_DELAY, Value.of(5));
                        shot.set(ShotComponents.PARTICLE_TRAIL, new GatlingTrail());
                        shot.set(ShotComponents.MUZZLE_FLASH, new MuzzleFlashSettings(
                                EnumSet.noneOf(MuzzleFlashType.class), new ArrayList<>(), new HashSet<>(), new HashSet<>()));
                        var dry = shot.getOrCreate(ShotComponents.GUNSHOT_SOUND).getDryFireSound();
                        shot.set(ShotComponents.GUNSHOT_SOUND, new GunShotSoundStack(
                                new GunShotSoundSettings(TRINITY_FIRE, 1, 1, -1, 0, 64), dry));
                        return shot;
                    }).reloadCues(ReloadCueStack.of(new ReloadCue(0, PlayableSound.standard(TRINITY_RELOAD))))
                    .equipSound(PlayableSound.standard(TRINITY_EQUIP)).occupancy(revolver.occupancyOverrides()).build();
            return new GunItem(new Item.Properties().stacksTo(1), profile) {
                @Override public void createGeoRenderer(java.util.function.Consumer<software.bernie.geckolib.animatable.client.GeoRenderProvider> sink) {
                    sink.accept(new dev.eotp.core.client.TrinityRevolverRenderer());
                }
            };
        });
        NeoForge.EVENT_BUS.addListener(TrinityEquip::tick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, MagicBulletGun::windup);
        NeoForge.EVENT_BUS.addListener(MagicBulletGun::tick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, MagicBulletGun::impact);
        bus.addListener(MagicBulletSignal::register);
        bus.addListener(GatlingRelease::register);
        if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT)
            dev.eotp.core.client.MagicBulletEffects.Input.register();
    }
    private static void windup(GunAboutToShootEvent e) {
        var who=e.getEntity();
        if (!(who.level() instanceof ServerLevel level) || !e.getShotProfile().itemStack().is(ITEM.get()) || who==releasing) return;
        e.setCanceled(true);
        if (charges.containsKey(who)) return;
        charges.put(who,new Charge(who.getMainHandItem(),level,level.getGameTime()+WINDUP_TICKS));
        signal(level,who,0,who.getEyePosition(),who.getLookAngle());
        level.playSound(null,who.getX(),who.getY(),who.getZ(),CHARGE.get(),SoundSource.PLAYERS,0.85f,1);
    }
    private static void tick(EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof LivingEntity who) || !(who.level() instanceof ServerLevel level)) return;
        Charge c=charges.get(who);
        if(c==null)return;
        if(c.level()!=level || who.getMainHandItem()!=c.gun() || !who.isAlive() || GunItem.isReloading(c.gun())) {
            charges.remove(who);
            signal(level,who,3,who.getEyePosition(),who.getLookAngle());
        } else if(level.getGameTime()>=c.due()) {
            charges.remove(who);
            releasing=who;
            try {
                if(GunplayManager.tryFire(who,who.getLookAngle())!=FireOutcome.FIRED)
                    signal(level,who,3,who.getEyePosition(),who.getLookAngle());
            } finally {releasing=null;}
        }
    }
    public static void fired(ServerLevel level,Bullet bullet,int index) {
        if(index!=0 || !(bullet.getOwner() instanceof LivingEntity who)) return;
        var stack=bullet.getProfile().itemStack();
        if (stack.is(TRINITY_REVOLVER.get())) {
            signal(level, who, TRINITY_SHOT, bullet.position(), who.getLookAngle());
            return;
        }
        boolean gatling=stack.is(GATLING.get());
        if (!gatling && !stack.is(ITEM.get())) return;
        if (gatling) activeGatlings.put(who, true);
        Vec3 start=bullet.position(),dir=bullet.getDeltaMovement().normalize();
        if(dir.lengthSqr()<0.5)dir=who.getLookAngle();
        Vec3 end=level.clip(new ClipContext(start,start.add(dir.scale(22)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,who)).getLocation();
        if (gatling) {
            var intercept = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                    level, bullet, start, end, new net.minecraft.world.phys.AABB(start,end).inflate(1),
                    target -> target != who && !target.isSpectator() && target.isPickable());
            if (intercept != null) end = intercept.getLocation();
        }
        signal(level,who,gatling ? GATLING_SHOT : 1,start,end);
    }
    private static void impact(BulletImpactEvent e) {
        var b=e.getBullet();
        if(b.level() instanceof ServerLevel level && b.getOwner() instanceof LivingEntity who && (b.getProfile().itemStack().is(ITEM.get()) || b.getProfile().itemStack().is(GATLING.get()))
                && e.getRayTraceResult().getType()!=net.minecraft.world.phys.HitResult.Type.MISS)
            signal(level,who,b.getProfile().itemStack().is(GATLING.get()) ? GATLING_HIT : 2,e.getRayTraceResult().getLocation(),b.getDeltaMovement().normalize());
    }
    private static void signal(ServerLevel level, LivingEntity who,int phase,Vec3 p,Vec3 v) {
        PacketDistributor.sendToPlayersNear(level,null,p.x,p.y,p.z,96,new MagicBulletSignal(who.getId(),phase,p,v));
    }
}
