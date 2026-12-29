package dev.eotp.core.compat.aurora.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.aurora.*;
import dev.eotp.core.compat.aurora.SourceEnchantingRecipe.Dose;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
public final class EnchantingVisuals implements BlockEntityRenderer<SourceEnchanting.Tile> {
    private static ModelResourceLocation part(String name) { return ModelResourceLocation.standalone(EOTPCore.id("block/"+name)); }
    private static final ModelResourceLocation SLEEVE=part(SourceEnchanting.APPARATUS+"_sleeve");
    private static final ModelResourceLocation STAND_GLASS=part(SourceEnchanting.PEDESTAL+"_glass");
    private static final ModelResourceLocation GLASS=part(SourceEnchanting.APPARATUS+"_glass");
    private static final ModelResourceLocation EMPTY=part("enchanting/empty");
    private static final Map<ResourceLocation, ModelResourceLocation> LIQUIDS = new HashMap<>();
    static {
        LIQUIDS.put(SourceEnchantingRecipe.ORDINARY,part("enchanting/normal"));
        for (var k:SpecialSource.all()) LIQUIDS.put(k.id,part("enchanting/"+(k.custom()?k.assetPath():k.id.getPath())));
    }
    @SubscribeEvent public static void models(ModelEvent.RegisterAdditional e) {
        e.register(SLEEVE); e.register(GLASS); e.register(STAND_GLASS); e.register(EMPTY);
        LIQUIDS.values().forEach(e::register);
    }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(SourceEnchanting.TYPE.get(),ctx->new EnchantingVisuals());
    }
    @Override public AABB getRenderBoundingBox(SourceEnchanting.Tile tile) {
        var box = new AABB(tile.getBlockPos());
        return tile.center() ? box.expandTowards(0,-1,0) : box;
    }
    private static void draw(ModelResourceLocation key, PoseStack pose, MultiBufferSource buf,int light,int overlay,boolean glass) {
        var mc=Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buf.getBuffer(glass ? Sheets.translucentCullBlockSheet() : Sheets.cutoutBlockSheet()),
                null,mc.getModelManager().getModel(key),1,1,1,light,overlay);
    }
    private static ModelResourceLocation sprite(Dose v) {
        return v==null ? EMPTY : LIQUIDS.getOrDefault(v.id(),EMPTY);
    }
    private static void fill(Dose d,boolean center,PoseStack p,MultiBufferSource b,int light,int overlay) {
        if (d==null) return;
        float r=center?4.89F:3.92F;
        float low=center?4.98F:2.85F;
        float height=Math.max(.14F,(center?6.04F:5.86F)*d.amount()/SourceEnchantingRecipe.CAPACITY);
        p.pushPose();
        p.translate((8-r)/16,low/16,(8-r)/16);
        p.scale(r/8,height/16,r/8);
        draw(sprite(d),p,b,light,overlay,false);
        p.popPose();
    }
    @Override public void render(SourceEnchanting.Tile tile,float partial,PoseStack p,MultiBufferSource b,int light,int overlay) {
        if (tile.getLevel()==null) return;
        boolean center=tile.center();
        Dose input=tile.input(), output=tile.output(), pending=tile.pending();
        float progress=tile.progress(partial);
        int luminous=LightTexture.pack(Math.max(11,LightTexture.block(light)),LightTexture.sky(light));
        if (!center || tile.hasBase()) {
            p.pushPose();
            if (center) {
                p.translate(0,-1,0);
                draw(SLEEVE,p,b,light,overlay,false);
            }
            fill(input,center,p,b,luminous,overlay);
            draw(center ? GLASS : STAND_GLASS,p,b,light,overlay,true);
            p.popPose();
        }
        // The lower reservoir shows the central offering. The suspended crystal indicates the pending/output source.
        p.pushPose();
        if (center) {
            p.translate(.5,.5,.5);
            p.mulPose(Axis.YP.rotationDegrees(31+progress*360));
            p.mulPose(Axis.XP.rotationDegrees(18));
            p.scale(.1975F,.1975F,.1975F);
            p.translate(-.5,-.5,-.5);
        } else {
            p.translate(5.8/16,13.01/16,5.8/16);
            p.scale(4.4F/16,.51F/16,4.4F/16);
        }
        draw(sprite(center ? (pending!=null ? pending : output) : input),p,b,luminous,overlay,false);
        p.popPose();
    }
}
