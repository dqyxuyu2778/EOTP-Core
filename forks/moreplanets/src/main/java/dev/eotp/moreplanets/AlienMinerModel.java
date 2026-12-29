package dev.eotp.moreplanets;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
/** Original Alien Miner model geometry and UVs, More Planets MIT. */
public final class AlienMinerModel extends HierarchicalModel<AlienMiner>{
 private final ModelPart root;public AlienMinerModel(ModelPart root){this.root=root;}
 @Override public ModelPart root(){return root;}
 @Override public void setupAnim(AlienMiner entity,float limb,float amount,float age,float yaw,float pitch){}
 public static LayerDefinition layer(){MeshDefinition mesh=new MeshDefinition();PartDefinition root=mesh.getRoot();
root.addOrReplaceChild("armpten1",CubeListBuilder.create().texOffs(0,9).addBox(-0.5F, 0.0F, -0.5F, 2, 1, 1),PartPose.offsetAndRotation(2.799999952316284F, 8.5F, 1.5F, -0.5424940975264884F, -1.3050149876405968F, 0.5584280667383914F));
root.addOrReplaceChild("bottom1",CubeListBuilder.create().texOffs(12,0).addBox(-1.0F, 0.0F, -1.0F, 2, 2, 2),PartPose.offsetAndRotation(0.0F, 14.100000381469727F, 1.0F, -0.06981316953897475F, -0.0F, 0.0F));
root.addOrReplaceChild("top1",CubeListBuilder.create().texOffs(0,26).addBox(-0.5F, 0.0F, -0.5F, 1, 5, 1),PartPose.offsetAndRotation(-0.5F, 3.5F, 1.0F, -1.7453304994104737F, 1.5358897420253812F, -1.5707975785253419F));
root.addOrReplaceChild("head1",CubeListBuilder.create().texOffs(32,0).addBox(-1.0F, 0.0F, -0.5F, 2, 4, 1),PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, -0.2094395160675048F, -0.0F, 0.0F));
root.addOrReplaceChild("armpten2",CubeListBuilder.create().texOffs(0,9).addBox(-0.5F, 0.0F, -0.5F, 2, 1, 1),PartPose.offsetAndRotation(2.799999952316284F, 10.0F, 1.5F, -0.5424940975264884F, -1.3050149876405968F, 0.5584280667383914F));
root.addOrReplaceChild("armp5",CubeListBuilder.create().texOffs(0,12).addBox(-1.5F, 0.0F, -0.5F, 2, 1, 1),PartPose.offsetAndRotation(-1.5F, 10.0F, 0.699999988079071F, 0.0F, 0.43633231520652765F, 0.0F));
root.addOrReplaceChild("tentacle1",CubeListBuilder.create().texOffs(9,11).addBox(-0.5F, 0.0F, -0.5F, 1, 3, 1),PartPose.offsetAndRotation(1.2999999523162842F, 16.0F, 1.5F, -0.2865991743282312F, -0.4121251114290374F, 0.1906692256492553F));
root.addOrReplaceChild("tentacle2",CubeListBuilder.create().texOffs(9,11).addBox(-0.5F, 0.0F, -0.5F, 1, 3, 1),PartPose.offsetAndRotation(-1.2999999523162842F, 16.0F, 1.5F, -0.2865991743282312F, 0.4121251114290374F, -0.1906692256492553F));
root.addOrReplaceChild("head4",CubeListBuilder.create().texOffs(32,0).addBox(-1.0F, 0.0F, -0.5F, 2, 4, 1),PartPose.offsetAndRotation(0.0F, 8.0F, 2.0999999046325684F, 0.2094395160675048F, -0.0F, 0.0F));
root.addOrReplaceChild("bottom2",CubeListBuilder.create().texOffs(12,5).addBox(-1.0F, 0.0F, -1.0F, 2, 2, 2),PartPose.offsetAndRotation(1.399999976158142F, 14.300000190734863F, 1.399999976158142F, -0.11010154654075492F, -0.477108480261695F, 0.23624002651768705F));
root.addOrReplaceChild("armp3",CubeListBuilder.create().texOffs(0,12).addBox(-0.5F, 0.0F, -0.5F, 2, 1, 1),PartPose.offsetAndRotation(1.5F, 11.5F, 0.699999988079071F, 0.0F, -0.43633231520652765F, 0.0F));
root.addOrReplaceChild("bottom3",CubeListBuilder.create().texOffs(12,5).addBox(-1.0F, 0.0F, -1.0F, 2, 2, 2),PartPose.offsetAndRotation(-1.399999976158142F, 14.300000190734863F, 1.399999976158142F, -0.11010154654075492F, 0.477108480261695F, -0.23624002651768705F));
root.addOrReplaceChild("tentacle3",CubeListBuilder.create().texOffs(9,15).addBox(-0.5F, 0.0F, -0.5F, 1, 3, 1),PartPose.offsetAndRotation(0.0F, 15.5F, 0.5F, 0.2094395160675048F, -0.0F, 0.0F));
root.addOrReplaceChild("head2",CubeListBuilder.create().texOffs(32,6).addBox(-1.0F, 0.0F, -0.5F, 2, 5, 1),PartPose.offsetAndRotation(-1.0F, 8.0F, 0.5F, -0.17453292012214658F, 0.5585053563117981F, 0.0F));
root.addOrReplaceChild("armp1",CubeListBuilder.create().texOffs(0,12).addBox(-0.5F, 0.0F, -0.5F, 2, 1, 1),PartPose.offsetAndRotation(1.5F, 8.5F, 0.699999988079071F, 0.0F, -0.43633231520652765F, 0.0F));
root.addOrReplaceChild("top3",CubeListBuilder.create().texOffs(0,18).addBox(-0.30000001192092896F, 0.0F, -1.0F, 1, 5, 2),PartPose.offsetAndRotation(0.0F, 4.0F, 1.0F, -1.5707966408741982F, 1.43116998771694F, -1.5707966378176001F));
root.addOrReplaceChild("armpten3",CubeListBuilder.create().texOffs(0,9).addBox(-0.5F, 0.0F, -0.5F, 2, 1, 1),PartPose.offsetAndRotation(2.799999952316284F, 11.5F, 1.5F, -0.5424940975264884F, -1.3050149876405968F, 0.5584280667383914F));
root.addOrReplaceChild("head6",CubeListBuilder.create().texOffs(32,13).addBox(-1.0F, 0.0F, -0.5F, 2, 4, 1),PartPose.offsetAndRotation(1.0F, 8.0F, 1.5F, 0.17453292012214658F, 0.942477822303772F, 0.0F));
root.addOrReplaceChild("head3",CubeListBuilder.create().texOffs(32,6).addBox(-1.0F, 0.0F, -0.5F, 2, 5, 1),PartPose.offsetAndRotation(1.0F, 8.0F, 0.5F, -0.17453292012214658F, -0.5585053563117981F, 0.0F));
root.addOrReplaceChild("armp4",CubeListBuilder.create().texOffs(0,12).addBox(-1.5F, 0.0F, -0.5F, 2, 1, 1),PartPose.offsetAndRotation(-1.5F, 8.5F, 0.699999988079071F, 0.0F, 0.43633231520652765F, 0.0F));
root.addOrReplaceChild("armp2",CubeListBuilder.create().texOffs(0,12).addBox(-0.5F, 0.0F, -0.5F, 2, 1, 1),PartPose.offsetAndRotation(1.5F, 10.0F, 0.699999988079071F, 0.0F, -0.43633231520652765F, 0.0F));
root.addOrReplaceChild("armpten5",CubeListBuilder.create().texOffs(0,6).addBox(-1.5F, 0.0F, -0.5F, 2, 1, 1),PartPose.offsetAndRotation(-2.799999952316284F, 10.0F, 1.5F, -0.5424940975264884F, 1.3050149876405968F, -0.5584280667383914F));
root.addOrReplaceChild("armp6",CubeListBuilder.create().texOffs(0,12).addBox(-1.5F, 0.0F, -0.5F, 2, 1, 1),PartPose.offsetAndRotation(-1.5F, 11.5F, 0.699999988079071F, 0.0F, 0.43633231520652765F, 0.0F));
root.addOrReplaceChild("armpten4",CubeListBuilder.create().texOffs(0,6).addBox(-1.5F, 0.0F, -0.5F, 2, 1, 1),PartPose.offsetAndRotation(-2.799999952316284F, 8.5F, 1.5F, -0.5424940975264884F, 1.3050149876405968F, -0.5584280667383914F));
root.addOrReplaceChild("head5",CubeListBuilder.create().texOffs(32,13).addBox(-1.0F, 0.0F, -0.5F, 2, 4, 1),PartPose.offsetAndRotation(-1.0F, 8.0F, 1.5F, 0.17453292012214658F, -0.942477822303772F, 0.0F));
root.addOrReplaceChild("top2",CubeListBuilder.create().texOffs(0,26).addBox(-0.5F, 0.0F, -0.5F, 1, 5, 1),PartPose.offsetAndRotation(0.5F, 3.5F, 1.0F, -1.3962646591661803F, 1.5358897420253812F, -1.5707975785253419F));
root.addOrReplaceChild("armpten6",CubeListBuilder.create().texOffs(0,6).addBox(-1.5F, 0.0F, -0.5F, 2, 1, 1),PartPose.offsetAndRotation(-2.799999952316284F, 11.5F, 1.5F, -0.5424940975264884F, 1.3050149876405968F, -0.5584280667383914F));
return LayerDefinition.create(mesh,64,32);}
}
