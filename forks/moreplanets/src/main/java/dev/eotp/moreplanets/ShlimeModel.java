package dev.eotp.moreplanets;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
/** Original Shlime model boxes, hierarchy and UVs (More Planets MIT). */
public final class ShlimeModel extends HierarchicalModel<Shlime>{
 private final ModelPart root;public ShlimeModel(ModelPart root){this.root=root;}
 @Override public ModelPart root(){return root;}
 public static LayerDefinition layer(){MeshDefinition mesh=new MeshDefinition();PartDefinition root=mesh.getRoot();
PartDefinition body=root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(32,0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8),PartPose.offset(0.0F, 24.0F, 0.0F));
PartDefinition bodyside1=root.addOrReplaceChild("bodyside1",CubeListBuilder.create().texOffs(21,0).addBox(0.0F, 0.0F, -2.0F, 1, 3, 4),PartPose.offset(-5.0F, 17.0F, 1.0F));
PartDefinition vein2=root.addOrReplaceChild("vein2",CubeListBuilder.create().texOffs(27,11).addBox(0.0F, 0.0F, 0.0F, 1, 2, 1),PartPose.offset(-4.5F, 15.0F, -0.5F));
PartDefinition vein4=root.addOrReplaceChild("vein4",CubeListBuilder.create().texOffs(27,11).addBox(0.0F, 0.0F, 0.0F, 1, 2, 1),PartPose.offset(3.5F, 15.0F, -0.5F));
PartDefinition vein3=root.addOrReplaceChild("vein3",CubeListBuilder.create().texOffs(25,8).addBox(0.0F, 0.0F, 0.0F, 2, 1, 1),PartPose.offset(2.0F, 14.5F, -0.5F));
PartDefinition head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(11,11).addBox(-1.5F, 0.0F, 0.0F, 3, 1, 1),PartPose.offset(0.0F, 15.5F, -4.5F));
PartDefinition vein5=root.addOrReplaceChild("vein5",CubeListBuilder.create().texOffs(27,11).addBox(0.0F, 0.0F, 0.0F, 1, 2, 1),PartPose.offset(0.5F, 15.5F, 3.5F));
PartDefinition wool=root.addOrReplaceChild("wool",CubeListBuilder.create().texOffs(48,17).addBox(-2.0F, -4.0F, -2.0F, 4, 4, 4),PartPose.offset(0.0F, 16.0F, 0.0F));
PartDefinition vein1=root.addOrReplaceChild("vein1",CubeListBuilder.create().texOffs(25,8).addBox(0.0F, 0.0F, 0.0F, 2, 1, 1),PartPose.offset(-4.0F, 14.5F, -0.5F));
PartDefinition tail1=root.addOrReplaceChild("tail1",CubeListBuilder.create().texOffs(11,0).addBox(-1.0F, -2.0F, -1.0F, 2, 2, 2),PartPose.offsetAndRotation(0.0F, 21.0F, 3.5F, -1.0471975803375244F, 0.0F, 0.0F));
PartDefinition vein8=root.addOrReplaceChild("vein8",CubeListBuilder.create().texOffs(20,11).addBox(0.0F, 0.0F, 0.0F, 1, 1, 2),PartPose.offset(-1.5333333015441895F, 14.5F, 2.0F));
PartDefinition vein6=root.addOrReplaceChild("vein6",CubeListBuilder.create().texOffs(27,11).addBox(0.0F, 0.0F, 0.0F, 1, 2, 1),PartPose.offset(-1.5F, 15.5F, 3.5F));
PartDefinition vein7=root.addOrReplaceChild("vein7",CubeListBuilder.create().texOffs(20,11).addBox(0.0F, 0.0F, 0.0F, 1, 1, 2),PartPose.offset(0.46666666865348816F, 14.5F, 2.0F));
PartDefinition bodyside2=root.addOrReplaceChild("bodyside2",CubeListBuilder.create().texOffs(21,0).addBox(0.0F, 0.0F, -2.0F, 1, 3, 4),PartPose.offset(4.0F, 17.0F, 1.0F));
PartDefinition tail2=tail1.addOrReplaceChild("tail2",CubeListBuilder.create().texOffs(11,0).addBox(-1.0F, -2.0F, -1.0F, 2, 2, 2),PartPose.offsetAndRotation(0.0F, -1.8F, 0.0F, 0.13962634015954636F, 0.0F, 0.0F));
PartDefinition tail4=tail2.addOrReplaceChild("tail4",CubeListBuilder.create().texOffs(15,5).addBox(-0.5F, -2.0F, -0.5F, 1, 2, 1),PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, -0.5585053606381855F));
PartDefinition tail3=tail2.addOrReplaceChild("tail3",CubeListBuilder.create().texOffs(15,5).addBox(-0.5F, -2.0F, -0.5F, 1, 2, 1),PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.5585053606381855F));
return LayerDefinition.create(mesh,64,32);}
 @Override public void prepareMobModel(Shlime entity,float swing,float amount,float partial){root.getChild("tail1").xRot=entity.tailAngle(partial);}
 @Override public void setupAnim(Shlime entity,float swing,float amount,float age,float yaw,float pitch){}
}
