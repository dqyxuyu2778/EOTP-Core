package dev.eotp.core.machine.laser;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.eotp.core.EOTPCore;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class DrillOptics implements BlockEntityRenderer<DrillEntity> {
    private final net.createmod.catnip.render.FluidRenderHelper<net.neoforged.neoforge.fluids.FluidStack> fluids = new net.createmod.catnip.render.FluidRenderHelper<>();
    private record Profile(int rgb,int sides,int rings){}
    private static final Profile CLEAR=new Profile(0x38e4ea,32,1);
    private record TintKey(BlockState state,int tint){}
    private static final Map<TintKey,Profile> PROFILES=new HashMap<>();
    private static final RenderType LIGHT=RenderType.entityTranslucentEmissive(EOTPCore.id("textures/block/drill_light.png"));
    private static final double TAU=2*Math.PI;
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerBlockEntityRenderer(FluidLaserDrill.ENTITY.get(),ctx->new DrillOptics());
    }
    @SubscribeEvent public static void reload(ModelEvent.BakingCompleted event){PROFILES.clear();}

    private static Profile profile(TintKey key){
        var state=key.state();
        if(state.isAir() || state.is(Blocks.GLASS))return CLEAR;
        int rgb;
        if(state.getBlock() instanceof StainedGlassBlock stained)rgb=stained.getColor().getTextureDiffuseColor()&0xffffff;
        else {
            var mc=Minecraft.getInstance();
            var sprite=mc.getBlockRenderer().getBlockModelShaper().getParticleIcon(state);
            var img=sprite.contents().getOriginalImage();
            long r=0,g=0,b=0,weight=0;
            int tint=key.tint();
            for(int y=0;y<sprite.contents().height();y++)for(int x=0;x<sprite.contents().width();x++){
                int abgr=img.getPixelRGBA(x,y),alpha=abgr>>>24;
                if(alpha==0)continue;
                int red=(abgr&255)*(tint>>16&255)/255,green=(abgr>>8&255)*(tint>>8&255)/255,blue=(abgr>>16&255)*(tint&255)/255;
                int chroma=Math.max(red,Math.max(green,blue))-Math.min(red,Math.min(green,blue));
                long w=(long)alpha*(16+chroma);
                r+=red*w;g+=green*w;b+=blue*w;weight+=w;
            }
            rgb=weight==0?CLEAR.rgb:(int)(r/weight)<<16|(int)(g/weight)<<8|(int)(b/weight);
        }
        float[] hsv=java.awt.Color.RGBtoHSB(rgb>>16&255,rgb>>8&255,rgb&255,null);
        int sides=hsv[1]<.14f?8:hsv[0]<.17f||hsv[0]>.92f?6:hsv[0]<.52f?4:3;
        int rings=hsv[1]<.14f?1:2;
        // Keep dark dyes recognizable against both the white beam core and a bright sky.
        rgb=java.awt.Color.HSBtoRGB(hsv[0],hsv[1],Math.max(.37f,hsv[2]))&0xffffff;
        return new Profile(rgb,sides,rings);
    }
    @Override public AABB getRenderBoundingBox(DrillEntity e){return new AABB(e.getBlockPos()).inflate(6);}
    @Override public void render(DrillEntity e,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var level=e.getLevel();
        if(!e.opticsFormed||level==null)return;
        pose.pushPose();
        pose.translate(0,-1,0);
        pose.translate(2.5,0,2.5);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-90*e.turn));
        pose.translate(-2.5,0,-2.5);
        var tankPos=LaserDrillStructure.tankPos(e.getBlockPos(),e.turn);
        if(level.getBlockEntity(tankPos) instanceof DrillPart.Member tank && tank.reservoir!=null && !tank.reservoir.isEmpty()){
            var fluid=tank.reservoir.getFluid();
            float height=(5+5.8f*fluid.getAmount()/tank.reservoir.getCapacity())/16f;
            fluids.renderFluidBox(fluid,76/16f,5/16f,33/16f,78.6f/16f,height,47/16f,buffers,pose,light,true,false);
        }
        pose.scale(8,8,8);
        DrillFormModel.drawFrame(pose,buffers,light);
        pose.popPose();
        BlockPos lens=LaserDrillStructure.lensPos(e.getBlockPos());
        var state=LaserDrillStructure.lensState(level,e.getBlockPos());
        if(!state.is(LaserDrillStructure.GLASS))return;
        var profile=PROFILES.computeIfAbsent(new TintKey(state,Minecraft.getInstance().getBlockColors().getColor(state,level,lens,0)),DrillOptics::profile);
        pose.pushPose();
        pose.translate(2.0625,4,2.0625);
        pose.scale(.875f,.3125f,.875f);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state,pose,buffers,light,OverlayTexture.NO_OVERLAY);
        pose.popPose();
        double t=(level.getGameTime()%72000)+partial;
        Vec3 origin=Vec3.atBottomCenterOf(lens).subtract(Vec3.atLowerCornerOf(e.getBlockPos())).add(0,-.021,0);
        var out=buffers.getBuffer(LIGHT);
        ring(pose,out,origin,profile.sides,.41,.021,t*.006,profile.rgb,190);
        if(profile.rings==2)ring(pose,out,origin.add(0,-.032,0),profile.sides,.30,.014,-t*.009,profile.rgb,140);
        Vec3 hit;
        if(e.opticsJar)hit=Vec3.atCenterOf(LaserDrillStructure.target(e.getBlockPos()));
        else{
            var target=level.getEntity(e.opticsTarget);
            if(target==null||!target.isAlive())return;
            hit=target.getPosition(partial).add(0,target.getBbHeight()*.82,0);
        }
        Vec3 end=hit.subtract(Vec3.atLowerCornerOf(e.getBlockPos()));
        tube(pose,out,origin,end,.091,profile.rgb,46);
        tube(pose,out,origin,end,.053,profile.rgb,186);
        tube(pose,out,origin,end,.018,0xf4ffff,245);
        double f=t%14/14;
        tube(pose,out,origin.lerp(end,f),origin.lerp(end,Math.min(1,f+.10)),.067,profile.rgb,138);
        ring(pose,out,end,16,.048+.14*f,.014,0,profile.rgb,(int)(155*(1-f)));
    }
    private static void ring(PoseStack pose,VertexConsumer out,Vec3 center,int sides,double radius,double width,double angle,int rgb,int alpha){
        for(int i=0;i<sides;i++){
            double a=angle+TAU*i/sides,b=angle+TAU*(i+1)/sides;
            Vec3 u=new Vec3(Math.cos(a),0,Math.sin(a)),v=new Vec3(Math.cos(b),0,Math.sin(b));
            quad(pose,out,center.add(u.scale(radius)),center.add(v.scale(radius)),center.add(v.scale(radius-width)),center.add(u.scale(radius-width)),rgb,alpha);
        }
    }
    private static void tube(PoseStack pose,VertexConsumer out,Vec3 a,Vec3 b,double radius,int rgb,int alpha){
        Vec3 axis=b.subtract(a).normalize();
        if(axis.lengthSqr()<.5)return;
        Vec3 x=axis.cross(Math.abs(axis.x)<.85?new Vec3(1,0,0):new Vec3(0,1,0)).normalize().scale(radius),z=axis.cross(x);
        for(int i=0;i<10;i++){
            Vec3 p=x.scale(Math.cos(TAU*i/10)).add(z.scale(Math.sin(TAU*i/10)));
            Vec3 q=x.scale(Math.cos(TAU*(i+1)/10)).add(z.scale(Math.sin(TAU*(i+1)/10)));
            quad(pose,out,a.add(p),b.add(p),b.add(q),a.add(q),rgb,alpha);
        }
    }
    private static void quad(PoseStack pose,VertexConsumer out,Vec3 a,Vec3 b,Vec3 c,Vec3 d,int rgb,int alpha){
        vertex(pose,out,a,rgb,alpha);vertex(pose,out,b,rgb,alpha);vertex(pose,out,c,rgb,alpha);vertex(pose,out,d,rgb,alpha);
    }
    private static void vertex(PoseStack pose,VertexConsumer out,Vec3 p,int color,int alpha){
        out.addVertex(pose.last(),(float)p.x,(float)p.y,(float)p.z).setColor(color>>16&255,color>>8&255,color&255,alpha)
                .setUv(.5f,.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(),0,1,0);
    }
}
