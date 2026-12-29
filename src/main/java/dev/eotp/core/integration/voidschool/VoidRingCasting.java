package dev.eotp.core.integration.voidschool;

import dev.eotp.core.integration.AoAStaffSpells;
import dev.eotp.core.integration.aoaspells.AoAScrollProjectiles;
import dev.eotp.core.integration.aoaspells.ScrollOrbit;
import dev.eotp.core.integration.aoaspells.ScrollStyle;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import top.theillusivec4.curios.api.CuriosApi;
import java.util.*;

/** Native Iron validation/events/mana. Only cadence, ring whitelist and origin belong to Core. */
public final class VoidRingCasting {
    public static final Set<String> ALLOWED=ScrollStyle.RING;
    public static final int INTERVAL=2;
    private static final Map<ServerPlayer,Integer> NEXT_SHOT=new WeakHashMap<>();
    private static final class State implements ICastData {
        int cursor,shots;
        final ItemStack ring;
        final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;
        State(ServerPlayer player){ring=equipped(player);dimension=player.level().dimension();}
        @Override public void reset(){cursor=0;shots=0;}
    }
    private VoidRingCasting(){}
    public static ItemStack equipped(LivingEntity entity){return CuriosApi.getCuriosInventory(entity).flatMap(inv->inv.findFirstCurio(VoidContent.RING.get())).map(result->result.stack()).orElse(ItemStack.EMPTY);}
    public static boolean allowed(ItemStack stack){
        if(!stack.is(ItemRegistry.SCROLL.get())||!ISpellContainer.isSpellContainer(stack))return false;
        var container=ISpellContainer.get(stack);if(container.getActiveSpellCount()!=1)return false;
        var data=container.getSpellAtIndex(0);return data.getSpell() instanceof AoAStaffSpells.StaffSpell&&ALLOWED.contains(data.getSpell().getSpellResource().getPath().replaceFirst("^aoa_",""))&&data.getLevel()>0&&data.getLevel()<=data.getSpell().getMaxLevel();
    }
    public static boolean loaded(ItemStack ring){for(var stack:ring.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).nonEmptyItems())if(allowed(stack))return true;return false;}
    /** Acquire once per shot. Iron's projectile owns all subsequent steering and spawn synchronization. */
    public static LivingEntity findTarget(ServerPlayer player){
        java.util.function.Predicate<net.minecraft.world.entity.Entity> eligible=entity->entity instanceof LivingEntity living
                &&dev.eotp.core.integration.aoaspells.ScrollCombat.eligible(player,living)
                &&living.isPickable()&&player.hasLineOfSight(living);
        var hit=io.redspace.ironsspellbooks.api.util.RaycastBuilder.begin(player.level(),player)
                .range(60).checkForBlocks(true).bbInflation(1).filter(eligible).build();
        if(hit instanceof net.minecraft.world.phys.EntityHitResult entityHit&&entityHit.getEntity() instanceof LivingEntity living)return living;
        Vec3 eye=player.getEyePosition(),look=player.getLookAngle();
        // A 30-degree half-angle cone within 32 blocks; do not scan or load distant chunks per projectile tick.
        return player.level().getEntitiesOfClass(LivingEntity.class,player.getBoundingBox().inflate(32),living->{
            Vec3 offset=living.getBoundingBox().getCenter().subtract(eye);
            return offset.lengthSqr()<=32*32&&look.dot(offset.normalize())>=Math.cos(Math.PI/6)&&eligible.test(living);
        }).stream().min(java.util.Comparator.comparingDouble(living->living.distanceToSqr(player))).orElse(null);
    }
    public static void begin(ServerPlayer player,MagicData magic){magic.setAdditionalCastData(new State(player));}
    /** Called only by the registered continuous spell, inside Iron's native casting tick. */
    public static void tick(ServerPlayer player,MagicData magic){
        if(!magic.isCasting()||!magic.getCastingSpellId().equals(VoidRingSpell.ID.toString()))return;
        var ring=equipped(player);
        if(!(magic.getAdditionalCastData() instanceof State state)||!player.isAlive()||player.isSpectator()
                ||player.containerMenu!=player.inventoryMenu||ring!=state.ring||player.level().dimension()!=state.dimension||!loaded(ring)){
            io.redspace.ironsspellbooks.network.casting.CancelCastPacket.cancelCast(player,true);return;
        }
        if(player.tickCount<NEXT_SHOT.getOrDefault(player,0))return;
        NEXT_SHOT.put(player,player.tickCount+INTERVAL);
        var contents=ring.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY);
        for(int i=0;i<VoidRingMenu.SIZE;i++){
            int slot=Math.floorMod(state.cursor++,VoidRingMenu.SIZE);if(slot>=contents.getSlots())continue;var scroll=contents.getStackInSlot(slot);if(!allowed(scroll))continue;
            var data=ISpellContainer.get(scroll).getSpellAtIndex(0);if(!(data.getSpell() instanceof AoAStaffSpells.StaffSpell spell))continue;int level=data.getLevel();
            if(!spell.canBeCastedBy(level,CastSource.SPELLBOOK,magic,player).isSuccess())continue;
            if(!spell.checkPreCastConditions(player.level(),level,player,magic))continue;
            if(NeoForge.EVENT_BUS.post(new SpellPreCastEvent(player,spell.getSpellId(),level,spell.getSchoolType(),CastSource.SPELLBOOK)).isCanceled())continue;
            LivingEntity target=findTarget(player);
            Vec3 aim=target==null?player.getEyePosition().add(player.getLookAngle().scale(60)):target.getBoundingBox().getCenter();
            int gate=ScrollOrbit.node(state.shots++);
            double time=ScrollOrbit.seconds(player.level().getGameTime(),0);
            double yaw=Math.toRadians(player.yBodyRot);
            Vec3 back=new Vec3(Math.sin(yaw),0,-Math.cos(yaw));Vec3 right=new Vec3(Math.cos(yaw),0,Math.sin(yaw));
            var offset=ScrollOrbit.offset(gate,time,player.getScale(),player.isCrouching());
            Vec3 origin=player.position().add(0,offset.y(),0)
                    .add(back.scale(offset.back())).add(right.scale(offset.x()));
            spell.onServerPreCast(player.level(),level,player,magic);
            // Native castSpell posts SpellOnCastEvent and debits/synchronizes mana; never manually subtract or fake a scroll use.
            try {
                AoAScrollProjectiles.castFrom(spell,player,origin,aim,target,gate,()->spell.castSpell(player.level(),level,player,CastSource.SPELLBOOK,false));
            } finally {
                // Preserve the one Iron channel even when a nested spell posts a callback.
                if(magic.isCasting()&&magic.getCastingSpellId().equals(VoidRingSpell.ID.toString()))magic.setAdditionalCastData(state);
            }
            break;
        }
    }
}

