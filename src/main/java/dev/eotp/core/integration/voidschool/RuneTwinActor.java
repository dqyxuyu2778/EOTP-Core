package dev.eotp.core.integration.voidschool;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static dev.eotp.core.integration.voidschool.RuneTwinPerformance.*;

/** Split the live player's skin at the animated elbows and knees; use the engine's own equipment layers. */
final class RuneTwinActor implements RenderLayerParent<AbstractClientPlayer,HumanoidModel<AbstractClientPlayer>> {
    private final HumanoidModel<AbstractClientPlayer> armorPose;
    private final HumanoidArmorLayer<AbstractClientPlayer,HumanoidModel<AbstractClientPlayer>,
            HumanoidModel<AbstractClientPlayer>> armor;
    private static final PlayerModelPart[] OVERLAYS={PlayerModelPart.JACKET,PlayerModelPart.HAT,
            PlayerModelPart.RIGHT_SLEEVE,PlayerModelPart.RIGHT_SLEEVE,PlayerModelPart.RIGHT_PANTS_LEG,PlayerModelPart.RIGHT_PANTS_LEG,
            PlayerModelPart.LEFT_SLEEVE,PlayerModelPart.LEFT_SLEEVE,PlayerModelPart.LEFT_PANTS_LEG,PlayerModelPart.LEFT_PANTS_LEG};
    RuneTwinActor(EntityRendererProvider.Context ctx){
        armorPose=new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER));
        armor=new HumanoidArmorLayer<>(this,new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),ctx.getModelManager());
    }
    @Override public HumanoidModel<AbstractClientPlayer> getModel(){return armorPose;}
    @Override public ResourceLocation getTextureLocation(AbstractClientPlayer player){return player.getSkin().texture();}
    void draw(AbstractClientPlayer player,Joint[] bones,float partial,PoseStack pose,MultiBufferSource buffers,int light,boolean firstPerson){
        if (!player.isInvisible()) {
            drawSkin(player, bones, pose, buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(player))),
                    light, firstPerson, -1);
        }
        if(player.isSpectator()||firstPerson)return;
        bind(armorPose.head,bones[HEAD],0,0);armorPose.hat.copyFrom(armorPose.head);
        bind(armorPose.body,bones[TORSO],0,12);
        bind(armorPose.rightArm,bones[RIGHT_UPPER],1,-2);
        bind(armorPose.leftArm,bones[LEFT_UPPER],-1,-2);
        bind(armorPose.rightLeg,bones[RIGHT_THIGH],0,0);
        bind(armorPose.leftLeg,bones[LEFT_THIGH],0,0);
        armor.render(pose,buffers,light,player,0,0,partial,player.tickCount+partial,0,0);
    }
    void afterimage(AbstractClientPlayer player, Joint[] bones, PoseStack pose, MultiBufferSource buffers, int light, int color) {
        if (player.isInvisible()) return;
        // This translucent pass tests terrain depth without hiding the live actor behind the silhouette.
        drawSkin(player, bones, pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(getTextureLocation(player), false)),
                light, false, color);
    }

    private static void drawSkin(AbstractClientPlayer player, Joint[] bones, PoseStack pose, VertexConsumer out,
                                 int light, boolean firstPerson, int color) {
        boolean thin = player.getSkin().model() == PlayerSkin.Model.SLIM;
        for (int i = 0; i < 10; i++) {
            if (firstPerson && i != RIGHT_UPPER && i != RIGHT_FOREARM && i != LEFT_UPPER && i != LEFT_FOREARM) continue;
            pose.pushPose();
            bones[i].apply(pose);
            cube(out, pose, light, i, thin, false, color);
            if (player.isModelPartShown(OVERLAYS[i])) cube(out, pose, light, i, thin, true, color);
            pose.popPose();
        }
    }

    private static void bind(ModelPart part,Joint joint,float dx,float dy){
        Vector3f shift=joint.rotation().transform(new Vector3f(dx,dy,0));
        part.setPos(joint.x()+shift.x,joint.y()+shift.y,joint.z()+shift.z);
        Vector3f angles=new Quaternionf(joint.rotation()).rotateX((float)Math.PI).getEulerAnglesZYX(new Vector3f());
        part.setRotation(angles.x,angles.y,angles.z);
    }
    private static void cube(VertexConsumer out,PoseStack p,int light,int i,boolean thin,boolean outer,int color){
        boolean arm=i==RIGHT_UPPER||i==RIGHT_FOREARM||i==LEFT_UPPER||i==LEFT_FOREARM;
        boolean lower=i==RIGHT_FOREARM||i==LEFT_FOREARM||i==RIGHT_SHIN||i==LEFT_SHIN;
        int w=i<2?8:arm&&thin?3:4, h=i==HEAD?8:i==TORSO?12:6, d=i==HEAD?8:4;
        int u,v;
        if(i==HEAD){u=outer?32:0;v=0;}
        else if(i==TORSO){u=16;v=outer?32:16;}
        else if(i<=RIGHT_FOREARM){u=40;v=outer?32:16;}
        else if(i<=RIGHT_SHIN){u=0;v=outer?32:16;}
        else if(i<=LEFT_FOREARM){u=outer?48:32;v=48;}
        else{u=outer?0:16;v=48;}
        float extra=outer?(i==HEAD?.5f:.25f):0f;
        float x0=-w*.5f-extra,x1=w*.5f+extra,z0=-d*.5f-extra,z1=d*.5f+extra;
        float y0=(i<2?0:-h)-extra,y1=(i<2?h:0)+extra;
        int top=v+d+(lower?6:0);
        quad(out,p,light,color,u+d,top,w,h,0,0,1,x0,y1,z1,x1,y1,z1,x1,y0,z1,x0,y0,z1);
        quad(out,p,light,color,u+2*d+w,top,w,h,0,0,-1,x1,y1,z0,x0,y1,z0,x0,y0,z0,x1,y0,z0);
        quad(out,p,light,color,u,top,d,h,-1,0,0,x0,y1,z0,x0,y1,z1,x0,y0,z1,x0,y0,z0);
        quad(out,p,light,color,u+d+w,top,d,h,1,0,0,x1,y1,z1,x1,y1,z0,x1,y0,z0,x1,y0,z1);
        quad(out,p,light,color,u+d,v,w,d,0,1,0,x0,y1,z0,x1,y1,z0,x1,y1,z1,x0,y1,z1);
        quad(out,p,light,color,u+d+w,v,w,d,0,-1,0,x0,y0,z1,x1,y0,z1,x1,y0,z0,x0,y0,z0);
    }
    private static void quad(VertexConsumer out,PoseStack p,int light,int color,int u,int v,int w,int h,int nx,int ny,int nz,float... xyz){
        for(int i=3;i>=0;i--){
            float s=(u+(i==1||i==2?w:0))/64f,t=(v+(i>=2?h:0))/64f;
            out.addVertex(p.last(),xyz[3*i]/16,xyz[3*i+1]/16,xyz[3*i+2]/16).setColor(color).setUv(s,t)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p.last(),nx,ny,nz);
        }
    }
}
