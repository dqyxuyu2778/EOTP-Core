package dev.eotp.core.integration.revelation;

import com.mojang.blaze3d.vertex.*;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.Camera;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.minecraft.world.phys.Vec3;

/** A camera-facing light volume and a world-anchored beam, evaluated at the current ritual time. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class PillarLightRenderer extends RenderType {
    private PillarLightRenderer(String n, VertexFormat f, VertexFormat.Mode m, int size, boolean a, boolean b, Runnable start, Runnable end) {
        super(n,f,m,size,a,b,start,end);
    }

    private static ShaderInstance shader, coverShader;
    private static final dev.eotp.core.client.fx.LiveInk.Family ORBIT=dev.eotp.core.client.fx.LiveInk.Family.ORBIT;
    @SubscribeEvent public static void registerShader(RegisterShadersEvent event) throws java.io.IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),EOTPCore.id("arsenal_slash"),DefaultVertexFormat.POSITION_TEX_COLOR),s->slashShader=s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),EOTPCore.id("altar_cover"),DefaultVertexFormat.POSITION_TEX_COLOR),s->coverShader=s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),EOTPCore.id("revelation_light"),DefaultVertexFormat.POSITION_TEX_COLOR),s->shader=s);
    }
    private static final java.util.Map<ResourceLocation,RenderType> covers=new java.util.HashMap<>(), surfaces=new java.util.HashMap<>();
    public static RenderType altarSurface(ResourceLocation texture,boolean cover){
        return (cover?covers:surfaces).computeIfAbsent(texture,id->create("altar_"+(cover?"depth":"color"),
            DefaultVertexFormat.POSITION_TEX_COLOR,VertexFormat.Mode.QUADS,256,false,false,
            CompositeState.builder().setShaderState(new ShaderStateShard(()->cover?coverShader:shader))
            .setTextureState(new TextureStateShard(id,true,false)).setCullState(NO_CULL)
            .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(cover?DEPTH_WRITE:COLOR_WRITE)
            .setTransparencyState(cover?NO_TRANSPARENCY:TRANSLUCENT_TRANSPARENCY).createCompositeState(false)));
    }

    private static ShaderInstance slashShader;
    private static final java.util.Map<ResourceLocation,RenderType> slashMaterials=new java.util.HashMap<>();
    private static final TransparencyStateShard SLASH_BLEND=new TransparencyStateShard("arsenal_pigment_and_light",()->{
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.blendFunc(org.lwjgl.opengl.GL11.GL_ONE,org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA);
    },()->{com.mojang.blaze3d.systems.RenderSystem.disableBlend();com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();});

    public static RenderType arsenalSlash(ResourceLocation texture){
        return slashMaterials.computeIfAbsent(texture,id->create("eotp_arsenal_slash",
            DefaultVertexFormat.POSITION_TEX_COLOR,VertexFormat.Mode.QUADS,4096,false,false,
            CompositeState.builder().setShaderState(new ShaderStateShard(()->slashShader))
            .setTextureState(new TextureStateShard(id,true,false)).setCullState(NO_CULL)
            .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE)
            .setTransparencyState(SLASH_BLEND).createCompositeState(false)));
    }

    static Vec3 center(RevelationStructure.Part part,double seconds) {
        double t=seconds+part.tier()*1.37;
        return Vec3.atLowerCornerOf(part.offset()).add(.032*Math.sin(2*t),
                1.33+.075*Math.sin(2.2*t)+.023*Math.sin(3.8*t),.031*Math.cos(t*1.56));
    }
    static void orb(PoseStack pose, MultiBufferSource.BufferSource buffers, Camera camera, Vec3 center, int tier, double seconds, boolean corePass) {
        orbSprite(pose, buffers, new Vec3(camera.getLeftVector()).scale(-1), new Vec3(camera.getUpVector()), center, tier, seconds, corePass);
    }
    static void orbSprite(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 right, Vec3 up, Vec3 center, int tier, double seconds, boolean corePass) {
        if(tier<1||tier>4)return;
        double half=.66*72/23;
        right=right.scale(half); up=up.scale(half);
        var layer=corePass?ORBIT.solidType():ORBIT.type(false);
        var v=dev.eotp.core.client.fx.LiveInk.brush(buffers.getBuffer(layer),corePass?10:11,tier-1,seconds,false);
        emit(pose,v,center.subtract(right).add(up),0,0,1);
        emit(pose,v,center.add(right).add(up),1,0,1);
        emit(pose,v,center.add(right).subtract(up),1,1,1);
        emit(pose,v,center.subtract(right).subtract(up),0,1,1);
        buffers.endBatch(layer);
    }
    static void ray(PoseStack pose,MultiBufferSource.BufferSource buffers,Camera camera,Vec3 start,Vec3 end,
                    Vec3 cameraLocal,int tier,float ticks,float alpha) {
        Vec3 axis=end.subtract(start);
        Vec3 side=axis.cross(cameraLocal.subtract(start));
        if(side.lengthSqr()<1e-7)side=axis.cross(new Vec3(camera.getUpVector()));
        side=side.normalize().scale(32.0/35);
        if(tier<1 || tier>4 || ticks<0 || ticks>=RevelationStructure.RAY_TICKS)return;
        var out=ORBIT.draw(buffers,12,tier-1,ticks/20.);
        emit(pose,out,start.add(side),0,0,alpha);emit(pose,out,end.add(side),1,0,alpha);
        emit(pose,out,end.subtract(side),1,1,alpha);emit(pose,out,start.subtract(side),0,1,alpha);
        ORBIT.end(buffers,false);
    }
    private static void emit(PoseStack pose,VertexConsumer v,Vec3 pos,float u,float t,float alpha) {
        v.addVertex(pose.last(),(float)pos.x,(float)pos.y,(float)pos.z).setUv(u,t).setColor(1f,1f,1f,alpha);
    }
}
