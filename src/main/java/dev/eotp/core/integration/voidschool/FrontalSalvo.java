package dev.eotp.core.integration.voidschool;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

/** One short-lived selection per server wave. No searches on the client or in projectile ticks. */
final class FrontalSalvo {
    private final Vec3 base,forward,right;
    private final List<FrontBarrage.Point> points;
    private final Set<Integer> struck=new HashSet<>();
    static Vec3 direction(ServerPlayer p){
        Vec3 d=p.getLookAngle().multiply(1,0,1);
        if(d.lengthSqr()<1.e-6)return Vec3.directionFromRotation(0,p.getYRot());
        return d.normalize();
    }
    FrontalSalvo(ServerPlayer p,Vec3 base,Vec3 forward,int wave) {
        this.base=base;this.forward=forward;
        right=new Vec3(forward.z,0,-forward.x);
        var targets=new ArrayList<FrontBarrage.Point>();
        Vec3 mid=base.add(forward.scale(FrontBarrage.DEPTH*.5));
        double dx=Math.abs(forward.x)*FrontBarrage.DEPTH*.5+Math.abs(right.x)*FrontBarrage.EDGE;
        double dz=Math.abs(forward.z)*FrontBarrage.DEPTH*.5+Math.abs(right.z)*FrontBarrage.EDGE;
        var area=new AABB(mid.x-dx,mid.y-7,mid.z-dz,mid.x+dx,mid.y+12,mid.z+dz);
        for(var target:p.level().getEntitiesOfClass(LivingEntity.class,area,t->t!=p&&t.isPickable())){
            var r=target.getBoundingBox().getCenter().subtract(base);
            double x=r.dot(right),z=r.dot(forward);
            if(!FrontBarrage.contains(x,r.y,z))continue;
            if(!TrinityImpact.canHit(p,target) || !p.hasLineOfSight(target))continue;
            targets.add(new FrontBarrage.Point(target.getId(),x,r.y,z));
        }
        points=FrontBarrage.plan(wave,targets);
    }
    FrontBarrage.Point fromGate(int slot,int n){return FrontBarrage.pick(points,slot,n);}
    Vec3 destination(ServerPlayer p,FrontBarrage.Point point){
        Vec3 q=base.add(forward.scale(point.z())).add(right.scale(point.x()));
        if(point.id()>=0)return q.add(0,point.y(),0);
        var top=q.add(0,6,0);
        var hit=p.level().clip(new ClipContext(top,q.add(0,-7,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        return hit.getType()==HitResult.Type.MISS?q.add(0,.05,0):hit.getLocation().add(0,.025,0);
    }
    boolean inside(Vec3 position){
        var r=position.subtract(base);
        return FrontBarrage.contains(r.dot(right),r.y,r.dot(forward));
    }
    boolean mark(int entityId){return struck.add(entityId);}
}
