package dev.eotp.core.integration.fieryiron;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.revelation.PillarLightRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class OdachiVisuals {
    static final RenderType SLASH=PillarLightRenderer.arsenalSlash(EOTPCore.id("textures/entity/fiery_iron/odachi_edge.png"));
    private static final Vec3 UP=new Vec3(0,1,0);

    private static void vertex(VertexConsumer out,PoseStack p,Vec3 pos,int frame,double u,double v,float alpha){
        double x=((frame%5)*196+2.5+191*u)/980.;
        double y=((frame/5)*72+21.5+33*v)/432.;
        out.addVertex(p.last(),(float)pos.x,(float)pos.y,(float)pos.z).setUv((float)x,(float)y)
                .setColor(255,243,219,Mth.clamp((int)(alpha*255),0,255));
    }
    static void straight(PoseStack p,MultiBufferSource buffers,Vec3 a,Vec3 b,Vec3 eye,double width,float age,float life){
        if(age<0||age>=life || a.distanceToSqr(b)<1.e-8)return;
        Vec3 delta=b.subtract(a);
        Vec3 n=delta.cross(eye.subtract(a)).normalize();
        if(n.lengthSqr()<.1)n=delta.cross(UP).normalize();
        if(n.lengthSqr()<.1)n=new Vec3(1,0,0);
        var out=buffers.getBuffer(SLASH);
        int frame=Math.clamp(Math.round(age/life*26),0,26);
        for(int i=0;i<24;i++){
            double u=i/24.,v=(i+1)/24.;
            Vec3 left=a.lerp(b,u),right=a.lerp(b,v);
            Vec3 w=n.scale(width*Math.sqrt(1-Math.pow(2*u-1, 6)));
            Vec3 z=n.scale(width*Math.sqrt(1-Math.pow(2*v-1, 6)));
            double y0=OdachiRidge.AT[frame][i],y1=OdachiRidge.AT[frame][i+1];
            vertex(out,p,left.subtract(w),frame,.035+.93*u,y0-.48,1);
            vertex(out,p,left.add(w),frame,.035+.93*u,y0+.48,1);
            vertex(out,p,right.add(z),frame,.035+.93*v,y1+.48,1);
            vertex(out,p,right.subtract(z),frame,.035+.93*v,y1-.48,1);
        }
    }
    static void draw(FieryIronIgnis b,float partial,PoseStack p,MultiBufferSource buf){
        var move=b.odachiMove();if(move==null||!b.isAlive())return;
        float t=b.odachiAge(partial);
        if(t<0||t>=move.duration())return;
        var tag=b.odachiCast();
        Vec3 base=b.getPosition(partial),eye=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        p.pushPose();p.translate(-base.x,-base.y,-base.z);
        switch(move.name()){
            case "MAGIC_ATTACK" -> {
                for(int at:OdachiSkills.PURSUIT) if(t>=at-18 && t<at){
                    var a=OdachiSkills.edge(b,move,t,1);
                    var end=a.lerp(OdachiSkills.aim(b),Math.min(1,(t-at+19)/5.));
                    straight(p,buf,a,end,eye,.05f,2,8);
                }
                int at=tag.getInt("Release");
                if(at>0 && t-at<18.5){
                    straight(p,buf,OdachiSkills.point(tag,"StartCut"),OdachiSkills.point(tag,"EndCut"),eye,.55f,t-at,18.5f);
                    FractureLens.seen(b);
                }
            }
            case "REINFORCED_SMASH","REINFORCED_SMASH_SOUL" -> {
                int at=tag.getInt("Release");
                if(at>0)for(int i=at==23?0:1;i<=(at==23?0:3);i++){
                    var ray=OdachiSkills.reinforced(b,OdachiSkills.point(tag,"Aim"),i);
                    straight(p,buf,ray.a(),ray.b(),eye,.59,t-at,at==23?10:12);
                }
            }
            case "EARTH_SHUDDERS_ATTACK" -> {
                for(int s=0;s<3;s++){
                    float age=t-OdachiSkills.QUAKE[s];
                    melee(p,buf,b,move,t,OdachiSkills.QUAKE[s]-4,OdachiSkills.QUAKE[s],1.1f,true);
                    if(age<0||age>=22||!tag.contains("Wave"+s+"X"))continue;
                    for(int i=0;i<OdachiSkills.count(s);i++)crescent(p,buf,b,s,i,age);
                }
            }
            case "SMASH" -> {
                melee(p,buf,b,move,t,13,16,2.8f,false);
                melee(p,buf,b,move,t,30,37,2.2f,true);
            }
            case "SWING_UPPERCUT" -> {
                melee(p,buf,b,move,t,23,30,3.5f,false);
                straight(p,buf,OdachiSkills.edge(b,move,24,1),OdachiSkills.edge(b,move,30,1),eye,.46,t-24,16);
            }
        }
        p.popPose();
    }
    private static void melee(PoseStack p,MultiBufferSource buf,FieryIronIgnis boss,OdachiMotion.Move m,
                              float t,int start,int end,float window,boolean tip){
        if(t<start||t>=end+window)return;
        float h=Math.min(t,end),tail=Math.max(start,t-window);
        int frame=Math.clamp(Math.round((t-start)/(end+window-start)*26),0,26);
        float fade=Mth.clamp((end+window-t)/window,0,1);
        var out=buf.getBuffer(SLASH);
        Vec3 lastTip=null,lastHeel=null;
        for(int i=0;i<=16;i++){
            float f=i/16f,s=Mth.lerp(f,tail,h);
            Vec3 k=OdachiSkills.edge(boss,m,s,2),g=OdachiSkills.edge(boss,m,s,0);
            float span=tip?(.035f+(m.name().equals("SMASH")?.37f:.15f)*Mth.clamp((s-start)/3.5f,0,1)):.83f;
            g=k.lerp(g,span*(.13+.87*f));
            if(i>0){
                vertex(out,p,lastTip,frame,(i-1)/16.,.58,fade);vertex(out,p,lastHeel,frame,(i-1)/16.,.30,fade);
                vertex(out,p,g,frame,f,.30,fade);vertex(out,p,k,frame,f,.58,fade);
            }
            lastTip=k;lastHeel=g;
        }
        if(tip && lastTip!=null){
            Vec3 e=lastTip.subtract(lastHeel).normalize();
            Vec3 eye=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 offset=e.cross(eye.subtract(lastTip)).normalize().scale(.035);
            vertex(out,p,lastTip,frame,.43,.60,fade);vertex(out,p,lastHeel.add(offset),frame,.70,.48,fade);
            vertex(out,p,lastHeel,frame,.71,.58,fade);vertex(out,p,lastHeel.subtract(offset),frame,.70,.47,fade);
        }
    }
    private static void crescent(PoseStack p,MultiBufferSource buf,FieryIronIgnis b,int stage,int index,float age){
        Vec3 f=OdachiSkills.direction(b,stage,index),side=f.cross(UP);
        Vec3 origin=OdachiSkills.waveOrigin(b,stage).add(f.scale(OdachiSkills.radius(stage,age)));
        double h=OdachiSkills.height(stage,age),w=OdachiSkills.breadth(stage,age);
        float fade=Math.min(1,(22-age)/4);int frame=Math.min(18,Math.round(3+.45f*age+index*3%4));
        var out=buf.getBuffer(SLASH);
        Vec3[] prev=null;
        double pv=0;
        double[] bands={.60,.50,.34,.50};
        for(int k=0;k<=18;k++){
            double a=Math.toRadians(-76+152.*k/18),v=.5+.5*Math.sin(a)/Math.sin(Math.toRadians(76));
            double bow=Math.max(0,(Math.cos(a)-Math.cos(Math.toRadians(76)))/(1-Math.cos(Math.toRadians(76))));
            Vec3 front=origin.add(0,h*v,0).add(f.scale((.40-1.72*(1-bow))*w));
            Vec3 rear=front.subtract(f.scale(.49*Math.pow(bow,1.15)*w)),ridge=rear.lerp(front,.63);
            Vec3 half=side.scale(.125*bow*w);
            Vec3[] row={front,ridge.add(half),rear,ridge.subtract(half)};
            if(prev!=null) for(int j=0;j<4;j++){
                int n=(j+1)%4;
                vertex(out,p,prev[j],frame,.16+.62*pv,bands[j],fade);vertex(out,p,row[j],frame,.16+.62*v,bands[j],fade);
                vertex(out,p,row[n],frame,.16+.62*v,bands[n],fade);vertex(out,p,prev[n],frame,.16+.62*pv,bands[n],fade);
            }
            prev=row;pv=v;
        }
    }
}
