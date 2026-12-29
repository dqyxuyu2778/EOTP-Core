package dev.eotp.moreplanets.dungeon.client;
import java.util.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.util.Mth;
/** Original More Planets box coordinates, UVs, part parenting and animation formulas. */
public final class DungeonModel<T extends Entity> extends EntityModel<T> {
 public final ModelPart root;private final String kind;private final Map<String,ModelPart> parts=new HashMap<>();
 public DungeonModel(ModelPart root,String kind){super(net.minecraft.client.renderer.RenderType::entityTranslucent);this.root=root;this.kind=kind;switch(kind){case "purlonite" -> {parts.put("body1",root.getChild("body1"));parts.put("body2",root.getChild("body2"));parts.put("eye1",root.getChild("eye1"));parts.put("eye2",root.getChild("eye2"));parts.put("eye3",root.getChild("eye3"));parts.put("eye4",root.getChild("eye4"));parts.put("eye5",root.getChild("eye5"));}case "cheese" -> {parts.put("body1",root.getChild("body1"));parts.put("body2",root.getChild("body2"));parts.put("body3",root.getChild("body3"));parts.put("body4",root.getChild("body4"));parts.put("eye",root.getChild("eye"));}case "vein" -> {parts.put("base4",root.getChild("base4"));parts.put("tailhead3",root.getChild("tailhead3"));parts.put("tailtop2",root.getChild("tailtop2"));parts.put("tailtop44",root.getChild("tailtop4").getChild("tailtop44"));parts.put("tail5",root.getChild("tail5"));parts.put("tailtop3",root.getChild("tailtop3"));parts.put("tailhead4",root.getChild("tailhead4"));parts.put("tail66",root.getChild("tail6").getChild("tail66"));parts.put("tailtop33",root.getChild("tailtop3").getChild("tailtop33"));parts.put("tailtop22",root.getChild("tailtop2").getChild("tailtop22"));parts.put("tail22",root.getChild("tail2").getChild("tail22"));parts.put("tail33",root.getChild("tail3").getChild("tail33"));parts.put("tail77",root.getChild("tail7").getChild("tail77"));parts.put("tail55",root.getChild("tail5").getChild("tail55"));parts.put("tail7",root.getChild("tail7"));parts.put("tailtop4",root.getChild("tailtop4"));parts.put("tailhead2",root.getChild("tailhead2"));parts.put("tail1",root.getChild("tail1"));parts.put("tailbase",root.getChild("tailbase"));parts.put("tail3",root.getChild("tail3"));parts.put("tail4",root.getChild("tail4"));parts.put("base",root.getChild("base"));parts.put("tailhead1",root.getChild("tailhead1"));parts.put("tail11",root.getChild("tail1").getChild("tail11"));parts.put("tail44",root.getChild("tail4").getChild("tail44"));parts.put("base1",root.getChild("base1"));parts.put("base2",root.getChild("base2"));parts.put("tail2",root.getChild("tail2"));parts.put("tailtop11",root.getChild("tailtop1").getChild("tailtop11"));parts.put("base3",root.getChild("base3"));parts.put("tailtop1",root.getChild("tailtop1"));parts.put("tail6",root.getChild("tail6"));}case "tentacle" -> {parts.put("eye1",root.getChild("body1").getChild("eye1"));parts.put("eye7",root.getChild("body1").getChild("body2").getChild("eye7"));parts.put("body3",root.getChild("body1").getChild("body2").getChild("body3"));parts.put("body4",root.getChild("body1").getChild("body2").getChild("body3").getChild("body4"));parts.put("eye8",root.getChild("body1").getChild("body2").getChild("eye8"));parts.put("body1",root.getChild("body1"));parts.put("eye6",root.getChild("body1").getChild("body2").getChild("eye6"));parts.put("eye3",root.getChild("body1").getChild("eye3"));parts.put("eye4",root.getChild("body1").getChild("eye4"));parts.put("body2",root.getChild("body1").getChild("body2"));parts.put("eye5",root.getChild("body1").getChild("body2").getChild("eye5"));parts.put("eye2",root.getChild("body1").getChild("eye2"));}case "worm" -> {parts.put("body1",root.getChild("body1"));parts.put("body2",root.getChild("body2"));parts.put("body3",root.getChild("body3"));parts.put("body4",root.getChild("body4"));parts.put("tentacle1",root.getChild("tentacle1"));parts.put("tentacle2",root.getChild("tentacle2"));}case "floater" -> {parts.put("body1",root.getChild("body1"));parts.put("body2",root.getChild("body2"));parts.put("body3",root.getChild("body3"));parts.put("body4",root.getChild("body4"));parts.put("eye1",root.getChild("eye1"));parts.put("eye2",root.getChild("eye2"));parts.put("eye3",root.getChild("eye3"));parts.put("eye4",root.getChild("eye4"));}}}

