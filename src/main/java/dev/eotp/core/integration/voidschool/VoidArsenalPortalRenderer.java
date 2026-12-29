package dev.eotp.core.integration.voidschool;

import com.google.gson.Gson;
import dev.eotp.core.client.fx.*;
import com.mojang.blaze3d.vertex.*;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Original AoA rectangles, synchronized diagonal opening and a transient native additive flash. */
public final class VoidArsenalPortalRenderer extends EntityRenderer<VoidArsenalPortal> {
    private record Portal(String texture,int[] frames,int frameCount){}
    private record ArrayData(Portal[] portals){}
    private final Portal[] portals;
    private final ItemRenderer items;
    public VoidArsenalPortalRenderer(EntityRendererProvider.Context context){
        super(context);items=context.getItemRenderer();
        try(var reader=new InputStreamReader(Minecraft.getInstance().getResourceManager().getResourceOrThrow(EOTPCore.id("void_array.json")).open(),StandardCharsets.UTF_8)){
            portals=new Gson().fromJson(reader,ArrayData.class).portals();
        }catch(java.io.IOException e){throw new IllegalStateException("Cannot read approved AoA portal artwork",e);}
    }
    @Override public ResourceLocation getTextureLocation(VoidArsenalPortal entity){return ResourceLocation.parse(portals[Math.floorMod(entity.theme(),portals.length)].texture());}
    @Override public void render(VoidArsenalPortal entity,float yaw,float partial,PoseStack pose,MultiBufferSource source,int light){
        var portal=portals[Math.floorMod(entity.theme(),portals.length)];float age=entity.tickCount+partial;
        float opening=(float)entity.openingAge(partial);if(opening<0)return;
        float progress=Math.min(1,opening/VoidArsenalGeometry.OPEN_TICKS);
        float scale=1-(1-progress)*(1-progress)*(1-progress);if(entity.closingAge()>0)scale*=Math.max(0,1-(age-entity.closingAge())/6);if(scale<=0&&opening>0)return;
        int frame=portal.frames()[Math.floorMod((int)(entity.level().getGameTime()+partial),portal.frames().length)];
        float v0=(float)frame/portal.frameCount(),v1=(float)(frame+1)/portal.frameCount();
        pose.pushPose();VoidArsenalWeaponRender.orient(pose,entity.direction());
        pose.pushPose();
        pose.scale(scale,scale,scale);
        var out=source.getBuffer(VoidRingRenderTypes.fullbright(getTextureLocation(entity)));
        // Preserve the original AoA portal animation as a full rectangular surface.
        vertex(out,pose,-.50f,-.72f,0,0,v1,0xffffffff);
        vertex(out,pose,.50f,-.72f,0,1,v1,0xffffffff);
        vertex(out,pose,.50f,.72f,0,1,v0,0xffffffff);
        vertex(out,pose,-.50f,.72f,0,0,v0,0xffffffff);
        if(!entity.fired()&&!entity.weapon().isEmpty()){
            double until=entity.shotAt()<0?20:entity.shotAt()-(entity.level().getGameTime()+partial);float reveal=(float)Math.max(0,Math.min(1,1-until/14));
            pose.pushPose();pose.translate(0,0,.06+reveal*reveal*.72);VoidArsenalWeaponRender.item(items,entity.weapon(),entity.level(),entity.getId(),pose,source,.65f+reveal*.95f);pose.popPose();
        }
        pose.popPose();
        if(entity.closingAge()==0){
            float fired=entity.firingAge(partial);
            if(opening<VoidArsenalGeometry.FLASH_TICKS || fired<VoidArsenalGeometry.MUZZLE_TICKS)
                VoidWheel.bloom(new InkPass(pose,source,LiveInk.Family.GATE,false),opening,
                    VoidArsenalContent.color(entity.openingColor()),fired,entity.firingColor());
        }
        pose.popPose();super.render(entity,yaw,partial,pose,source,light);
    }
    private static void vertex(VertexConsumer out,PoseStack pose,float x,float y,float z,float u,float v,int color){out.addVertex(pose.last(),x,y,z).setColor(color).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xf000f0).setNormal(pose.last(),0,0,1);}
}
