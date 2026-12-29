package dev.eotp.moreplanets;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
/** Original More Planets cube positions, UVs and wing animation. */
public final class ZergiusModel extends HierarchicalModel<Zergius>{
 private final ModelPart root;public ZergiusModel(ModelPart root){this.root=root;}
 public static LayerDefinition layer(){MeshDefinition mesh=new MeshDefinition();PartDefinition root=mesh.getRoot();
root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(32,0).addBox(-3F, -2.5F, 0F, 6, 5, 10),PartPose.offset(0F, 10F, -5F));
root.addOrReplaceChild("body1",CubeListBuilder.create().texOffs(52,16).addBox(-2.5F, -2F, 0F, 5, 4, 1),PartPose.offset(0F, 10F, 5F));
root.addOrReplaceChild("bodys1",CubeListBuilder.create().texOffs(48,21).addBox(0F, -2F, 0F, 1, 4, 7),PartPose.offset(2.5F, 10F, -3.5F));
root.addOrReplaceChild("bodys2",CubeListBuilder.create().texOffs(48,21).addBox(0F, -2F, 0F, 1, 4, 7),PartPose.offset(-3.5F, 10F, -3.5F));
root.addOrReplaceChild("top",CubeListBuilder.create().texOffs(31,16).addBox(-1F, 0F, 0F, 2, 1, 6),PartPose.offset(0F, 7F, -3F));
root.addOrReplaceChild("wing1",CubeListBuilder.create().texOffs(21,24).addBox(-2.5F, 0F, 0F, 5, 0, 8),PartPose.offsetAndRotation(1F, 7F, 0F, 0F, 1.570796F, 0F));
root.addOrReplaceChild("wing2",CubeListBuilder.create().texOffs(10,24).addBox(-2.5F, 0F, 0F, 5, 0, 8),PartPose.offsetAndRotation(-1F, 7F, 0F, 0F, -1.570796F, 0F));
root.addOrReplaceChild("rod1",CubeListBuilder.create().texOffs(27,0).addBox(-0.5F, -4F, -0.5F, 1, 4, 1),PartPose.offsetAndRotation(1.5F, 8F, -4F, -0.3490659F, 0F, 0F));
root.addOrReplaceChild("rod2",CubeListBuilder.create().texOffs(27,0).addBox(-0.5F, -4F, -0.5F, 1, 4, 1),PartPose.offsetAndRotation(-1.5F, 8F, -4F, -0.3490659F, 0F, 0F));
root.addOrReplaceChild("eye1",CubeListBuilder.create().texOffs(25,6).addBox(-1F, -1F, 0F, 2, 2, 1),PartPose.offset(1.5F, 9F, -6F));
root.addOrReplaceChild("eye2",CubeListBuilder.create().texOffs(25,6).addBox(-1F, -1F, 0F, 2, 2, 1),PartPose.offset(-1.5F, 9F, -6F));
root.addOrReplaceChild("mouth1",CubeListBuilder.create().texOffs(19,14).addBox(-1F, 0F, -4F, 2, 0, 4),PartPose.offset(1F, 11.5F, -4.5F));
root.addOrReplaceChild("mouth2",CubeListBuilder.create().texOffs(19,10).addBox(-1F, 0F, -4F, 2, 0, 4),PartPose.offset(-1F, 11.5F, -4.5F));
 return LayerDefinition.create(mesh,64,32);}
 @Override public ModelPart root(){return root;}
 @Override public void setupAnim(Zergius entity,float swing,float amount,float flap,float yaw,float pitch){root.getChild("wing1").zRot=flap;root.getChild("wing2").zRot=-flap;}
}
