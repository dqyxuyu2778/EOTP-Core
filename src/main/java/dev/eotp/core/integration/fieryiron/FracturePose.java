package dev.eotp.core.integration.fieryiron;

import com.github.L_Ender.cataclysm.client.model.entity.Ignis_Model;
import com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.Ignis_Entity;
import com.github.L_Ender.lionfishapi.client.model.tools.AdvancedModelBox;
import net.minecraft.util.Mth;

final class FracturePose extends Ignis_Model {
    private final AdvancedModelBox[] joints;
    private final AdvancedModelBox[] attackParts=new AdvancedModelBox[OdachiMotion.BONES.length];
    FracturePose() {
        String[] names={"root","upperbody","head","right_arm_joint","right_hand","left_arm_joint","left_hand","sword"};
        joints=new AdvancedModelBox[names.length];
        try {
            for(int i=0;i<attackParts.length;i++){
                var f=Ignis_Model.class.getDeclaredField(OdachiMotion.BONES[i]);f.setAccessible(true);
                attackParts[i]=(AdvancedModelBox)f.get(this);
            }
            for(int i=0;i<names.length;i++) {
                var field=Ignis_Model.class.getDeclaredField(names[i]);
                field.setAccessible(true);
                joints[i]=(AdvancedModelBox)field.get(this);
            }
        } catch(ReflectiveOperationException e) {
            throw new IllegalStateException("Ignis skeleton does not match the barrage animation",e);
        }
    }

    AdvancedModelBox swordMount() {
        return joints[joints.length - 1];
    }

    @Override
    public void setupAnim(Ignis_Entity ignis,float swing,float amount,float time,float yaw,float pitch) {
        super.setupAnim(ignis,swing,amount,time,yaw,pitch);
        if(!(ignis instanceof FieryIronIgnis boss)) return;
        var move=boss.odachiMove();
        float partial=Mth.clamp(time-boss.tickCount,0,1);
        float t;
        if(move==null){
            t=boss.barrageAge(partial);
            if(t<0||t>=ArenaBarrage.DURATION)return;
            move=OdachiMotion.FINALE;
        }else t=boss.odachiAge(partial);
        resetToDefaultPose();
        for(int i=0;i<attackParts.length;i++){
            int k=i*6;var part=attackParts[i];
            part.setPos(move.sample(t,k,false),move.sample(t,k+1,false),move.sample(t,k+2,false));
            part.rotateAngleX=move.sample(t,k+3,true);
            part.rotateAngleY=move.sample(t,k+4,true);
            part.rotateAngleZ=move.sample(t,k+5,true);
        }
    }
}
