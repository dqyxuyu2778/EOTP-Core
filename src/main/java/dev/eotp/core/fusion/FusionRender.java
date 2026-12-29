package dev.eotp.core.fusion;

import static dev.eotp.core.fusion.FusionCurtain.mix;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** All coordinates are relative to the center of the actual core. No camera-facing beam texture. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
public final class FusionRender implements BlockEntityRenderer<FusionCore> {
    private static final Vec3 UP=new Vec3(0,1,0);
    private static final Vec3 NORTH=new Vec3(0,0,-1);
    private static final double TAU=Math.PI*2;
    private static final class Glow extends RenderType {
        private Glow(){
            super("eotp_aurora",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,256,false,false,()->{},()->{});
        }
        // A liquid needs a coloured, translucent surface. Additive blending washes out amber on light blocks.
        static final RenderType JUICE=create("eotp_fusion_juice",DefaultVertexFormat.POSITION_COLOR,
                VertexFormat.Mode.QUADS,65536,false,true,CompositeState.builder()
                .setShaderState(POSITION_COLOR_SHADER).setCullState(CULL)
                .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE)
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY).createCompositeState(false));
        static final RenderType CURTAIN=create("eotp_aurora_curtain",DefaultVertexFormat.POSITION_COLOR,
                VertexFormat.Mode.QUADS,65536,false,false,CompositeState.builder()
                .setShaderState(POSITION_COLOR_SHADER).setCullState(NO_CULL)
                .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE)
                .setTransparencyState(LIGHTNING_TRANSPARENCY).createCompositeState(false));
    }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(FusionMachines.CORES.get(),ctx -> new FusionRender());
        e.registerBlockEntityRenderer(FusionMachines.EMITTERS.get(),ctx -> new PortItem());
    }
    // At most 54 ports, so each channel fits in 16 bits even for all-white lenses.
    private static long channels(int color) {
        return ((long)(color>>16 & 255)<<32) | ((long)(color>>8 & 255)<<16) | (color & 255);
    }
    private static int mean(long sum,int n) {
        return ((int)(sum>>>32)/n<<16) | ((int)(sum>>>16 & 65535)/n<<8) | (int)(sum & 65535)/n;
    }
    private static double sat(double x) { return Math.max(0,Math.min(1,x)); }
    private static double smooth(double lo,double hi,double x) {
        double f=sat((x-lo)/(hi-lo));
        return f*f*(3-2*f);
    }
    private static double seconds(Level world,float pt){
        return ((world.getGameTime()%240000L)+pt)*.05;
    }
    private static void item(Level world,PoseStack pose,MultiBufferSource buffers,ItemStack stack,
                             Vec3 center,double rotation,double scale,int light,int overlay) {
        if (stack.isEmpty() || scale<=0) return;
        pose.pushPose();
        try {
            pose.translate(center.x,center.y,center.z);
            var camera=Minecraft.getInstance().gameRenderer.getMainCamera();
            pose.mulPose(Axis.YP.rotationDegrees(-camera.getYRot()));
            pose.mulPose(Axis.YP.rotation((float)rotation));
            pose.mulPose(Axis.ZP.rotation((float)(-.06+.11*Math.sin(rotation*2))));
            float s=(float)scale;
            pose.scale(s,s,s);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack,ItemDisplayContext.FIXED,
                    light,overlay,pose,buffers,world,0);
        } finally { pose.popPose(); }
    }
    private static class PortItem implements BlockEntityRenderer<FusionInjector> {
        @Override public void render(FusionInjector be,float pt,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
            if(be.contents().isEmpty() || be.getLevel()==null) return;
            var host=be.owner();
            if (host!=null && host.visualStage()==FusionControl.Stage.CRAFTING) return;
            double t=seconds(be.getLevel(),pt);
            Vec3 c=new Vec3(.5,.5,.5).add(Vec3.atLowerCornerOf(be.front().getNormal()).scale(.46));
            item(be.getLevel(),pose,buffers,be.contents(),c.add(0,.018*Math.sin(t*2),0),
                    .39*Math.sin(t*2.3),.49,light,overlay);
        }
    }
    @Override public AABB getRenderBoundingBox(FusionCore be) {
        return new AABB(be.getBlockPos()).inflate(be.beams().length==0?1:18);
    }
    @Override public void render(FusionCore core,float pt,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        var world=core.getLevel();
        if(world==null) return;
        double t=seconds(world,pt),age=Math.max(0,(world.getGameTime()-core.visualStart()+pt)/20.);
        FusionControl.Stage phase=core.visualStage();
        boolean mix=phase==FusionControl.Stage.CRAFTING;
        boolean charge=phase==FusionControl.Stage.CHARGING;
        double k=mix?sat(age*20/FusionCore.WORK_TICKS):0;
        double fold=smooth(.76,1,k);
        BlockPos[] ports=core.beams();
        pose.pushPose();
        try {
            pose.translate(.5,.5,.5);
            item(world,pose,buffers,core.displayItem(),new Vec3(0,.017*Math.sin(t*2.4),0),
                    .64*Math.sin(t*1.3)+2.6*fold,.54*(1-.64*fold),mix?LightTexture.FULL_BRIGHT:light,overlay);
            if (!mix && !charge || ports.length==0) return;
            // Draw the material pass before asking for the shared glow buffer.
            if(mix) {
                for(int i=0;i<ports.length;i++){
                    if(!world.hasChunkAt(ports[i]) || !(world.getBlockEntity(ports[i]) instanceof FusionInjector injector)) continue;
                    Vec3 start=Vec3.atLowerCornerOf(ports[i].subtract(core.getBlockPos()))
                            .add(Vec3.atLowerCornerOf(injector.front().getNormal()).scale(.46));
                    double flight=smooth(.34+(i%8)*.011,.87+(i%8)*.012,k);
                    double bend=Math.sin(flight*Math.PI);
                    Vec3 cross=UP.cross(start);
                    Vec3 side=cross.lengthSqr()<1e-5?NORTH:cross.normalize();
                    Vec3 here=start.scale(1-flight).add(side.scale(-.55*bend)).add(0,.29*bend,0);
                    if(flight<.997) item(world,pose,buffers,injector.contents(),here,
                            .39*Math.sin(t*2.3)+TAU*flight,.49*(1-flight*.58),LightTexture.FULL_BRIGHT,overlay);
                }
            }
            var brush=new Brush(pose.last(),buffers.getBuffer(Glow.CURTAIN));
            double amount=(.16+.84*core.visualPower()/100.)*Math.min(1,Math.sqrt(5./ports.length));
            int samples=ports.length>32?12:ports.length>12?20:36;
            int count=0;
            long mainSum=0, rimSum=0, accentSum=0, liquids=0;
            for(int i=0;i<ports.length;i++) {
                if(!world.hasChunkAt(ports[i]) || !(world.getBlockEntity(ports[i]) instanceof FusionInjector port)) continue;
                // A compatible substitute still uses the physical lens's own palette.
                var style=FusionTypes.require(port.typeId()).style();
                mainSum+=channels(style.primary());
                rimSum+=channels(style.secondary());
                accentSum+=channels(style.accent());
                count++;
                if(!charge) continue;
                if(style.mode()==FusionStyle.Mode.JUICE) { liquids |= 1L << i; continue; }
                Vec3 axis=Vec3.atLowerCornerOf(port.front().getNormal());
                Vec3 origin=Vec3.atLowerCornerOf(ports[i].subtract(core.getBlockPos())).add(axis.scale(.21));
                Vec3 side=Math.abs(axis.y)>.999?NORTH:UP.cross(axis);
                double head=(.08+.92*core.visualPower()/100.)*smooth(0,.6,age);
                double tail=-.15;
                boolean pearl=style.mode()==FusionStyle.Mode.PEARL;
                brush.ring(origin,side,axis.cross(side),.26,pearl?.025:.020,amount,
                        style.ring(),style.secondary(),t*2+i,pearl?24:22);
                brush.stream(origin,style,i,t,head,tail,amount,samples);
            }
            double pulse=mix?smooth(.40,.9,k):.22*core.visualPower()/100.;
            if(count==0) return;
            int main=mean(mainSum,count), rim=mean(rimSum,count), accent=mean(accentSum,count);
            FusionLightning.draw(brush,phase,age*20,core.getBlockPos().asLong(),main,rim);
            for(int i=0;i<3 && pulse>.003;i++){
                double phi=TAU*i/3+t*1.85;
                Vec3 a=new Vec3(Math.sin(phi),0,Math.cos(phi));
                Vec3 b=UP.scale(.81).add(UP.cross(a).scale(.586));
                brush.ring(Vec3.ZERO,a,b,.43+.19*pulse-.34*fold,.027,pulse,main,i==1?accent:rim,phi,36);
            }
            if(k>.9) brush.ring(Vec3.ZERO,NORTH,UP.cross(NORTH),.17+smooth(.90,1,k)*1.22,.065,
                    Math.sin(Math.PI*(k-.90)/.10),0xffffff,rim,t,40);
            if (liquids != 0) {
                // Max 54 ports. Collect them in one bit set to avoid switching buffers per injector.
                var fluid = new Brush(pose.last(),buffers.getBuffer(Glow.JUICE));
                Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(Vec3.atCenterOf(core.getBlockPos()));
                for (; liquids != 0; liquids &= liquids - 1) {
                    int i = Long.numberOfTrailingZeros(liquids);
                    if (!(world.getBlockEntity(ports[i]) instanceof FusionInjector port)) continue;
                    Vec3 axis = Vec3.atLowerCornerOf(port.front().getNormal());
                    Vec3 inlet = Vec3.atLowerCornerOf(ports[i].subtract(core.getBlockPos())).add(axis.scale(.34));
                    FusionJuice.draw(fluid,inlet,eye,FusionTypes.require(port.typeId()).style(),
                            i,t,age,core.visualPower() / 100.,samples);
                }
            }
        } finally {pose.popPose();}
    }

    private record Brush(PoseStack.Pose pose, VertexConsumer vertices) implements FusionLightning.Vertex {
        @Override public void vertex(Vec3 point,int rgb,double alpha) {
            vertices.addVertex(pose,(float)point.x,(float)point.y,(float)point.z)
                    .setColor(rgb | ((int)(255*sat(alpha))<<24));
        }
        void ring(Vec3 c,Vec3 h,Vec3 v,double radius,double width,double alpha,int a,int b,double phase,int steps) {
            Vec3 l=null,r=null;
            int prevColor=0;
            double prevAlpha=0;
            for(int i=0;i<=steps;i++) {
                double theta=TAU*i/steps;
                Vec3 arm=h.scale(Math.sin(theta)).add(v.scale(Math.cos(theta)));
                double w=width*(.82+.36*Math.sin(theta*3-phase));
                Vec3 inside=c.add(arm.scale(radius-w)),outside=c.add(arm.scale(radius+w));
                int rgb=mix(a,b,.5+.5*Math.sin(phase+theta));
                double power=alpha*(.66+.32*Math.cos(3*theta+phase));
                if(i!=0) {
                    vertex(l,prevColor,prevAlpha);
                    vertex(r,prevColor,prevAlpha*.04);
                    vertex(outside,rgb,power*.04);
                    vertex(inside,rgb,power);
                }
                l=inside; r=outside; prevColor=rgb; prevAlpha=power;
            }
        }
        void stream(Vec3 from,FusionStyle style,int index,double t,double head,double tail,double amount,int steps) {
            Vec3 axis=from.reverse().normalize(),normal=UP.cross(axis);
            Vec3 h=normal.lengthSqr()<1e-5?NORTH:normal.normalize(),v=axis.cross(h);
            FusionSpectrum.draw((u,x,y,rgb,alpha) -> {
                double a=1-u;
                vertices.addVertex(pose,(float)(from.x*a+h.x*x+v.x*y),
                                (float)(from.y*a+h.y*x+v.y*y),(float)(from.z*a+h.z*x+v.z*y))
                        .setColor(rgb | ((int)(255*sat(alpha))<<24));
            },style,index,t,head,tail,amount,steps,from.length());
        }
    }
}

