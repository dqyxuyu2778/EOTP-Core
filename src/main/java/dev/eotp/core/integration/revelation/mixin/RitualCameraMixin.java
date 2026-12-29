package dev.eotp.core.integration.revelation.mixin;

import dev.eotp.core.integration.revelation.LiveRitual;
import dev.eotp.core.integration.voidschool.RuneTwinFraming;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class RitualCameraMixin {
    @Shadow protected abstract void setPosition(Vec3 pos);
    @Shadow protected abstract void setRotation(float yaw,float pitch,float roll);
    @Shadow private boolean detached;
    @Inject(method="setup",at=@At("RETURN"))
    private void revelationCamera(BlockGetter level, Entity viewed, boolean thirdPerson, boolean mirror, float partial, CallbackInfo ci){
        var shot=LiveRitual.camera(partial);
        if(shot==null)shot=dev.eotp.core.integration.voidschool.client.StarfallClient.camera(viewed,partial);
        if(shot==null)shot=RuneTwinFraming.camera(viewed,partial);
        if(shot==null)return;
        detached=true;
        setPosition(shot.eye());
        setRotation(shot.yaw(),shot.pitch(),shot.roll());
    }
}
