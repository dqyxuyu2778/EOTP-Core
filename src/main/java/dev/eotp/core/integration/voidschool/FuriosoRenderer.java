package dev.eotp.core.integration.voidschool;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Renders the actual posed skin, weapon UVs and three-dimensional ink using the same stage transform. */
public final class FuriosoRenderer extends EntityRenderer<FuriosoSequence> {
    public FuriosoRenderer(EntityRendererProvider.Context context){super(context);}
    @Override public ResourceLocation getTextureLocation(FuriosoSequence sequence){return FuriosoVisuals.INK;}

    @Override public void render(FuriosoSequence sequence,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        var film=FuriosoClient.visuals;
        if(film==null || !(sequence.caster() instanceof AbstractClientPlayer player))return;
        float frame=sequence.effectFrame(partial);
        var client=Minecraft.getInstance();
        boolean firstPerson=client.getCameraEntity()==player && client.options.getCameraType().isFirstPerson();
        float stageAngle=-90f-sequence.facingYaw();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(stageAngle));
        film.strokes().draw(frame, sequence, pose, buffers, false);
        film.models().draw(frame, (material, xyz, uv, color, affine) -> {
            var texture = film.modelTextures()[material];
            boolean skin = texture.equals(FuriosoVisuals.SKIN);
            if (skin && firstPerson) return;
            quads(xyz, uv, null, color, skin, false, skin ? player.getSkin().texture() : texture,
                    pose, buffers, light, affine);
        });
        film.strokes().draw(frame, sequence, pose, buffers, true);
        pose.popPose();
    }
    static void quads(FuriosoVisuals.Batch b,ResourceLocation texture,PoseStack pose,MultiBufferSource buffers,
                              int worldLight,float[] affine){
        quads(b.coordinates(), b.uv(), b.colors(), 0, b.texture().equals(FuriosoVisuals.SKIN),
                b.texture().equals(FuriosoVisuals.INK), texture, pose, buffers, worldLight, affine);
    }

    private static void quads(short[] xyz, short[] uv, int[] colors, int uniformColor, boolean skin,
                              boolean ink, ResourceLocation texture, PoseStack pose, MultiBufferSource buffers,
                              int worldLight, float[] affine) {
        String path=texture.getPath();
        boolean heldMesh=path.startsWith("textures/item/") || (path.startsWith("textures/furioso/") && !path.startsWith("textures/furioso/nine/"))
                || path.startsWith("textures/entity/posessed_paladin/layer/");
        // The steel and hands own depth before ink and particles are composited.
        // This preserves the gap between the guard and its broadside emission.
        var type=skin||heldMesh ? RenderType.entityCutoutNoCull(texture) : RenderType.entityTranslucentEmissive(texture);
        var out=buffers.getBuffer(type);
        float ax=0,ay=0,az=0,bx=0,by=0,bz=0,cx=0,cy=0,cz=0;
        if(affine!=null){
            ax=affine[3]-affine[0];ay=affine[4]-affine[1];az=affine[5]-affine[2];
            bx=affine[6]-affine[0];by=affine[7]-affine[1];bz=affine[8]-affine[2];
            cx=affine[9]-affine[0];cy=affine[10]-affine[1];cz=affine[11]-affine[2];
        }
        var top=pose.last();
        for(int face=0;face<xyz.length/12;face++){
            int i=face*12;
            float nx=0,ny=1,nz=0;
            if(skin||heldMesh){
                float dx=xyz[i+3]-xyz[i],dy=xyz[i+4]-xyz[i+1],dz=xyz[i+5]-xyz[i+2];
                float ex=xyz[i+9]-xyz[i],ey=xyz[i+10]-xyz[i+1],ez=xyz[i+11]-xyz[i+2];
                nx=dy*ez-dz*ey;ny=dz*ex-dx*ez;nz=dx*ey-dy*ex;
                float inv=1f/(float)Math.sqrt(Math.max(1,nx*nx+ny*ny+nz*nz));nx*=inv;ny*=inv;nz*=inv;
            }
            if(affine!=null){
                float xx=ax*nx+bx*ny+cx*nz, yy=ay*nx+by*ny+cy*nz;
                nz=az*nx+bz*ny+cz*nz;nx=xx;ny=yy;
            }
            for(int k=0;k<4;k++,i+=3){
                float x=xyz[i]/512f,y=xyz[i+1]/512f,z=xyz[i+2]/512f;
                if(affine!=null){
                    float xx=affine[0]/16f+ax*x+bx*y+cx*z;
                    float yy=affine[1]/16f+ay*x+by*y+cy*z;
                    z=affine[2]/16f+az*x+bz*y+cz*z;x=xx;y=yy;
                }
                int ti=face*8+2*k;
                float u=ink?.5f:(uv[ti]&65535)/65535f;
                float v=ink?.5f:(uv[ti+1]&65535)/65535f;
                out.addVertex(top,x,y,z).setColor(colors == null ? uniformColor : colors[face]).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(skin?worldLight:LightTexture.FULL_BRIGHT).setNormal(top,nx,ny,nz);
            }
        }
    }
}
