package dev.eotp.moreplanets;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.sounds.SoundEvents;

public final class PlanetMobs {
    private static boolean purloniteImmune(MobEffectInstance effect) { return effect.is(ExpansionContent.PURLONITE); }
    private static void purloniteHit(Entity target, LivingEntity attacker) {
        if (target instanceof LivingEntity living) { living.addEffect(new MobEffectInstance(ExpansionContent.PURLONITE,120,1),attacker); attacker.playSound(ExpansionContent.INFECTED_ATTACK.get(),1,1); }
    }
    public static final class ZeliusZombie extends Zombie {
        public ZeliusZombie(EntityType<? extends Zombie> type,Level level) { super(type,level); }
        @Override public boolean canBeAffected(MobEffectInstance effect) { return !purloniteImmune(effect)&&super.canBeAffected(effect); }
        @Override public boolean doHurtTarget(Entity target) { boolean hit=super.doHurtTarget(target); if(hit) purloniteHit(target,this); return hit; }
        @Override protected boolean convertsInWater() { return false; }
        @Override protected void populateDefaultEquipmentSlots(net.minecraft.util.RandomSource random,DifficultyInstance difficulty) {
            super.populateDefaultEquipmentSlots(random,difficulty);
            if(random.nextFloat()<.1F) setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("moreplanets",random.nextInt(3)==0?"illenium_sword":"illenium_pickaxe"))));
        }
    }
    public static final class ZeliusSkeleton extends Skeleton {
        public ZeliusSkeleton(EntityType<? extends Skeleton> type,Level level) { super(type,level); }
        @Override public boolean canBeAffected(MobEffectInstance effect) { return !purloniteImmune(effect)&&super.canBeAffected(effect); }
        @Override public boolean doHurtTarget(Entity target) { boolean hit=super.doHurtTarget(target); if(hit) purloniteHit(target,this); return hit; }
        @Override protected void populateDefaultEquipmentSlots(net.minecraft.util.RandomSource random,DifficultyInstance difficulty) { super.populateDefaultEquipmentSlots(random,difficulty); setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ExpansionContent.SPACE_BOW.get())); }
        @Override public boolean canFireProjectileWeapon(ProjectileWeaponItem item) { return item instanceof BowItem; }
        @Override protected AbstractArrow getArrow(ItemStack ammo,float power,ItemStack weapon) { return net.minecraft.world.entity.projectile.ProjectileUtil.getMobArrow(this,new ItemStack(ExpansionContent.ARROW.get()),power,weapon); }
    }
    public static final class ZeliusCreeper extends Creeper {
        public ZeliusCreeper(EntityType<? extends Creeper> type,Level level) { super(type,level); }
        @Override public boolean canBeAffected(MobEffectInstance effect) { return !purloniteImmune(effect)&&super.canBeAffected(effect); }
        @Override public boolean causeFallDamage(float distance,float multiplier,DamageSource source) {
            boolean damaged=super.causeFallDamage(distance,multiplier,source);
            if(!level().isClientSide&&distance>=5&&getHealth()<=0) level().explode(this,getX(),getY(),getZ(),isPowered()?6:3,Level.ExplosionInteraction.MOB);
            return damaged;
        }
    }
    public static final class CheeseSlime extends Slime {
  @Override protected net.minecraft.sounds.SoundEvent getJumpSound() {
   return isTiny() ? dev.eotp.moreplanets.PlanetSounds.SMALL_JUMP.get() : super.getJumpSound();
  }
        public CheeseSlime(EntityType<? extends Slime> type,Level level) { super(type,level); }
        @Override protected int getJumpDelay() { return random.nextInt(50)+25; }
        @Override protected ParticleOptions getParticleType() { return new ItemParticleOption(ParticleTypes.ITEM,new ItemStack(ExpansionContent.SLIMEBALL.get())); }
        @Override public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level,MobSpawnType reason) { return level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL; }
        // Native Slime splits through getType(), preserving the cheese variant and its NBT size.
    }
    public static final class InfectedSpider extends Spider {
        public InfectedSpider(EntityType<? extends Spider> type,Level level) { super(type,level); }
        @Override public boolean canBeAffected(MobEffectInstance effect) { return !effect.is(ExpansionContent.SPORE)&&super.canBeAffected(effect); }
        @Override public boolean doHurtTarget(Entity target) {
            boolean hit=super.doHurtTarget(target);
            if(hit&&target instanceof Player player&&!player.isCreative()) player.addEffect(new MobEffectInstance(ExpansionContent.SPORE,40,0),this);
            return hit;
        }
        @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level,DifficultyInstance difficulty,MobSpawnType reason,SpawnGroupData data) { return data; }
    }
}