 @Override public void setupAnim(T entity,float limbSwing,float limbSwingAmount,float ageInTicks,float netHeadYaw,float headPitch){root.getAllParts().forEach(ModelPart::resetPose);switch(kind){
case "giant_worm" -> {
 float speed=.03F*(entity.getId()%10)+.05F;
 for(int i=0;i<9;i++){var part=root.getChild("body_"+i);part.x=Mth.sin(ageInTicks*.9F+i*.15F*(float)Math.PI)*(float)Math.PI*(i==8?.7F:1)*Math.abs(i-2);part.zRot=entity.tickCount*speed-(float)Math.PI/15*i;}
 root.getChild("head").zRot=entity.tickCount*speed+(float)Math.PI/8;
 for(int i=0;i<4;i++)for(int j=0;j<4;j++){var part=root.getChild("pincers_"+i+"_"+j);part.zRot=entity.tickCount*speed+(float)Math.PI/2*j;part.xRot=Mth.sin(entity.tickCount*speed)*4.5F*(float)Math.PI/180-(float)Math.PI;}
}
case "cheese" -> {
        float partialTicks = entity.tickCount + ageInTicks;
        float z = (float)Math.PI * 0.05F;
        float z1 = (float)Math.PI * -0.05F;
        parts.get("body1").z += (-0.025F) * 16;
        parts.get("body3").z += (0.025F) * 16;
        parts.get("body1").zRot = partialTicks * z + (float) (Math.PI / 8);
        parts.get("body2").zRot = -partialTicks * z + (float) (Math.PI / 8);
        parts.get("body3").zRot = partialTicks * z1 + (float) (Math.PI / 8) * 0.5F;
        parts.get("body4").zRot = -partialTicks * z1 + (float) (Math.PI / 8) * 0.5F;
    }
case "vein" -> {
        float rotation1 = Mth.cos(ageInTicks * 0.1F + 2 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.05F * 1;
        float rotation2 = Mth.cos(ageInTicks * 0.15F + 2 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.05F * 1;
        float rotation3 = Mth.cos(ageInTicks * 0.125F + 2 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.05F * 1;
        float rotation4 = Mth.cos(ageInTicks * 0.13F + 2 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.05F * 1;
        float rotation5 = Mth.cos(ageInTicks * 0.14F + 2 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.05F * 1;
        float rotation6 = Mth.cos(ageInTicks * 0.12F + 2 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.05F * 1;
        float rotation7 = Mth.cos(ageInTicks * 0.135F + 2 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.05F * 1;

        parts.get("tail1").xRot = rotation1;
        parts.get("tail2").xRot = rotation2;
        parts.get("tail3").xRot = rotation3;
        parts.get("tail4").xRot = rotation4;
        parts.get("tail5").xRot = rotation5;
        parts.get("tail6").xRot = rotation6;
        parts.get("tail7").xRot = rotation7;

        parts.get("tail11").xRot = rotation7;
        parts.get("tail22").xRot = rotation6;
        parts.get("tail33").xRot = rotation5;
        parts.get("tail44").xRot = rotation4;
        parts.get("tail55").xRot = rotation3;
        parts.get("tail66").xRot = rotation2;
        parts.get("tail77").xRot = rotation1;

        parts.get("tailtop1").xRot = rotation1;
        parts.get("tailtop2").xRot = rotation2;
        parts.get("tailtop3").xRot = rotation3;
        parts.get("tailtop4").xRot = rotation4;

        parts.get("tailtop1").zRot = rotation1;
        parts.get("tailtop2").zRot = rotation2;
        parts.get("tailtop3").zRot = rotation3;
        parts.get("tailtop4").zRot = rotation4;

        parts.get("tailtop11").xRot = rotation1;
        parts.get("tailtop22").xRot = rotation2;
        parts.get("tailtop33").xRot = rotation3;
        parts.get("tailtop44").xRot = rotation4;

        parts.get("tailtop11").zRot = rotation1;
        parts.get("tailtop22").zRot = rotation2;
        parts.get("tailtop33").zRot = rotation3;
        parts.get("tailtop44").zRot = rotation4;

        parts.get("base1").zRot = rotation1;
        parts.get("base2").zRot = rotation2;
        parts.get("base3").xRot = rotation1;
        parts.get("base4").xRot = rotation2;

        parts.get("tailhead1").yRot = rotation1;
        parts.get("tailhead2").yRot = rotation2;
        parts.get("tailhead3").yRot = rotation1;
        parts.get("tailhead4").yRot = rotation2;
    }
case "tentacle" -> {
        parts.get("body3").y += (0.05F) * 16;
        parts.get("body4").y += (0.05F) * 16;
        parts.get("body1").xRot = Mth.cos(ageInTicks * 0.9F + 3 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.05F * (-1.5F + Math.abs(2));
        parts.get("body2").xRot = Mth.cos(ageInTicks * 0.9F + 3 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.05F * Math.abs(1);
        parts.get("body3").xRot = Mth.cos(ageInTicks * 0.9F + 3 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.05F * (2 + Math.abs(2));
        parts.get("body4").xRot = Mth.cos(ageInTicks * 0.9F + 3 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.05F * (4 + Math.abs(4));
    }
case "worm" -> {
        parts.get("body2").yRot = Mth.cos(ageInTicks * 0.9F + 2 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.05F * 1;
        parts.get("body2").x = Mth.sin(ageInTicks * 0.9F + 2 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.2F;
        parts.get("body3").yRot = Mth.cos(ageInTicks * 0.9F + 3 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.05F * (1 + Math.abs(3 - 2));
        parts.get("body3").x = Mth.sin(ageInTicks * 0.9F + 3 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.2F * Math.abs(3 - 2);
        parts.get("body4").yRot = Mth.cos(ageInTicks * 0.9F + 5 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.05F * (1 + Math.abs(5 - 2));
        parts.get("body4").x = Mth.sin(ageInTicks * 0.9F + 5 * 0.15F * (float)Math.PI) * (float)Math.PI * 0.2F * Math.abs(5 - 2);
    }
case "floater" -> {
        float partialTicks = entity.tickCount + ageInTicks;
        float y = 0.01F * (entity.getId() % 5) + 0.15F;
        float y1 = 0.01F * (entity.getId() % 5) + 0.25F;
        float y2 = 0.01F * (entity.getId() % 3) + 0.025F;
        parts.get("body1").yRot = partialTicks * y + (float) (Math.PI / 8) * 2;
        parts.get("body2").yRot = -partialTicks * y + (float) (Math.PI / 8) * 2;
        parts.get("body3").yRot = -partialTicks * y1 + (float) (Math.PI / 8) * 2;
        parts.get("body4").yRot = partialTicks * y1 + (float) (Math.PI / 8) * 2;
        parts.get("eye1").yRot = partialTicks * y2 + (float) (Math.PI / 8) * 2;
        parts.get("eye2").yRot = partialTicks * y2 + (float) (Math.PI / 8) * 2;
        parts.get("eye3").yRot = partialTicks * y2 + (float) (Math.PI / 8) * 2;
        parts.get("eye4").yRot = partialTicks * y2 + (float) (Math.PI / 8) * 2;
    }

 default -> {} }}
 @Override public void renderToBuffer(PoseStack pose,VertexConsumer consumer,int light,int overlay,int color){root.render(pose,consumer,light,overlay,color);}
 public static LayerDefinition layer(String kind){var mesh=new MeshDefinition();var root=mesh.getRoot();switch(kind){
case "purlonite" -> {
var body1=root.addOrReplaceChild("body1",CubeListBuilder.create().texOffs(96,16).addBox(-4F,-4F,-4F,8,8,8),PartPose.offsetAndRotation(0F, 16F, 0F,0F,0F,0F));
var body2=root.addOrReplaceChild("body2",CubeListBuilder.create().texOffs(64,32).addBox(-8F,-8F,-8F,16,16,16),PartPose.offsetAndRotation(0F, 16F, 0F,0F,0F,0F));
var eye1=root.addOrReplaceChild("eye1",CubeListBuilder.create().texOffs(0,32).addBox(-3F,-2F,0F,6,4,1),PartPose.offsetAndRotation(0F, 16F, -9F,0F,0F,0F));
var eye2=root.addOrReplaceChild("eye2",CubeListBuilder.create().texOffs(0,32).addBox(-3F,-2F,-1F,6,4,1),PartPose.offsetAndRotation(0F, 16F, 9F,0F,0F,0F));
var eye3=root.addOrReplaceChild("eye3",CubeListBuilder.create().texOffs(0,18).addBox(0F,-2F,-3F,1,4,6),PartPose.offsetAndRotation(-9F, 16F, 0F,0F,0F,0F));
var eye4=root.addOrReplaceChild("eye4",CubeListBuilder.create().texOffs(0,18).addBox(-1F,-2F,-3F,1,4,6),PartPose.offsetAndRotation(9F, 16F, 0F,0F,0F,0F));
var eye5=root.addOrReplaceChild("eye5",CubeListBuilder.create().texOffs(0,8).addBox(-3F,0F,-2F,6,1,4),PartPose.offsetAndRotation(0F, 7F, 0F,0F,0F,0F));
return LayerDefinition.create(mesh,128,64);}
case "cheese" -> {
var body1=root.addOrReplaceChild("body1",CubeListBuilder.create().texOffs(0,0).addBox(-8F,-8F,-8F,16,16,16,new CubeDeformation(0F)),PartPose.offsetAndRotation(0F, 16F, 0F,0F,0F,0F));
var body2=root.addOrReplaceChild("body2",CubeListBuilder.create().texOffs(0,0).addBox(-8F,-8F,-8F,16,16,16,new CubeDeformation(0F)),PartPose.offsetAndRotation(0F, 16F, 0F,0F,0F,0F));
var body3=root.addOrReplaceChild("body3",CubeListBuilder.create().texOffs(0,0).addBox(-8F,-8F,-8F,16,16,16,new CubeDeformation(0F)),PartPose.offsetAndRotation(0F, 16F, 0F,0F,0F,0F));
var body4=root.addOrReplaceChild("body4",CubeListBuilder.create().texOffs(0,0).addBox(-8F,-8F,-8F,16,16,16,new CubeDeformation(0F)),PartPose.offsetAndRotation(0F, 16F, 0F,0F,0F,0F));
var eye=root.addOrReplaceChild("eye",CubeListBuilder.create().texOffs(100,0).addBox(0F,0F,0F,10,6,1,new CubeDeformation(0F)),PartPose.offsetAndRotation(-5F, 13F, -9F,0F,0F,0F));
return LayerDefinition.create(mesh,128,64);}
case "vein" -> {
var base4=root.addOrReplaceChild("base4",CubeListBuilder.create().texOffs(100,22).addBox(-4.0F,0.0F,-6.0F,8,1,6,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, -1.0F, -3.0F,0.13962634015954636F, 0.0F, 0.0F));
var tailhead3=root.addOrReplaceChild("tailhead3",CubeListBuilder.create().texOffs(82,10).addBox(0.0F,-3.0F,0.0F,1,3,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(-2.0F, -2.4F, -1.5F,0.4886921905584123F, 2.0488420089161434F, 0.0F));
var tailtop2=root.addOrReplaceChild("tailtop2",CubeListBuilder.create().texOffs(74,7).addBox(0.0F,0.0F,0.0F,5,1,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(4.4F, -2.8F, 0.4F,0.0F, 0.0F, 0.3141592653589793F));
var tail5=root.addOrReplaceChild("tail5",CubeListBuilder.create().texOffs(110,30).addBox(0.0F,0.0F,0.0F,1,8,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(-2.2F, 0.0F, 3.9F,0F,0F,0F));
var tailtop3=root.addOrReplaceChild("tailtop3",CubeListBuilder.create().texOffs(74,0).addBox(0.0F,0.0F,-5.0F,1,1,5,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, -2.7F, -4.2F,0.3141592653589793F, 0.0F, 0.0F));
var tailhead4=root.addOrReplaceChild("tailhead4",CubeListBuilder.create().texOffs(82,10).addBox(0.0F,-3.0F,0.0F,1,3,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(-2.3F, -2.9F, 2.5F,-0.4886921905584123F, -0.6373942428283291F, 0.0F));
var tailtop33=tailtop3.addOrReplaceChild("tailtop33",CubeListBuilder.create().texOffs(60,0).addBox(0.0F,0.0F,-5.0F,1,1,5,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F,0F,0F,0F));
var tailtop22=tailtop2.addOrReplaceChild("tailtop22",CubeListBuilder.create().texOffs(60,7).addBox(0.0F,0.0F,0.0F,5,1,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(5.0F, 0.0F, 0.0F,0F,0F,0F));
var tail55=tail5.addOrReplaceChild("tail55",CubeListBuilder.create().texOffs(105,30).addBox(0.0F,0.0F,0.0F,1,5,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, 7.8F, 0.0F,0F,0F,0F));
var tail7=root.addOrReplaceChild("tail7",CubeListBuilder.create().texOffs(110,30).addBox(0.0F,0.0F,0.0F,1,8,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(-1.2F, 0.0F, -5.1F,0F,0F,0F));
var tailtop4=root.addOrReplaceChild("tailtop4",CubeListBuilder.create().texOffs(74,7).addBox(-5.0F,0.0F,0.0F,5,1,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(-4.6F, -2.8F, 0.0F,0.0F, 0.0F, -0.3141592653589793F));
var tailhead2=root.addOrReplaceChild("tailhead2",CubeListBuilder.create().texOffs(82,10).addBox(0.0F,-3.0F,0.0F,1,3,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(1.5F, -2.4F, -2.0F,0.3490658503988659F, 0.4886921905584123F, 0.0F));
var tail1=root.addOrReplaceChild("tail1",CubeListBuilder.create().texOffs(115,30).addBox(0.0F,0.0F,0.0F,1,7,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(1.9F, 0.0F, 3.3F,0F,0F,0F));
var tailbase=root.addOrReplaceChild("tailbase",CubeListBuilder.create().texOffs(120,30).addBox(-1.0F,0.0F,-1.0F,2,16,2,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F,0F,0F,0F));
var tail3=root.addOrReplaceChild("tail3",CubeListBuilder.create().texOffs(110,30).addBox(0.0F,0.0F,0.0F,1,8,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(-3.6F, 0.0F, 0.2F,0F,0F,0F));
var tail4=root.addOrReplaceChild("tail4",CubeListBuilder.create().texOffs(115,30).addBox(0.0F,0.0F,0.0F,1,7,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(-2.1F, 0.0F, -2.9F,0F,0F,0F));
var base=root.addOrReplaceChild("base",CubeListBuilder.create().texOffs(88,0).addBox(-5.0F,-3.0F,-5.0F,10,3,10,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F,0F,0F,0F));
var tailhead1=root.addOrReplaceChild("tailhead1",CubeListBuilder.create().texOffs(82,10).addBox(0.0F,-3.0F,0.0F,1,3,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(2.0F, -2.4F, 1.9F,-0.3490658503988659F, 0.4886921905584123F, 0.0F));
var tail11=tail1.addOrReplaceChild("tail11",CubeListBuilder.create().texOffs(105,30).addBox(0.0F,0.0F,0.0F,1,5,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, 6.7F, 0.0F,0F,0F,0F));
var tail44=tail4.addOrReplaceChild("tail44",CubeListBuilder.create().texOffs(100,30).addBox(0.0F,0.0F,0.0F,1,6,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, 6.8F, 0.0F,0F,0F,0F));
var base1=root.addOrReplaceChild("base1",CubeListBuilder.create().texOffs(100,13).addBox(0.0F,0.0F,-4.0F,6,1,8,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(3.0F, -1.0F, 0.0F,0.0F, 0.0F, 0.13962634015954636F));
var base2=root.addOrReplaceChild("base2",CubeListBuilder.create().texOffs(100,13).addBox(-5.0F,0.0F,-4.0F,6,1,8,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(-4.0F, -1.0F, 0.0F,0.0F, 0.0F, -0.13962634015954636F));
var tail2=root.addOrReplaceChild("tail2",CubeListBuilder.create().texOffs(110,30).addBox(0.0F,0.0F,0.0F,1,8,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(1.8F, 0.0F, -3.4F,0F,0F,0F));
var base3=root.addOrReplaceChild("base3",CubeListBuilder.create().texOffs(100,22).addBox(-4.0F,0.0F,0.0F,8,1,6,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, -1.0F, 3.0F,-0.13962634015954636F, 0.0F, 0.0F));
var tailtop1=root.addOrReplaceChild("tailtop1",CubeListBuilder.create().texOffs(74,0).addBox(0.0F,0.0F,0.0F,1,1,5,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, -2.7F, 3.7F,-0.3141592653589793F, 0.0F, 0.0F));
var tail6=root.addOrReplaceChild("tail6",CubeListBuilder.create().texOffs(110,30).addBox(0.0F,0.0F,0.0F,1,8,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(2.8F, 0.0F, 0.8F,0F,0F,0F));
var tailtop44=tailtop4.addOrReplaceChild("tailtop44",CubeListBuilder.create().texOffs(60,70).addBox(-5.0F,0.0F,0.0F,5,1,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(-4.9F, 0.0F, 0.0F,0F,0F,0F));
var tail66=tail6.addOrReplaceChild("tail66",CubeListBuilder.create().texOffs(100,30).addBox(0.0F,0.0F,0.0F,1,6,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, 7.7F, 0.0F,0F,0F,0F));
var tail22=tail2.addOrReplaceChild("tail22",CubeListBuilder.create().texOffs(100,30).addBox(0.0F,0.0F,0.1F,1,6,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, 7.7F, 0.0F,0F,0F,0F));
var tail33=tail3.addOrReplaceChild("tail33",CubeListBuilder.create().texOffs(100,30).addBox(0.0F,0.0F,0.0F,1,6,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, 7.9F, 0.0F,0F,0F,0F));
var tail77=tail7.addOrReplaceChild("tail77",CubeListBuilder.create().texOffs(105,30).addBox(0.0F,0.0F,0.0F,1,5,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, 7.8F, 0.0F,0F,0F,0F));
var tailtop11=tailtop1.addOrReplaceChild("tailtop11",CubeListBuilder.create().texOffs(60,0).addBox(0.0F,0.0F,0.0F,1,1,5,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, 0.0F, 4.9F,0F,0F,0F));
return LayerDefinition.create(mesh,128,64);}
case "tentacle" -> {
var body1=root.addOrReplaceChild("body1",CubeListBuilder.create().texOffs(96,0).addBox(-4.0F,-16.0F,-4.0F,8,16,8,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F,0F,0F,0F));
var eye3=body1.addOrReplaceChild("eye3",CubeListBuilder.create().texOffs(0,20).addBox(-2.0F,-1.5F,-1.0F,4,3,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, -8.0F, -4.0F,0F,0F,0F));
var eye4=body1.addOrReplaceChild("eye4",CubeListBuilder.create().texOffs(0,20).addBox(-2.0F,-1.5F,0.0F,4,3,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, -8.0F, 4.0F,0F,0F,0F));
var body2=body1.addOrReplaceChild("body2",CubeListBuilder.create().texOffs(104,24).addBox(-3.0F,-8.0F,-3.0F,6,8,6,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, -16.0F, 0.0F,0F,0F,0F));
var eye5=body2.addOrReplaceChild("eye5",CubeListBuilder.create().texOffs(0,30).addBox(-1.5F,-1.0F,0.0F,3,2,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, -4.0F, 3.0F,0F,0F,0F));
var eye2=body1.addOrReplaceChild("eye2",CubeListBuilder.create().texOffs(0,12).addBox(0.0F,-1.5F,-2.0F,1,3,4,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(4.0F, -8.0F, 0.0F,0F,0F,0F));
var eye1=body1.addOrReplaceChild("eye1",CubeListBuilder.create().texOffs(0,12).addBox(-1.0F,-1.5F,-2.0F,1,3,4,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(-4.0F, -8.0F, 0.0F,0F,0F,0F));
var eye7=body2.addOrReplaceChild("eye7",CubeListBuilder.create().texOffs(0,35).addBox(-1.0F,-1.0F,-1.5F,1,2,3,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(-3.0F, -4.0F, 0.0F,0F,0F,0F));
var body3=body2.addOrReplaceChild("body3",CubeListBuilder.create().texOffs(112,38).addBox(-2.0F,-6.0F,-2.0F,4,6,4,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F,0F,0F,0F));
var body4=body3.addOrReplaceChild("body4",CubeListBuilder.create().texOffs(120,48).addBox(-1.0F,-4.0F,-1.0F,2,4,2,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F,0F,0F,0F));
var eye8=body2.addOrReplaceChild("eye8",CubeListBuilder.create().texOffs(0,35).addBox(0.0F,-1.0F,-1.5F,1,2,3,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(3.0F, -4.0F, 0.0F,0F,0F,0F));
var eye6=body2.addOrReplaceChild("eye6",CubeListBuilder.create().texOffs(0,30).addBox(-1.5F,-1.0F,-1.0F,3,2,1,new CubeDeformation(0.0F)),PartPose.offsetAndRotation(0.0F, -4.0F, -3.0F,0F,0F,0F));
return LayerDefinition.create(mesh,128,64);}
case "worm" -> {
var body1=root.addOrReplaceChild("body1",CubeListBuilder.create().texOffs(40,0).addBox(-3F,-3F,-6F,6,6,6),PartPose.offsetAndRotation(0F, 21F, -2F,0F,0F,0F));
var body2=root.addOrReplaceChild("body2",CubeListBuilder.create().texOffs(46,12).addBox(-2F,-2F,0F,4,4,5),PartPose.offsetAndRotation(0F, 22F, -2F,0F,0F,0F));
var body3=root.addOrReplaceChild("body3",CubeListBuilder.create().texOffs(48,21).addBox(-1.5F,-1F,0F,3,3,5),PartPose.offsetAndRotation(0F, 22F, 3F,0F,0F,0F));
var body4=root.addOrReplaceChild("body4",CubeListBuilder.create().texOffs(0,27).addBox(-1F,-1F,0F,2,2,3),PartPose.offsetAndRotation(0F, 23F, 8F,0F,0F,0F));
var tentacle1=root.addOrReplaceChild("tentacle1",CubeListBuilder.create().texOffs(0,0).addBox(-0.5F,-3F,-0.5F,1,3,1),PartPose.offsetAndRotation(1.5F, 18.5F, -6F,-0.418879F, 0F, 0F));
var tentacle2=root.addOrReplaceChild("tentacle2",CubeListBuilder.create().texOffs(0,0).addBox(-0.5F,-3F,-0.5F,1,3,1),PartPose.offsetAndRotation(-1.5F, 18.5F, -6F,-0.418879F, 0F, 0F));
return LayerDefinition.create(mesh,64,32);}
case "floater" -> {
var body1=root.addOrReplaceChild("body1",CubeListBuilder.create().texOffs(0,48).addBox(-6F,-2F,-6F,12,4,12),PartPose.offsetAndRotation(0F, 0F, 0F,0F,0F,0F));
var body2=root.addOrReplaceChild("body2",CubeListBuilder.create().texOffs(0,32).addBox(-6F,-2F,-6F,12,4,12),PartPose.offsetAndRotation(0F, 16F, 0F,0F,0F,0F));
var body3=root.addOrReplaceChild("body3",CubeListBuilder.create().texOffs(0,0).addBox(-4F,-1F,-4F,8,2,8),PartPose.offsetAndRotation(0F, 3F, 0F,0F,0F,0F));
var body4=root.addOrReplaceChild("body4",CubeListBuilder.create().texOffs(0,0).addBox(-4F,-1F,-4F,8,2,8),PartPose.offsetAndRotation(0F, 13F, 0F,0F,0F,0F));
var eye1=root.addOrReplaceChild("eye1",CubeListBuilder.create().texOffs(0,16).addBox(-2.5F,-1.5F,-7F,5,3,1),PartPose.offsetAndRotation(0F, 7.5F, 0F,0F,0F,0F));
var eye2=root.addOrReplaceChild("eye2",CubeListBuilder.create().texOffs(0,16).addBox(-2.5F,-1.5F,6F,5,3,1),PartPose.offsetAndRotation(0F, 7.5F, 0F,0F,0F,0F));
var eye3=root.addOrReplaceChild("eye3",CubeListBuilder.create().texOffs(0,24).addBox(-7F,-1.5F,-2.5F,1,3,5),PartPose.offsetAndRotation(0F, 7.5F, 0F,0F,0F,0F));
var eye4=root.addOrReplaceChild("eye4",CubeListBuilder.create().texOffs(0,24).addBox(6F,-1.5F,-2.5F,1,3,5),PartPose.offsetAndRotation(0F, 7.5F, 0F,0F,0F,0F));
return LayerDefinition.create(mesh,64,64);}
default->throw new IllegalArgumentException(kind);}}
}
