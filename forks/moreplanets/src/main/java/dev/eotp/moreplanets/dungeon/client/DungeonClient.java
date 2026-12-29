package dev.eotp.moreplanets.dungeon.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Slime;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.*;
import dev.eotp.moreplanets.PlanetArrowRenderer;
import dev.eotp.moreplanets.dungeon.*;

@EventBusSubscriber(modid="moreplanets",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class DungeonClient {
 @SubscribeEvent public static void setup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event){event.enqueueWork(()->{for(var liquid:dev.eotp.moreplanets.PlanetFluids.ALL.values())if(!liquid.lava){net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(liquid.source.get(),RenderType.translucent());net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(liquid.flowing.get(),RenderType.translucent());}});}
 static ResourceLocation texture(String name) { return ResourceLocation.fromNamespaceAndPath("moreplanets","textures/entity/"+name+".png"); }
 static ModelLayerLocation layer(String name) { return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("moreplanets","dungeon_"+name),"main"); }
 @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) { event.registerLayerDefinition(layer("juicer"),JuicerModel::createLayer);event.registerLayerDefinition(layer("juicer_egg"),JuicerModel::eggLayer);for(String kind:java.util.List.of("purlonite","cheese","vein","tentacle","worm","floater"))event.registerLayerDefinition(layer(kind),()->DungeonModel.layer(kind));event.registerLayerDefinition(layer("giant_worm"),DungeonExtraModels::giant_worm);event.registerLayerDefinition(layer("egg"),DungeonExtraModels::egg); }
 @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
  event.registerEntityRenderer(NibiruGuardians.GUARDIAN.get(),c->new InfectedGuardianView(c,false));
  event.registerEntityRenderer(NibiruGuardians.ELDER.get(),c->new InfectedGuardianView(c,true));
  event.registerEntityRenderer(BossContent.PURLONITE_SPIDER.get(),c->new SpiderRenderer<PurloniteSpider>(c){@Override public ResourceLocation getTextureLocation(PurloniteSpider e){return texture("infected_purlonite_spider");}@Override protected void scale(PurloniteSpider e,PoseStack pose,float partial){pose.scale(.7F,.7F,.7F);}});
  event.registerEntityRenderer(BossContent.JUICER.get(),JuicerRenderer::new);event.registerBlockEntityRenderer(DungeonContent.JUICER_EGG_ENTITY.get(),JuicerEggRenderer::new);
  event.registerEntityRenderer(BossContent.PURLONITE.get(),c->new MobView<>(c,"purlonite","infected_purlonite_slime_boss",1));
  event.registerEntityRenderer(BossContent.SLIME_MINION.get(),c->new MobView<>(c,"purlonite","infected_purlonite_slime_boss",1));
  event.registerEntityRenderer(BossContent.CHEESE.get(),c->new MobView<>(c,"cheese","cheese_cube_eye_boss",1));
  event.registerEntityRenderer(BossContent.VEIN.get(),c->new MobView<>(c,"vein","vein_floater",2));
  event.registerEntityRenderer(BossContent.MINI_VEIN.get(),c->new MobView<>(c,"vein","vein_floater",1));
  event.registerEntityRenderer(BossContent.VEIN_MINION.get(),c->new MobView<>(c,"vein","vein_floater",.5F));
  event.registerEntityRenderer(BossContent.CHEESE_FLOATER.get(),c->new MobView<>(c,"floater","cheese_floater",.5F));
  event.registerEntityRenderer(BossContent.WORM.get(),c->new MobView<>(c,"worm","infected_purlonite_worm",.3F));
  event.registerEntityRenderer(BossContent.ALBETIUS_WORM.get(),c->new MobView<>(c,"worm","albetius_worm",.3F));
  event.registerEntityRenderer(BossContent.TENTACLE.get(),TentacleView::new);
  event.registerEntityRenderer(BossContent.CHEESE_SPORE.get(),ProjectileView::new);event.registerEntityRenderer(BossContent.SMALL_CHEESE_SPORE.get(),ProjectileView::new);event.registerEntityRenderer(BossContent.VEIN_BALL.get(),ProjectileView::new);
  event.registerEntityRenderer(NibiruMobs.ZOMBIE.get(),c->new ZombieRenderer(c){@Override public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.Zombie e){return texture("infected_zombie");}});
  event.registerEntityRenderer(NibiruMobs.SKELETON.get(),c->new SkeletonRenderer(c){@Override public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.AbstractSkeleton e){return texture("infected_skeleton");}});
  event.registerEntityRenderer(NibiruMobs.CREEPER.get(),c->new CreeperRenderer(c){@Override public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.Creeper e){return texture("infected_creeper");}});
  event.registerEntityRenderer(NibiruMobs.WORM.get(),c->new SilverfishRenderer(c){@Override public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.Silverfish e){return texture("infected_worm");}});
  event.registerEntityRenderer(NibiruMobs.GIANT_WORM.get(),c->new MobView<>(c,"giant_worm","giant_worm",.65F));
  event.registerEntityRenderer(dev.eotp.moreplanets.PlanetSnowballs.INFECTED_TYPE.get(),ThrownItemRenderer::new);event.registerEntityRenderer(dev.eotp.moreplanets.PlanetSnowballs.PURIFIED_TYPE.get(),ThrownItemRenderer::new);
  event.registerEntityRenderer(NibiruMobs.ARROW_TYPE.get(),c->new PlanetArrowRenderer<>(c, PlanetArrowRenderer.Style.INFECTED));
  event.registerBlockEntityRenderer(DungeonContent.CHEST.get(),PlanetChestRenderer::new);event.registerBlockEntityRenderer(DungeonContent.EGG_ENTITY.get(),EggRenderer::new);
 }
 @SubscribeEvent public static void fluids(RegisterClientExtensionsEvent event) {
event.registerItem(new IClientItemExtensions(){
 private final net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer renderer=new net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer(net.minecraft.client.Minecraft.getInstance().getBlockEntityRenderDispatcher(),net.minecraft.client.Minecraft.getInstance().getEntityModels()){
 @Override public void renderByItem(net.minecraft.world.item.ItemStack stack,net.minecraft.world.item.ItemDisplayContext display,PoseStack pose,MultiBufferSource buffers,int light,int overlay){var models=net.minecraft.client.Minecraft.getInstance().getEntityModels();JuicerEggRenderer.draw(models.bakeLayer(layer("juicer_egg")),new JuicerModel(models.bakeLayer(layer("juicer"))),0,pose,buffers,light,overlay);}};
 @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer(){return renderer;}},DungeonContent.block("juicer_egg").asItem());

  for(String name:java.util.List.of("alien_chest","alien_berry_chest","cheese_spore_chest","infected_chest","diona_ancient_chest","diona_treasure_chest","chalos_ancient_chest","chalos_treasure_chest","nibiru_ancient_chest","nibiru_treasure_chest"))event.registerItem(new IClientItemExtensions(){
   private final net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer renderer=new net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer(net.minecraft.client.Minecraft.getInstance().getBlockEntityRenderDispatcher(),net.minecraft.client.Minecraft.getInstance().getEntityModels()){
    @Override public void renderByItem(net.minecraft.world.item.ItemStack stack,net.minecraft.world.item.ItemDisplayContext display,PoseStack pose,MultiBufferSource buffers,int light,int overlay){net.minecraft.client.Minecraft.getInstance().getBlockEntityRenderDispatcher().renderItem(new TreasureChest(net.minecraft.core.BlockPos.ZERO,DungeonContent.block(name).defaultBlockState()),pose,buffers,light,overlay);}
   };
   @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer(){return renderer;}
  },DungeonContent.block(name).asItem());
  for(var liquid:dev.eotp.moreplanets.PlanetFluids.ALL.values())event.registerFluidType(new IClientFluidTypeExtensions(){
   @Override public ResourceLocation getStillTexture(){return ResourceLocation.fromNamespaceAndPath("moreplanets",liquid.name.equals("xpjuice")?"blocks/xpjuice_still":liquid.lava?"blocks/nuclear_waste_lava_still":"blocks/planet_water_still");}
   @Override public ResourceLocation getFlowingTexture(){return ResourceLocation.fromNamespaceAndPath("moreplanets",liquid.name.equals("xpjuice")?"blocks/xpjuice_flowing":liquid.lava?"blocks/nuclear_waste_lava_flow":"blocks/planet_water_flow");}
   @Override public int getTintColor(){return liquid.color;}
  },liquid.type.get());

  event.registerItem(new IClientItemExtensions(){
   private final net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer renderer=new net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer(net.minecraft.client.Minecraft.getInstance().getBlockEntityRenderDispatcher(),net.minecraft.client.Minecraft.getInstance().getEntityModels()){
    @Override public void renderByItem(net.minecraft.world.item.ItemStack stack,net.minecraft.world.item.ItemDisplayContext display,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
     EggRenderer.draw(net.minecraft.client.Minecraft.getInstance().getEntityModels().bakeLayer(layer("egg")),net.minecraft.client.Minecraft.getInstance().level==null?0:net.minecraft.client.Minecraft.getInstance().level.getGameTime(),pose,buffers,light,overlay);
    }
   };
   @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer(){return renderer;}
  },DungeonContent.block("zelius_egg").asItem());
 event.registerFluidType(new IClientFluidTypeExtensions(){
  @Override public ResourceLocation getStillTexture(){return ResourceLocation.fromNamespaceAndPath("moreplanets","blocks/nuclear_waste_lava_still");}
  @Override public ResourceLocation getFlowingTexture(){return ResourceLocation.fromNamespaceAndPath("moreplanets","blocks/nuclear_waste_lava_flow");}
  @Override public int getTintColor(){return 0xFF96BB21;}
 },DungeonHazards.WASTE_TYPE.get()); }
 private static final class MobView<T extends Mob> extends MobRenderer<T,DungeonModel<T>> {
  private final String kind,name;
  MobView(EntityRendererProvider.Context context,String kind,String name,float shadow){super(context,new DungeonModel<>(context.bakeLayer(layer(kind)),kind),shadow);this.kind=kind;this.name=name;if(kind.equals("purlonite"))addLayer(new Barrier<>(this));if(kind.equals("purlonite")||kind.equals("cheese")||kind.equals("vein"))addLayer(new BossDeathLayer<>(this));
   if(kind.equals("purlonite")||kind.equals("cheese")||kind.equals("floater")||kind.equals("worm")&&!name.equals("giant_worm"))addLayer(new Glow<>(this,name+(kind.equals("purlonite")||kind.equals("cheese")?"_glow":name.equals("albetius_worm")?"_eye":"_eyes")));
  }
  @Override public ResourceLocation getTextureLocation(T entity){return texture(name);}
  @Override protected float getFlipDegrees(T entity){return kind.equals("giant_worm")?180:entity instanceof PurloniteBoss||entity instanceof CheeseBoss||entity instanceof VeinBoss?0:super.getFlipDegrees(entity);}
  @Override public void render(T entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
   if(entity instanceof PurloniteBoss boss&&boss.barrier()) {
    var nearest=boss.level().getEntitiesOfClass(PurloniteTentacle.class,boss.getBoundingBox().inflate(32)).stream().min(java.util.Comparator.comparingDouble(boss::distanceToSqr));
    nearest.ifPresent(tentacle->{pose.pushPose();pose.translate(0,-1,0);var delta=tentacle.getPosition(partial).subtract(boss.getPosition(partial)).add(0,-1,0);EnderDragonRenderer.renderCrystalBeams((float)delta.x,(float)delta.y,(float)delta.z,partial,boss.tickCount,pose,buffers,light);pose.popPose();});
   }
   if(entity instanceof VeinBoss boss)VineBeam.render(boss,partial,pose,buffers);
   super.render(entity,yaw,partial,pose,buffers,light);
  }
  @Override protected void scale(T entity,PoseStack pose,float partial){
   if(entity instanceof Slime slime){float size=slime.getSize(),squish=Mth.lerp(partial,slime.oSquish,slime.squish)/(size*.5F+1),factor=1/(squish+1);pose.scale(factor*size,size/factor,factor*size);}
   else if(entity instanceof CheeseBoss){pose.translate(0,-.25,0);pose.scale(1.5F,1.5F,1.5F);}
   else if(kind.equals("giant_worm")){pose.scale(.25F,.25F,.25F);}
   else if(kind.equals("vein")){float scale=entity instanceof VeinBoss boss?(boss.mini()?6:12):1.5F;pose.translate(0,scale==12?4:scale==6?2:.85,0);pose.scale(scale,scale,scale);}
   else if(kind.equals("floater")){float hover=Mth.sin((entity.tickCount+partial)/12)/30+.5F;pose.translate(0,.5-hover*hover-hover,0);}
  }
 }
 private static final class Barrier<T extends Mob> extends RenderLayer<T,DungeonModel<T>> {
  Barrier(MobRenderer<T,DungeonModel<T>> parent){super(parent);}
  @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,T entity,float swing,float amount,float partial,float age,float yaw,float pitch){
   if(entity instanceof PurloniteBoss boss&&boss.barrier()) {float offset=(entity.tickCount+partial)*.01F;getParentModel().renderToBuffer(pose,buffers.getBuffer(RenderType.energySwirl(texture("purlonite_barrier"),offset,offset)),15728880,OverlayTexture.NO_OVERLAY,0xFF808080);}
  }
 }
 private static final class Glow<T extends Mob> extends RenderLayer<T,DungeonModel<T>> {
  private final ResourceLocation texture;
  Glow(MobRenderer<T,DungeonModel<T>> parent,String name){super(parent);texture=texture(name);}
  @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,T entity,float swing,float amount,float partial,float age,float yaw,float pitch){getParentModel().renderToBuffer(pose,buffers.getBuffer(RenderType.eyes(texture)),15728880,OverlayTexture.NO_OVERLAY,-1);}
 }
 private static final class TentacleView extends EntityRenderer<PurloniteTentacle> {
  private final DungeonModel<PurloniteTentacle> model;
  TentacleView(EntityRendererProvider.Context context){super(context);model=new DungeonModel<>(context.bakeLayer(layer("tentacle")),"tentacle");}
  @Override public ResourceLocation getTextureLocation(PurloniteTentacle entity){return texture("infected_purlonite_tentacle");}
  @Override public void render(PurloniteTentacle entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){pose.pushPose();pose.translate(0,1.5,0);pose.scale(-1,-1,1);model.setupAnim(entity,0,0,entity.tickCount+partial,0,0);model.renderToBuffer(pose,buffers.getBuffer(RenderType.entityCutout(getTextureLocation(entity))),light,OverlayTexture.NO_OVERLAY,-1);model.renderToBuffer(pose,buffers.getBuffer(RenderType.eyes(texture("infected_purlonite_tentacle_eyes"))),15728880,OverlayTexture.NO_OVERLAY,-1);pose.popPose();super.render(entity,yaw,partial,pose,buffers,light);}
 }
 private static final class ProjectileView extends EntityRenderer<BossProjectile> {
  ProjectileView(EntityRendererProvider.Context context){super(context);}
  @Override public ResourceLocation getTextureLocation(BossProjectile entity){return texture(entity.getType()==BossContent.VEIN_BALL.get()?"vein_ball":"cheese_spore");}
  @Override public void render(BossProjectile entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){pose.pushPose();pose.mulPose(entityRenderDispatcher.cameraOrientation());pose.mulPose(Axis.YP.rotationDegrees(180));float size=entity.getType()==BossContent.CHEESE_SPORE.get()?1:.3125F;pose.scale(size,size,size);var v=buffers.getBuffer(RenderType.entityCutout(getTextureLocation(entity)));var matrix=pose.last();v.addVertex(matrix,-.5F,-.25F,0).setColor(-1).setUv(0,1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(matrix,0,1,0);v.addVertex(matrix,.5F,-.25F,0).setColor(-1).setUv(1,1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(matrix,0,1,0);v.addVertex(matrix,.5F,.75F,0).setColor(-1).setUv(1,0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(matrix,0,1,0);v.addVertex(matrix,-.5F,.75F,0).setColor(-1).setUv(0,0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(matrix,0,1,0);pose.popPose();super.render(entity,yaw,partial,pose,buffers,light);}
 }
}
