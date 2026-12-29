package dev.eotp.core.integration.revelation;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;

final class RitualGeometry extends RenderType {
    private RitualGeometry(String n,VertexFormat f,VertexFormat.Mode m,int len,boolean a,boolean b,Runnable start,Runnable end){super(n,f,m,len,a,b,start,end);}
    static final RenderType FX=create("revelation_light",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,8192,false,false,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    private static void vertex(VertexConsumer v,PoseStack p,Vec3 a,int c){v.addVertex(p.last(),(float)a.x,(float)a.y,(float)a.z).setColor(c);}
    static void quad(VertexConsumer v,PoseStack p,Vec3 a,Vec3 b,Vec3 c,Vec3 d,int color){vertex(v,p,a,color);vertex(v,p,b,color);vertex(v,p,c,color);vertex(v,p,d,color);}
    static void line(VertexConsumer v,PoseStack p,Vec3 a,Vec3 b,double width,int c){
        Vec3 axis=b.subtract(a).normalize();
        Vec3 n=axis.cross(abs(axis.y)>.9?new Vec3(1,0,0):new Vec3(0,1,0)).normalize().scale(width);
        for(Vec3 side:new Vec3[]{n,axis.cross(n)})quad(v,p,a.add(side),b.add(side),b.subtract(side),a.subtract(side),c);
    }
}
