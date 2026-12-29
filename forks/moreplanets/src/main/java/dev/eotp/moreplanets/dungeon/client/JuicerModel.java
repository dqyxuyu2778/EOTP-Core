/* Copyright (c) 2023 Team Galacticraft. MIT; see META-INF/licenses/Galacticraft-LICENSE.txt. */
package dev.eotp.moreplanets.dungeon.client;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;
import dev.eotp.moreplanets.dungeon.Juicer;
public final class JuicerModel extends HierarchicalModel<Juicer>{
private final ModelPart root,body1,body2,head,legRightFront1,legRightFront2,legLeftFront1,legLeftFront2,legRightMidFront1,legRightMidFront2,legLeftMidFront1,legLeftMidFront2,legRightMidBack1,legRightMidBack2,legLeftMidBack1,legLeftMidBack2,legRightBack1,legRightBack2,legLeftBack1,legLeftBack2,back,tail0,tail1,stinger;
public JuicerModel(ModelPart root){this.root=root;this.body1=root.getChild("body1");this.body2=root.getChild("body2");this.head=root.getChild("head");this.legRightFront1=root.getChild("legRightFront1");this.legRightFront2=legRightFront1.getChild("legRightFront2");this.legLeftFront1=root.getChild("legLeftFront1");this.legLeftFront2=legLeftFront1.getChild("legLeftFront2");this.legRightMidFront1=root.getChild("legRightMidFront1");this.legRightMidFront2=legRightMidFront1.getChild("legRightMidFront2");this.legLeftMidFront1=root.getChild("legLeftMidFront1");this.legLeftMidFront2=legLeftMidFront1.getChild("legLeftMidFront2");this.legRightMidBack1=root.getChild("legRightMidBack1");this.legRightMidBack2=legRightMidBack1.getChild("legRightMidBack2");this.legLeftMidBack1=root.getChild("legLeftMidBack1");this.legLeftMidBack2=legLeftMidBack1.getChild("legLeftMidBack2");this.legRightBack1=root.getChild("legRightBack1");this.legRightBack2=legRightBack1.getChild("legRightBack2");this.legLeftBack1=root.getChild("legLeftBack1");this.legLeftBack2=legLeftBack1.getChild("legLeftBack2");this.back=root.getChild("back");this.tail0=root.getChild("tail0");this.tail1=tail0.getChild("tail1");this.stinger=tail1.getChild("stinger");}
@Override public ModelPart root(){return root;}
public static LayerDefinition createLayer(){MeshDefinition mesh=new MeshDefinition();PartDefinition root=mesh.getRoot();
PartDefinition body1=root.addOrReplaceChild("body1",CubeListBuilder.create().texOffs(24,22).mirror().addBox(-3.0F,-1.0F,-4.0F,6.0F,2.0F,8.0F),PartPose.offsetAndRotation(0.0F,0.0F,0.0F,0.0F,0.0F,0.0F));
PartDefinition body2=root.addOrReplaceChild("body2",CubeListBuilder.create().texOffs(0,22).mirror().addBox(-2.5F,-1.5F,-3.5F,5.0F,3.0F,7.0F),PartPose.offsetAndRotation(0.0F,0.0F,0.0F,0.0F,0.0F,0.0F));
PartDefinition head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(52,0).mirror().addBox(-1.5F,-1.5F,-1.5F,3.0F,3.0F,3.0F),PartPose.offsetAndRotation(0.0F,-1.0F,-4.0F,-0.3717861F,0.0F,0.0F));
PartDefinition legRightFront1=root.addOrReplaceChild("legRightFront1",CubeListBuilder.create().texOffs(44,0).mirror().addBox(0.0F,-0.5F,-0.5F,3.0F,1.0F,1.0F),PartPose.offsetAndRotation(-2.5F,0.0F,-3.0F,0.0F,2.453788F,1.115358F));
PartDefinition legRightFront2=legRightFront1.addOrReplaceChild("legRightFront2",CubeListBuilder.create().texOffs(30,0).mirror().addBox(0.0F,-0.5F,-0.5F,6.0F,1.0F,1.0F),PartPose.offsetAndRotation(-1.0F,-3.0F,-1.0F,0.0F,0.371786F,-1.9704661F));
PartDefinition legLeftFront1=root.addOrReplaceChild("legLeftFront1",CubeListBuilder.create().texOffs(44,0).mirror().addBox(0.0F,-0.5F,-0.5F,3.0F,1.0F,1.0F),PartPose.offsetAndRotation(2.5F,0.0F,-3.0F,0.0F,0.7807508F,-1.115358F));
PartDefinition legLeftFront2=legLeftFront1.addOrReplaceChild("legLeftFront2",CubeListBuilder.create().texOffs(30,0).mirror().addBox(0.0F,-0.5F,-0.5F,6.0F,1.0F,1.0F),PartPose.offsetAndRotation(1.0F,-3.0F,-1.0F,0.0F,-0.0743572F,1.9704661F));
PartDefinition legRightMidFront1=root.addOrReplaceChild("legRightMidFront1",CubeListBuilder.create().texOffs(44,0).mirror().addBox(0.0F,-0.5F,-0.5F,3.0F,1.0F,1.0F),PartPose.offsetAndRotation(-2.5F,0.0F,-1.0F,0.0F,2.93711F,1.115358F));
PartDefinition legRightMidFront2=legRightMidFront1.addOrReplaceChild("legRightMidFront2",CubeListBuilder.create().texOffs(30,0).mirror().addBox(0.0F,-0.5F,-0.5F,6.0F,1.0F,1.0F),PartPose.offsetAndRotation(-1.0F,-3.0F,0.0F,0.0F,0.074357F,-1.9704661F));
PartDefinition legLeftMidFront1=root.addOrReplaceChild("legLeftMidFront1",CubeListBuilder.create().texOffs(44,0).mirror().addBox(0.0F,-0.5F,-0.5F,3.0F,1.0F,1.0F),PartPose.offsetAndRotation(2.5F,0.0F,-1.0F,0.0F,0.1858931F,-1.115358F));
PartDefinition legLeftMidFront2=legLeftMidFront1.addOrReplaceChild("legLeftMidFront2",CubeListBuilder.create().texOffs(30,0).mirror().addBox(0.0F,-0.5F,-0.5F,6.0F,1.0F,1.0F),PartPose.offsetAndRotation(1.0F,-3.0F,0.0F,0.0F,0.1487144F,1.9704661F));
PartDefinition legRightMidBack1=root.addOrReplaceChild("legRightMidBack1",CubeListBuilder.create().texOffs(44,0).mirror().addBox(0.0F,-0.5F,-0.5F,3.0F,1.0F,1.0F),PartPose.offsetAndRotation(-2.5F,0.0F,1.0F,0.0F,-3.030057F,1.115358F));
PartDefinition legRightMidBack2=legRightMidBack1.addOrReplaceChild("legRightMidBack2",CubeListBuilder.create().texOffs(30,0).mirror().addBox(0.0F,-0.5F,-0.5F,6.0F,1.0F,1.0F),PartPose.offsetAndRotation(-1.0F,-3.0F,0.0F,0.0F,0.055768F,-1.9704661F));
PartDefinition legLeftMidBack1=root.addOrReplaceChild("legLeftMidBack1",CubeListBuilder.create().texOffs(44,0).mirror().addBox(0.0F,-0.5F,-0.5F,3.0F,1.0F,1.0F),PartPose.offsetAndRotation(2.5F,0.0F,1.0F,0.0F,-0.0371786F,-1.115358F));
PartDefinition legLeftMidBack2=legLeftMidBack1.addOrReplaceChild("legLeftMidBack2",CubeListBuilder.create().texOffs(30,0).mirror().addBox(0.0F,-0.5F,-0.5F,6.0F,1.0F,1.0F),PartPose.offsetAndRotation(1.0F,-3.0F,0.0F,0.0F,-0.1115358F,1.9704661F));
PartDefinition legRightBack1=root.addOrReplaceChild("legRightBack1",CubeListBuilder.create().texOffs(44,0).mirror().addBox(0.0F,-0.5F,-0.5F,3.0F,1.0F,1.0F),PartPose.offsetAndRotation(-2.5F,0.0F,3.0F,0.0F,-2.658271F,1.115358F));
PartDefinition legRightBack2=legRightBack1.addOrReplaceChild("legRightBack2",CubeListBuilder.create().texOffs(30,0).mirror().addBox(0.0F,-0.5F,-0.5F,6.0F,1.0F,1.0F),PartPose.offsetAndRotation(-1.0F,-3.0F,1.0F,0.0F,-0.130125F,-1.9704661F));
PartDefinition legLeftBack1=root.addOrReplaceChild("legLeftBack1",CubeListBuilder.create().texOffs(44,0).mirror().addBox(0.0F,-0.5F,-0.5F,3.0F,1.0F,1.0F),PartPose.offsetAndRotation(2.5F,0.0F,3.0F,0.0F,-0.3346075F,-1.115358F));
PartDefinition legLeftBack2=legLeftBack1.addOrReplaceChild("legLeftBack2",CubeListBuilder.create().texOffs(30,0).mirror().addBox(0.0F,-0.5F,-0.5F,6.0F,1.0F,1.0F),PartPose.offsetAndRotation(1.0F,-3.0F,0.0F,0.0F,-0.1858931F,1.9704661F));
PartDefinition back=root.addOrReplaceChild("back",CubeListBuilder.create().texOffs(0,16).mirror().addBox(-1.5F,-0.5F,-2.5F,3.0F,1.0F,5.0F),PartPose.offsetAndRotation(0.0F,-1.5F,0.0F,0.0F,0.0F,0.0F));
PartDefinition tail0=root.addOrReplaceChild("tail0",CubeListBuilder.create().texOffs(42,17).mirror().addBox(-0.5F,-0.5F,0.0F,1.0F,1.0F,4.0F),PartPose.offsetAndRotation(0.0F,-2.0F,0.0F,0.5205006F,0.0F,0.0F));
PartDefinition tail1=tail0.addOrReplaceChild("tail1",CubeListBuilder.create().texOffs(42,12).mirror().addBox(-0.5F,0.0F,0.0F,1.0F,1.0F,4.0F),PartPose.offsetAndRotation(0.0F,-1.0F,3.0F,2.1389064F,0.0F,0.0F));
PartDefinition stinger=tail1.addOrReplaceChild("stinger",CubeListBuilder.create().texOffs(48,9).mirror().addBox(-0.5F,-1.0F,-0.5F,1.0F,2.0F,1.0F),PartPose.offsetAndRotation(0.0F,-4.2F,-4.133333F,-0.6517624F,0.0F,0.0F));
return LayerDefinition.create(mesh,64,32);}
public static LayerDefinition eggLayer(){MeshDefinition mesh=new MeshDefinition();PartDefinition root=mesh.getRoot();
PartDefinition core=root.addOrReplaceChild("core",CubeListBuilder.create().texOffs(0,39).addBox(-6.0F,0.0F,-6.0F,12.0F,13.0F,12.0F),PartPose.offsetAndRotation(0.0F,8.0F,0.0F,0F,0F,0F));
PartDefinition stoneplate=root.addOrReplaceChild("stoneplate",CubeListBuilder.create().texOffs(0,24).addBox(-6.0F,0.0F,-6.0F,12.0F,1.0F,12.0F),PartPose.offsetAndRotation(0.0F,23.0F,0.0F,0F,0F,0F));
PartDefinition base1=root.addOrReplaceChild("base1",CubeListBuilder.create().texOffs(0,16).addBox(-3.0F,0.0F,-3.0F,6.0F,1.0F,6.0F),PartPose.offsetAndRotation(0.0F,22.0F,0.0F,0F,0F,0F));
PartDefinition base2=root.addOrReplaceChild("base2",CubeListBuilder.create().texOffs(0,4).addBox(-5.0F,0.0F,-5.0F,10.0F,1.0F,10.0F),PartPose.offsetAndRotation(0.0F,21.0F,0.0F,0F,0F,0F));
PartDefinition coreside1=root.addOrReplaceChild("coreside1",CubeListBuilder.create().texOffs(50,45).addBox(0.0F,-5.0F,-4.0F,1.0F,11.0F,8.0F),PartPose.offsetAndRotation(-6.5F,14.0F,0.0F,0F,0F,0F));
PartDefinition coreside2=root.addOrReplaceChild("coreside2",CubeListBuilder.create().texOffs(50,45).addBox(-1.0F,-5.0F,-4.0F,1.0F,11.0F,8.0F),PartPose.offsetAndRotation(6.5F,14.0F,0.0F,0F,0F,0F));
PartDefinition coreside3=root.addOrReplaceChild("coreside3",CubeListBuilder.create().texOffs(50,32).addBox(-4.0F,-5.0F,0.0F,8.0F,11.0F,1.0F),PartPose.offsetAndRotation(0.0F,14.0F,-6.5F,0F,0F,0F));
PartDefinition coreside4=root.addOrReplaceChild("coreside4",CubeListBuilder.create().texOffs(50,32).addBox(-4.0F,-5.0F,-1.0F,8.0F,11.0F,1.0F),PartPose.offsetAndRotation(0.0F,14.0F,6.5F,0F,0F,0F));
PartDefinition top1=root.addOrReplaceChild("top1",CubeListBuilder.create().texOffs(26,17).addBox(-2.5F,-5.0F,-0.5F,5.0F,5.0F,1.0F),PartPose.offsetAndRotation(0.0F,8.5F,-5.0F,-0.5235988F,0.0F,0.0F));
PartDefinition top2=root.addOrReplaceChild("top2",CubeListBuilder.create().texOffs(26,17).addBox(-2.5F,-5.0F,-0.5F,5.0F,5.0F,1.0F),PartPose.offsetAndRotation(5.0F,8.5F,0.0F,-0.5235988F,-1.570796F,0.0F));
PartDefinition top3=root.addOrReplaceChild("top3",CubeListBuilder.create().texOffs(26,17).addBox(-2.5F,-5.0F,-0.5F,5.0F,5.0F,1.0F),PartPose.offsetAndRotation(0.0F,8.5F,5.0F,0.5235988F,0.0F,0.0F));
PartDefinition top4=root.addOrReplaceChild("top4",CubeListBuilder.create().texOffs(26,17).addBox(-2.5F,-5.0F,-0.5F,5.0F,5.0F,1.0F),PartPose.offsetAndRotation(-5.0F,8.5F,0.0F,0.5235988F,-1.570796F,0.0F));
PartDefinition topbase=root.addOrReplaceChild("topbase",CubeListBuilder.create().texOffs(43,4).addBox(-5.0F,0.0F,-5.0F,10.0F,1.0F,10.0F),PartPose.offsetAndRotation(0.0F,7.5F,0.0F,0F,0F,0F));
return LayerDefinition.create(mesh,128,64);}
    private void copyLegAngles(ModelPart parent, ModelPart child)
    {
        child.x = 3F * (parent.x < 0.0F ? -1.0F : 1.0F) * (Mth.sin(parent.xRot) + Mth.cos(parent.yRot));
        child.y = 0.0F;
        child.z = 0.0F;
    }

    private void copyLeftToRight(ModelPart left, ModelPart right)
    {
        right.xRot = left.xRot;
        right.yRot = -left.yRot;
        right.zRot = left.zRot;
    }

    private void copyLeg1LeftToRight(ModelPart left, ModelPart right)
    {
        right.xRot = left.xRot;
        right.yRot = (float) (Math.PI - left.yRot);
        right.zRot = -left.zRot;
    }

    @Override
    public void setupAnim(Juicer entityIn,float f1,float f2,float f3,float f4,float f5)
    {
        Juicer juicer=entityIn;
        root.getAllParts().forEach(ModelPart::resetPose);
        float movement = f1;
        float increment = -1.0F;
        float offset = 0.5F;
        this.legLeftFront1.yRot = Mth.cos(movement) * 0.2F + offset;
        this.legLeftFront1.zRot = (float) (-Math.PI / 3.0F);
        this.legLeftFront2.yRot = Mth.cos(movement) * 0.5F + offset;
        this.legLeftFront2.zRot = (float) (2 * Math.PI / 3.0F);
        offset = 0.05F;
        movement += increment;
        this.legLeftMidFront1.yRot = Mth.cos(movement) * 0.2F + offset;
        this.legLeftMidFront1.zRot = (float) (-Math.PI / 3.0F);
        this.legLeftMidFront2.yRot = Mth.cos(movement) * 0.5F + offset;
        this.legLeftMidFront2.zRot = (float) (2 * Math.PI / 3.0F);
        offset = -0.1F;
        movement += increment;
        this.legLeftMidBack1.yRot = Mth.cos(movement) * 0.2F + offset;
        this.legLeftMidBack1.zRot = (float) (-Math.PI / 3.0F);
        this.legLeftMidBack2.yRot = Mth.cos(movement) * 0.5F + offset;
        this.legLeftMidBack2.zRot = (float) (2 * Math.PI / 3.0F);
        offset = -0.5F;
        movement += increment;
        this.legLeftBack1.yRot = Mth.cos(movement) * 0.2F + offset;
        this.legLeftBack1.zRot = (float) (-Math.PI / 3.0F);
        this.legLeftBack2.yRot = Mth.cos(movement) * 0.5F + offset;
        this.legLeftBack2.zRot = (float) (2 * Math.PI / 3.0F);

        this.copyLegAngles(legLeftFront1, legLeftFront2);
        this.copyLegAngles(legLeftMidFront1, legLeftMidFront2);
        this.copyLegAngles(legLeftMidBack1, legLeftMidBack2);
        this.copyLegAngles(legLeftBack1, legLeftBack2);
        this.copyLegAngles(legRightFront1, legRightFront2);
        this.copyLegAngles(legRightMidFront1, legRightMidFront2);
        this.copyLegAngles(legRightMidBack1, legRightMidBack2);
        this.copyLegAngles(legRightBack1, legRightBack2);

        this.copyLeg1LeftToRight(legLeftFront1, legRightFront1);
        this.copyLeg1LeftToRight(legLeftMidFront1, legRightMidFront1);
        this.copyLeg1LeftToRight(legLeftMidBack1, legRightMidBack1);
        this.copyLeg1LeftToRight(legLeftBack1, legRightBack1);
        this.copyLeftToRight(legLeftFront2, legRightFront2);
        this.copyLeftToRight(legLeftMidFront2, legRightMidFront2);
        this.copyLeftToRight(legLeftMidBack2, legRightMidBack2);
        this.copyLeftToRight(legLeftBack2, legRightBack2);

        this.tail0.y = -1.5F;
        
//        this.tail0.xRot = Mth.cos(movement) * 0.2F + 0.5205006F;
        this.tail0.xRot = juicer.getTarget() != null ? 0.52F : 0.1F;
        this.tail0.yRot = 0.0F;
        this.tail0.zRot = 0.0F;
        this.tail1.xRot = juicer.getTarget() != null ? 2.659407F : 2.7F;
        this.tail1.z = 4 * (Mth.sin(this.tail0.zRot) + Mth.cos(this.tail0.yRot));
        this.tail1.y = 0.5F;
        this.tail1.x = 0.0F;
        this.stinger.xRot = -this.tail0.xRot - (this.tail0.xRot - 2.659407F) - 0.5205006F;
        this.stinger.z = 4 * (Mth.sin(this.tail1.zRot) + Mth.cos(this.tail1.yRot));
        this.stinger.y = 0.5F;
        this.stinger.x = 0.0F;
    }
}
