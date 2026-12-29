package dev.eotp.core.compat.essentiaarray;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.client.fx.EffectSurface;
import dev.eotp.core.compat.essentiaarray.fx.Viewer;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class NexusRenderer implements BlockEntityRenderer<ArrayPort> {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){
        event.registerBlockEntityRenderer(EssentiaArray.PORT.get(),ctx->new NexusRenderer());
    }
    @SubscribeEvent public static void reload(RegisterClientReloadListenersEvent event){
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager->
            Minecraft.getInstance().execute(Pass::reset));
    }

    // A viewer looking through the centre may have the port behind the camera.
    @Override public boolean shouldRenderOffScreen(ArrayPort port){return true;}
    @Override public int getViewDistance(){return 176;}
    @Override public AABB getRenderBoundingBox(ArrayPort port){return new AABB(port.getBlockPos()).inflate(35);}
    @Override public void render(ArrayPort port,float tick,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(port.formation()!=null && port.getLevel()==Minecraft.getInstance().level) Pass.visible.add(port);
    }

    @EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
    public static final class Pass {
        private record Selection(List<ResourceLocation> tokens,int[] ids) {}
        private static final Map<ArrayPort,Selection> cache=new WeakHashMap<>();
        private static final Set<ArrayPort> visible=new LinkedHashSet<>();
        private static boolean failed;
        private static int idle;
        private static void reset(){
            Viewer.release();visible.clear();cache.clear();idle=0;failed=false;
        }
        private static int[] selection(ArrayPort port){
            var keys=port.visibleAspects();
            var prev=cache.get(port);
            if(prev!=null && prev.tokens()==keys)return prev.ids();
            int[] ids=keys.stream().mapToInt(key->Viewer.resource(key.toString())).filter(k->k>=0).toArray();
            cache.put(port,new Selection(keys,ids));return ids;
        }
        @SubscribeEvent public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event){reset();}
        @SubscribeEvent public static void draw(RenderLevelStageEvent event){
            if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL)return;
            if(failed){visible.clear();return;}
            var mc=Minecraft.getInstance();
            var target=mc.getMainRenderTarget();
            if(idle>0 && ++idle>=121) resetIdle();
            try{
                for(var port:visible){
                    var rotation=port.formation();
                    if(rotation==null||port.isRemoved()||port.getLevel()!=mc.level||mc.level==null)continue;
                    var tier=port.tier();
                    float angle=(float)(-rotation.ordinal()*Math.PI/2);
                    var origin=Vec3.atCenterOf(port.getBlockPos()).add(new Vec3(0,-1.5,tier.radius).yRot(angle));
                    var delta=event.getCamera().getPosition().subtract(origin);
                    if(delta.lengthSqr()>160*160)continue;
                    var vp=new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix())
                        .translate((float)-delta.x,(float)-delta.y,(float)-delta.z).rotateY(angle);
                    if(!vp.testSphere(0,tier.height*.5f,0,tier.radius+1f))continue;
                    var eye=delta.yRot(-angle);
                    float partial=event.getPartialTick().getGameTimeDeltaPartialTick(false);
                    float time=(mc.level.getGameTime()%720000+partial)/20f;
                    try(var guard=new EffectSurface.State()){
                        Viewer.render(target.width,target.height,target.getColorTextureId(),target.getDepthTextureId(),
                            target.frameBufferId,tier.ordinal()+1,time,selection(port),vp,
                            new Vector3f((float)eye.x,(float)eye.y,(float)eye.z));
                        idle=1;
                    }
                }
            }catch(java.io.IOException|RuntimeException|ExceptionInInitializerError ex){
                reset();failed=true;
                com.mojang.logging.LogUtils.getLogger().error("Arcane nexus renderer disabled until resources reload",ex);
            }finally{visible.clear();}
        }
        private static void resetIdle(){Viewer.release();idle=0;}
    }

    // LDLib renders the JEI scene in its own target, without a world depth texture.
    public static void drawPreview(EssentiaArray.Tier tier,PoseStack pose,MultiBufferSource source,double time){
        var out=source.getBuffer(RenderType.debugQuads());
        var m=pose.last().pose();
        boolean hole=tier==EssentiaArray.Tier.II;
        float r=hole?11.77f:7.28f;
        int color=hole?0xffb78bff:0xff67efff;
        for(int i=0;i<96;i++){
            double a=i*Math.PI/48,b=(i+1)*Math.PI/48;
            band(out,m,r-.09f,r,a,b,color,false);
            if(i%3!=0)band(out,m,r-.43f,r-.24f,a+time*.15,b+time*.15,color,false);
            if(hole) {
                band(out,m,0,4.3f,a,b,0xff090419,false);
                band(out,m,4.3f,4.62f,a,b,0xfff5dfff,false);
                for(int k=0;k<4;k++)band(out,m,4.6f+k*1.7f,6.45f+k*1.7f,a,b,
                        ((int)(176-32*k+25*Math.sin(7*a+time*3+k))<<24)|0xc078ff,true);
            }else{
                float lo=(i-48)/8f,hi=lo+.125f;
                for(int n=0;n<3;n++){
                    float w=1.6f-.43f*n;
                    edge(out,m,lo,-w,time,n);edge(out,m,lo,w,time,n);
                    edge(out,m,hi,w,time,n);edge(out,m,hi,-w,time,n);
                }
            }
        }
    }
    private static void edge(VertexConsumer out,Matrix4f m,float y,float w,double t,int n){
        float x=(float)(w*(1-y*y/36)+y*.19+.24*Math.sin(y*2+t));
        out.addVertex(m,x,y,n*.05f).setColor(n==0?0xff258cca:n==1?0xff9dfcff:0xff141032);
    }
    private static void band(VertexConsumer out,Matrix4f m,float r,float s,double a,double b,int tint,boolean disc){
        point(out,m,r,a,tint,disc);point(out,m,s,a,tint,disc);
        point(out,m,s,b,tint,disc);point(out,m,r,b,tint,disc);
    }
    private static void point(VertexConsumer out,Matrix4f m,float r,double a,int tint,boolean disc){
        float x=(float)(r*Math.cos(a)),y=(float)(r*Math.sin(a));
        out.addVertex(m,x,disc?-.108f*x-.226f*y:y,disc?y:0).setColor(tint);
    }
}
