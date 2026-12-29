package dev.eotp.core.compat.dimensionrules;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Queue;

/**
 * stopServer ticks each dimension with an unlimited deadline. A chunk whose
 * save future completed before its generation references were released can
 * immediately append its own unload callback again. Give other dimensions
 * and the server task loop a turn before trying that callback again.
 */
@Mixin(ChunkMap.class)
abstract class ShutdownUnloadsMixin {
    @Shadow @Final ServerLevel level;

    // Use the count vanilla already takes after processing toDrop. Local to
    // this invocation, so a nested tick cannot overwrite the outer budget.
    @ModifyExpressionValue(method = "processUnloads", at = @At(value = "INVOKE",
            target = "Ljava/util/Queue;size()I"))
    private int eotp$initialUnloads(int size, @Share("closingPass") LocalIntRef remaining) {
        remaining.set(level.getServer().isStopped() ? size : -1);
        return size;
    }

    @WrapOperation(method = "processUnloads", at = @At(value = "INVOKE",
            target = "Ljava/util/Queue;poll()Ljava/lang/Object;"))
    private Object eotp$pollUnload(Queue<?> queue, Operation<Object> poll,
                                  @Share("closingPass") LocalIntRef remaining) {
        int count = remaining.get();
        // No poll at zero. The remaining work stays queued for hasWork()
        // and the next pass of stopServer, including the original saves.
        if (count == 0) return null;
        if (count > 0) remaining.set(count - 1);
        return poll.call(queue);
    }
}
