package dev.eotp.moreplanets;
import net.neoforged.api.distmarker.Dist;import net.neoforged.fml.common.EventBusSubscriber;import net.neoforged.bus.api.SubscribeEvent;import net.neoforged.neoforge.client.event.EntityRenderersEvent;import net.minecraft.client.model.VillagerModel;import net.minecraft.client.model.geom.ModelLayers;import net.minecraft.client.renderer.entity.*;import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;import net.minecraft.resources.ResourceLocation;import com.mojang.blaze3d.vertex.PoseStack;
@EventBusSubscriber(modid="moreplanets",value=Dist.CLIENT)
public final class NibiruVillagerClient {
 @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){event.registerEntityRenderer(NibiruVillager.TYPE.get(),Renderer::new);}
 private static final class Renderer extends MobRenderer<NibiruVillager,VillagerModel<NibiruVillager>> {
  Renderer(EntityRendererProvider.Context context){super(context,new VillagerModel<>(context.bakeLayer(ModelLayers.VILLAGER)),.5F);addLayer(new CustomHeadLayer<>(this,context.getModelSet(),context.getItemInHandRenderer()));}
  @Override public ResourceLocation getTextureLocation(NibiruVillager mob){return ResourceLocation.fromNamespaceAndPath("moreplanets","textures/entity/villager/"+new String[]{"farmer","librarian","medic","green_vein_farmer","green_vein_librarian","green_vein_medic","green_vein_medic"}[mob.getLegacyProfession()]+".png");}
  @Override protected void scale(NibiruVillager mob,PoseStack pose,float partial){float scale=mob.isBaby()?.46875F:.9375F;shadowRadius=mob.isBaby()?.25F:.5F;pose.scale(scale,scale,scale);}
 }
}
