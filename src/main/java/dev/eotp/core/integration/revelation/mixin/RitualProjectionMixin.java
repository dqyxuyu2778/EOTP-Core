package dev.eotp.core.integration.revelation.mixin;

import dev.eotp.core.integration.revelation.LiveRitual;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(GameRenderer.class)
abstract class RitualProjectionMixin {
    @Shadow public abstract float getDepthFar();

    // renderLevel passes the same matrix to resetProjectionMatrix, LevelRenderer
    // and AFTER_LEVEL. Editing that instance keeps the sky and solids in lockstep.
    @ModifyArg(method="renderLevel",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/GameRenderer;resetProjectionMatrix(Lorg/joml/Matrix4f;)V"),index=0)
    private Matrix4f revelationLens(Matrix4f projection){
        var mc=Minecraft.getInstance();
        float fov=LiveRitual.directorFov(mc.getTimer().getGameTimeDeltaPartialTick(false));
        if(fov<=0)return projection;
        var window=mc.getWindow();
        return projection.setPerspective((float)Math.toRadians(fov),(float)window.getWidth()/window.getHeight(),.05f,getDepthFar());
    }
}
