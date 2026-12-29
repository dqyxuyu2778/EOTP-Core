package dev.eotp.core.integration.holy;

import dev.eotp.core.integration.voidschool.FuriosoContent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class HymnVolleys {
    private HymnVolleys(){}
    public static void soul(ServerLevel world,LivingEntity caster,LivingEntity target,Vec3 p,Vec3 dest,int tick){
        var orb=new SoulOrb(FuriosoContent.SOUL_ORB.get(),world);
        orb.launch(caster,7,(tick&1)==0);
        aim(orb,p,dest.subtract(p));orb.startVolley(target,p,dest.subtract(p));world.addFreshEntity(orb);
    }
    public static void spirit(ServerLevel world,LivingEntity caster,Vec3 p,Vec3 dir,float power){
        var shot=new PinkFeatherFlight(FuriosoContent.PINK_FEATHER.get(),world);
        shot.launch(caster,power);aim(shot,p,dir);world.addFreshEntity(shot);
    }
    private static void aim(net.minecraft.world.entity.Entity e,Vec3 p,Vec3 dir){
        e.moveTo(p.x,p.y,p.z,(float)Math.toDegrees(Math.atan2(-dir.x,dir.z)),(float)-Math.toDegrees(Math.atan2(dir.y,dir.horizontalDistance())));
    }
}
