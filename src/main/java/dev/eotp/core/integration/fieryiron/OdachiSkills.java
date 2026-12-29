package dev.eotp.core.integration.fieryiron;

import com.github.L_Ender.cataclysm.init.ModSounds;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class OdachiSkills {
    static final int[] PURSUIT={28,51,74,97,120}, QUAKE={26,59,94};
    final Set<Integer> struck=new HashSet<>();
    static Vec3 rotate(Vec3 p,float yaw){return p.yRot(-yaw*(float)Math.PI/180);}
    static Vec3 edge(FieryIronIgnis b,OdachiMotion.Move m,float t,int slot){
        return b.position().add(rotate(m.edge(t,slot),b.odachiCast().getFloat("Yaw")));
    }
    static Vec3 aim(FieryIronIgnis b){
        var cast=b.odachiCast();
        var target=b.level().getEntity(cast.getInt("Target"));
        return target instanceof LivingEntity living && living.isAlive()?living.getBoundingBox().getCenter():
                b.position().add(rotate(new Vec3(0,1,7),cast.getFloat("Yaw")));
    }
    static Vec3 point(CompoundTag tag,String key){
        return new Vec3(tag.getDouble(key+"X"),tag.getDouble(key+"Y"),tag.getDouble(key+"Z"));
    }
    static void point(CompoundTag tag,String key,Vec3 p){
        tag.putDouble(key+"X",p.x);tag.putDouble(key+"Y",p.y);tag.putDouble(key+"Z",p.z);
    }
    record Ray(Vec3 a,Vec3 b){}
    static Ray reinforced(FieryIronIgnis b,Vec3 center,int i){
        float yaw=b.odachiCast().getFloat("Yaw");
        Vec3[] dirs={new Vec3(.13,1,-.10),new Vec3(.61,1,-.18),new Vec3(1,-.38,.25),new Vec3(.09,-1,.32)};
        Vec3[] offsets={new Vec3(0,0,-.69),new Vec3(-.75,.06,-.19),new Vec3(0,.44,-.31),new Vec3(.81,-.19,.13)};
        Vec3 mid=center.add(rotate(offsets[i],yaw)), v=rotate(dirs[i].normalize().scale(2.6),yaw);
        return new Ray(mid.subtract(v),mid.add(v));
    }
    static int count(int stage){return stage==0?3:12;}
    static double angle(int stage,int i){
        return Math.toRadians(stage==0?(i-1)*26:i*30+(stage==2?15:0));
    }
    static double radius(int stage,double age){
        return ((stage==0?7:6.5)*age+2.8*Math.log1p(age)-12*Math.expm1(-age/1.85))/16;
    }
    static double height(int stage,double age){
        return (stage==0?68:62.56)*(-Math.expm1(-Math.pow(age/3.2,1.40)))/16;
    }
    static Vec3 direction(FieryIronIgnis b,int stage,int i){
        double a=angle(stage,i);
        return rotate(new Vec3(Math.sin(a),0,Math.cos(a)),b.odachiCast().getFloat("Yaw"));
    }
    static Vec3 waveOrigin(FieryIronIgnis b,int stage){return point(b.odachiCast(),"Wave"+stage);}
    static double breadth(int stage,double age){
        return Math.min(Math.min(18*(-Math.expm1(-age/2.3))/16,.28*height(stage,age)),.5*radius(stage,age)/1.32);
    }
    void tick(FieryIronIgnis boss,OdachiMotion.Move move,int t){
        var tag=boss.odachiCast();
        switch(move.name()){
            case "MAGIC_ATTACK" -> {
                for(int at:PURSUIT) if(t==at){
                    Vec3 a=edge(boss,move,t,1),target=aim(boss),b=target.add(target.subtract(a).normalize().scale(2));
                    var next=tag.copy();point(next,"StartCut",a);point(next,"EndCut",b);next.putInt("Release",t);
                    boss.updateOdachi(next); struck.clear();hit(boss,new Ray(a,b),.36);sound(boss);
                }
            }
            case "REINFORCED_SMASH","REINFORCED_SMASH_SOUL" -> {
                if(t==23 || t==42){
                    var center=aim(boss);var next=tag.copy();point(next,"Aim",center);next.putInt("Release",t);
                    boss.updateOdachi(next);struck.clear();
                    for(int i=t==23?0:1;i<=(t==23?0:3);i++)hit(boss,reinforced(boss,center,i),.34);
                    sound(boss);
                }
            }
            case "EARTH_SHUDDERS_ATTACK" -> {
                for(int s=0;s<3;s++){
                    int age=t-QUAKE[s];
                    if(age<0 || age>=22)continue;
                    if(age==0){
                        var next=boss.odachiCast().copy();point(next,"Wave"+s,edge(boss,move,t,2));boss.updateOdachi(next);
                        struck.clear();sound(boss);
                    }
                    Vec3 origin=waveOrigin(boss,s);
                    double extent=radius(s,age)+2;
                    var nearby=candidates(boss,new AABB(origin.add(-extent,-1,-extent),origin.add(extent,height(s,age)+1,extent)));
                    if(nearby.isEmpty())continue;
                    for(int i=0;i<count(s);i++){
                        Vec3 f=direction(boss,s,i);
                        for(int k=0;k<8;k++){
                            double h=(k+.5)/8, bow=(Math.sqrt(1-Math.pow((2*h-1)*.970296,2))-.241922)/.758078;
                            double offset=.4-1.72*(1-bow)-.245*Math.pow(Math.max(0,bow),1.15);
                            double last=Math.max(0,age-1);
                            Vec3 a=origin.add(f.scale(radius(s,last)+offset*breadth(s,last))).add(0,h*height(s,last),0);
                            Vec3 b=origin.add(f.scale(radius(s,age)+offset*breadth(s,age))).add(0,h*height(s,age),0);
                            hit(boss,new Ray(a,b),.30,nearby);
                        }
                    }
                }
            }
            default -> {
                boolean spin=move.name().equals("SMASH");
                boolean swing=spin?(t>=14&&t<=16 || t>=30&&t<=37):(t>=24&&t<=30);
                if(!swing)return;
                if(t==(spin?14:24) || spin&&t==30){struck.clear();sound(boss);}
                for(int slot=1;slot<=2;slot++)
                    hit(boss,new Ray(edge(boss,move,t-1,slot),edge(boss,move,t,slot)),.55);
                hit(boss,new Ray(edge(boss,move,t,0),edge(boss,move,t,2)),.45);
            }
        }
    }
    static void sound(FieryIronIgnis b){b.playSound(ModSounds.STRONGSWING.get(),1.2f,.85f);}
    void particles(FieryIronIgnis boss, OdachiMotion.Move move, int tick) {
        if (!move.name().equals("EARTH_SHUDDERS_ATTACK")) return;
        for (int stage=0; stage<QUAKE.length; stage++) {
            int age=tick-QUAKE[stage];
            if (age<1 || age>=22 || !boss.odachiCast().contains("Wave"+stage+"X")) continue;
            for (int i=0; i<count(stage); i++) {
                Vec3 forward=direction(boss,stage,i);
                Vec3 origin=waveOrigin(boss,stage);
                for (int n=0; n<2; n++) {
                    double lag=boss.getRandom().nextDouble()*1.2;
                    double rise=.06+boss.getRandom().nextDouble()*.28;
                    Vec3 at=origin.add(forward.scale(radius(stage,Math.max(0,age-lag))-breadth(stage,age)))
                            .add(0,rise*height(stage,age),0);
                    boss.level().addParticle(ParticleTypes.FLAME,at.x,at.y,at.z,-forward.x*.04,.06,-forward.z*.04);
                }
            }
        }
    }
    private List<LivingEntity> candidates(FieryIronIgnis boss,AABB bounds) {
        return boss.level().getEntitiesOfClass(LivingEntity.class,bounds,
                e->e!=boss && !(e instanceof FieryIronIgnis) && e.isAlive() && !e.isSpectator() && !boss.isAlliedTo(e));
    }
    private void hit(FieryIronIgnis b,Ray ray,double width){
        hit(b,ray,width,candidates(b,new AABB(ray.a,ray.b).inflate(width)));
    }
    private void hit(FieryIronIgnis b,Ray ray,double width,List<LivingEntity> targets){
        for(var target:targets){
            if(struck.contains(target.getId()))continue;
            var box=target.getBoundingBox().inflate(width);
            if(box.contains(ray.a)||box.clip(ray.a,ray.b).isPresent()){
                struck.add(target.getId());
                target.hurt(b.damageSources().mobAttack(b),(float)b.getAttributeValue(Attributes.ATTACK_DAMAGE));
            }
        }
    }
}
