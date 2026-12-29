package dev.eotp.core.integration.aoaspells;

import dev.eotp.core.integration.AoAStaffSpells.StaffSpell;
import io.redspace.ironsspellbooks.api.util.Utils;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

/** Special paths still enter the same Iron damage or teleport events. */
final class ScrollSpecial {
    private ScrollSpecial() {}
    static void split(ServerLevel world,AoAScrollMissile parent,LivingEntity caster,LivingEntity first,Vec3 at){
        // Each child has a distinct initial target. No recursion or second strike on the parent victim.
        List<LivingEntity> candidates=ScrollCombat.nearby(world,caster,at,5.5);
        candidates.removeIf(e->first==e||!e.isPickable()||world.clip(new ClipContext(at,e.getBoundingBox().getCenter(),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,caster)).getType()!=HitResult.Type.MISS);
        Vec3 forward=parent.getDeltaMovement().normalize();
        if(forward.lengthSqr()<1.e-6)forward=caster.getLookAngle();
        Vec3 side=forward.cross(new Vec3(0,1,0)).normalize();
        if(side.lengthSqr()<1.e-6)side=new Vec3(1,0,0);
        for(int i=0;i<ScrollRules.SPLINTERS;i++){
            var next=i<candidates.size()?candidates.get(i):null;
            double sweep=(i-1)*.88;
            Vec3 dir=next==null?forward.scale(.71).add(side.scale(sweep)).add(0,.76-.32*Math.abs(sweep),0)
                                  :next.getBoundingBox().getCenter().subtract(at).normalize().add(0,.24,0);
            AoAScrollProjectiles.launch(world,caster,ScrollStyle.FIREFLY,parent.rank(),parent.getDamage(),parent.gate(),
                    at,dir.normalize(),next,first.getUUID(),false);
        }
    }

    /** Fold to a safe point on the near side of the hit. Never force-load a chunk or cross a wall. */
    static void warp(ServerLevel world,StaffSpell spell,LivingEntity caster,Vec3 at,Vec3 velocity){
        if(caster.isPassenger()||caster.isSleeping()||!caster.isAlive())return;
        Vec3 in=velocity.multiply(1,0,1).normalize();
        double margin=.28+caster.getBbWidth()*.52;
        for(double back:new double[]{margin,margin+.65,margin+1.25}){
            Vec3 column=at.subtract(in.scale(back));
            if(!world.hasChunkAt(BlockPos.containing(column)))continue;
            var floor=world.clip(new ClipContext(column.add(0,.39,0),column.add(0,-3,0),
                    ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,caster));
            if(floor.getType()!=HitResult.Type.BLOCK||floor.getDirection()!=net.minecraft.core.Direction.UP)continue;
            var to=floor.getLocation().add(0,.015,0);
            if(!world.getWorldBorder().isWithinBounds(BlockPos.containing(to)))continue;
            var box=caster.getBoundingBox().move(to.subtract(caster.position()));
            if(!world.noCollision(caster,box)||world.containsAnyLiquid(box))continue;
            var sight=world.clip(new ClipContext(caster.getEyePosition(),to.add(0,caster.getEyeHeight(),0),
                    ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,caster));
            if(sight.getType()!=HitResult.Type.MISS)continue;
            if(Utils.handleSpellTeleport(spell,caster,to))caster.fallDistance=0;
            return;
        }
    }
}
