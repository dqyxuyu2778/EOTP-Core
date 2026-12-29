package dev.eotp.moreplanets;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
/** Original cube coordinates/UVs and animations, through native 1.21 model parts. */
public final class FronosPetRenderer extends MobRenderer<FronosPets.Pet,FronosPetRenderer.PetModel> {
 public static ModelLayerLocation layer(String kind){return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("moreplanets",kind),"main");}
 public FronosPetRenderer(EntityRendererProvider.Context context,String kind){super(context,new PetModel(context.bakeLayer(layer(kind)),kind),kind.equals("marshmallow")?.35F:.5F);}
 public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event){for(String kind:new String[]{"bearry","giant_blueberry","marshmallow"})event.registerLayerDefinition(layer(kind),()->createLayer(kind));}
 @Override public ResourceLocation getTextureLocation(FronosPets.Pet pet){return ResourceLocation.fromNamespaceAndPath("moreplanets","textures/entity/"+(pet.isMarshmallow()?"marshmallow/":"fronos_fruits/")+pet.kind()+pet.faceSuffix()+".png");}
 @Override protected void scale(FronosPets.Pet pet,PoseStack pose,float partial){if(pet.isMarshmallow()&&pet.isInSittingPose())pose.scale(.8F,.8F,.8F);}
 public static final class PetModel extends EntityModel<FronosPets.Pet> {
  private final ModelPart root;private final String kind;
  PetModel(ModelPart root,String kind){this.root=root;this.kind=kind;}
  @Override public void setupAnim(FronosPets.Pet pet,float swing,float amount,float age,float yaw,float pitch){
   root.getAllParts().forEach(ModelPart::resetPose);
   if(kind.equals("marshmallow"))return;
   if(pet.isInSittingPose()){
    root.getChild("body").y=14.1F;root.getChild("hand1").y=19F;root.getChild("hand2").y=19F;
    if(kind.equals("bearry"))root.getChild("breach").y=8F;
    else {for(int i=1;i<=4;i++)root.getChild("top"+i).y=14F;root.getChild("top5").y=13.5F;}
   }
   root.getChild("leg1").xRot=Mth.cos(swing*.6662F)*1.85F*amount;
   root.getChild("leg2").xRot=Mth.cos(swing*.6662F+(float)Math.PI)*1.85F*amount;
  }
  @Override public void renderToBuffer(PoseStack pose,VertexConsumer vertices,int light,int overlay,int color){
   pose.pushPose();if(young){pose.scale(.5F,.5F,.5F);pose.translate(0,1.5,0);}root.render(pose,vertices,light,overlay,color);pose.popPose();
  }
 }
 private static LayerDefinition createLayer(String kind){var mesh=new MeshDefinition();var root=mesh.getRoot();switch(kind){
case "bearry" -> {
root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,0).addBox(0F,0F,-4F,10,10,10),PartPose.offsetAndRotation(-5F,10F,-1F,0F,0F,0F));
root.addOrReplaceChild("leg1",CubeListBuilder.create().texOffs(60,0).addBox(-1F,0F,-1F,3,4,3),PartPose.offsetAndRotation(-3F,20F,-1F,0F,0F,0F));
root.addOrReplaceChild("leg2",CubeListBuilder.create().texOffs(60,0).addBox(-1F,0F,-1F,3,4,3),PartPose.offsetAndRotation(2F,20F,-1F,0F,0F,0F));
root.addOrReplaceChild("hand1",CubeListBuilder.create().texOffs(60,10).addBox(0F,0F,-0.5F,1,4,1),PartPose.offsetAndRotation(4.5F,15F,0F,0F,0F,-0.7853982F));
root.addOrReplaceChild("hand2",CubeListBuilder.create().texOffs(60,10).addBox(-1F,0F,-0.5F,1,4,1),PartPose.offsetAndRotation(-4.5F,15F,0F,0F,0F,0.7853982F));
root.addOrReplaceChild("breach",CubeListBuilder.create().texOffs(0,30).addBox(0F,0F,0F,2,6,2),PartPose.offsetAndRotation(-1F,4F,-1F,0F,0F,0F));
return LayerDefinition.create(mesh,128,64);}
case "giant_blueberry" -> {
root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,0).addBox(0F,0F,-4F,10,10,10),PartPose.offsetAndRotation(-5F,10F,-1F,0F,0F,0F));
root.addOrReplaceChild("leg1",CubeListBuilder.create().texOffs(60,0).addBox(-1F,0F,-1F,3,4,3),PartPose.offsetAndRotation(-3F,20F,-1F,0F,0F,0F));
root.addOrReplaceChild("leg2",CubeListBuilder.create().texOffs(60,0).addBox(-1F,0F,-1F,3,4,3),PartPose.offsetAndRotation(2F,20F,-1F,0F,0F,0F));
root.addOrReplaceChild("hand1",CubeListBuilder.create().texOffs(60,10).addBox(0F,0F,-0.5F,1,4,1),PartPose.offsetAndRotation(4.5F,15F,0F,0F,0F,-0.7853982F));
root.addOrReplaceChild("hand2",CubeListBuilder.create().texOffs(60,10).addBox(-1F,0F,-0.5F,1,4,1),PartPose.offsetAndRotation(-4.5F,15F,0F,0F,0F,0.7853982F));
root.addOrReplaceChild("top1",CubeListBuilder.create().texOffs(11,0).addBox(-1F,-2F,0F,2,2,1),PartPose.offsetAndRotation(0F,10F,-1.5F,-0.2443461F,0F,0F));
root.addOrReplaceChild("top2",CubeListBuilder.create().texOffs(11,0).addBox(-1F,-2F,0F,2,2,1),PartPose.offsetAndRotation(-2F,10F,0.5F,-0.1396263F,1.570796F,0F));
root.addOrReplaceChild("top3",CubeListBuilder.create().texOffs(11,0).addBox(-1F,-2F,0F,2,2,1),PartPose.offsetAndRotation(0F,10F,1.5F,-0.1396263F,-0.3490658F,0F));
root.addOrReplaceChild("top4",CubeListBuilder.create().texOffs(11,0).addBox(-1F,-2F,0F,2,2,1),PartPose.offsetAndRotation(2F,10F,1F,-0.1396263F,-1.815142F,0F));
root.addOrReplaceChild("top5",CubeListBuilder.create().texOffs(11,0).addBox(0F,0F,0F,2,1,2),PartPose.offsetAndRotation(-1F,9.5F,-1F,0F,0F,0F));
return LayerDefinition.create(mesh,128,64);}
case "marshmallow" -> {
root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,0).addBox(0F,0F,0F,6,6,8),PartPose.offsetAndRotation(-3F,18F,-4F,0F,0F,0F));
return LayerDefinition.create(mesh,64,32);}
 default -> throw new IllegalArgumentException(kind);
 }}
}
