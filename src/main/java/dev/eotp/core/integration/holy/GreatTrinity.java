package dev.eotp.core.integration.holy;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.voidschool.*;
import io.redspace.ironsspellbooks.api.events.*;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.CastType;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import top.theillusivec4.curios.api.CuriosApi;

@EventBusSubscriber(modid=EOTPCore.MOD_ID)
public final class GreatTrinity {
    private static final String NEXT_CUT="eotpGreatTrinityNextCut";
    private GreatTrinity() {}
    public static boolean equipped(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).flatMap(i->i.findFirstCurio(VoidContent.GREAT_TRINITY.get())).isPresent();
    }
    static LivingEntity target(LivingEntity caster) {
        if(caster instanceof ServerPlayer player) {
            LivingEntity enemy=VoidRingCasting.findTarget(player);
            if(enemy!=null && AetherArtEntity.eligible(caster,enemy)) return enemy;
        }
        return null;
    }
    static void spiritHit(LivingEntity caster,LivingEntity victim) {
        if(victim instanceof Mob mob && !mob.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES)
                && equipped(caster)) {
            mob.getNavigation().stop();
            mob.addEffect(new MobEffectInstance(VoidArsenalContent.SPIRIT_PAUSE,20,0,false,false,false));
        }
    }
    public static boolean paused(Mob mob) { return mob.hasEffect(VoidArsenalContent.SPIRIT_PAUSE); }
    @SubscribeEvent public static void spellDamage(SpellDamageEvent event) {
        var src=event.getSpellDamageSource();
        if(src.spell()!=null && src.spell().getSchoolType().getId().equals(VoidContent.AETHER_SCHOOL_ID)
                && src.getEntity() instanceof LivingEntity caster && equipped(caster))
            event.setAmount(event.getAmount()*2);
    }
    @SubscribeEvent public static void onCast(SpellOnCastEvent event) {
        if(!(event.getEntity() instanceof ServerPlayer caster) || !equipped(caster)
                || SpellRegistry.getSpell(event.getSpellId()).getCastType()==CastType.CONTINUOUS) return;
        var target=target(caster);
        var effect=AetherArtEntity.spawn(caster.serverLevel(),caster,AetherArtSpell.Art.VALKYRIE,1,
                VoidContent.VALKYRIE.get().getSpellPower(1,caster));
        effect.pursuitTarget=target;
        if(target!=null) effect.setPos(target.position());
    }
    @SubscribeEvent public static void hurt(LivingDamageEvent.Post event) {
        var victim=event.getEntity();
        if(!(victim.level() instanceof ServerLevel server) || event.getNewDamage()<=0) return;
        var source=event.getSource();
        if(source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() instanceof ServerPlayer attacker
                && equipped(attacker) && AetherArtEntity.eligible(attacker,victim)) {
            long now=server.getGameTime();
            if(now>=attacker.getPersistentData().getLong(NEXT_CUT)) {
                attacker.getPersistentData().putLong(NEXT_CUT,now+10);
                TrinityImpact.spawn(server,TrinityImpact.MATERIAL,0,victim.getBoundingBox().getCenter(),victim,
                        attacker,ItemStack.EMPTY,VoidContent.TRINITY_MATERIAL.get().getSpellPower(1,attacker),attacker.getLookAngle());
            }
        }
        if(victim instanceof ServerPlayer wearer && wearer.isAlive() && equipped(wearer)
                && !(source.getDirectEntity() instanceof SoulOrb incoming && incoming.retaliation)) {
            var orb=new SoulOrb(FuriosoContent.SOUL_ORB.get(),server);
            orb.launch(wearer,VoidContent.TRINITY_SOUL.get().getSpellPower(1,wearer),false);
            var enemy=source.getEntity() instanceof LivingEntity actor && AetherArtEntity.eligible(wearer,actor)?actor:target(wearer);
            orb.seek(enemy);orb.retaliation=true;server.addFreshEntity(orb);
        }
    }
}
