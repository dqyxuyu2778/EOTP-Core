package dev.eotp.core.compat.laserio.mixin;

import hellfirepvp.astralsorcery.common.lumen.Lumen;
import hellfirepvp.astralsorcery.common.lumen.capability.LumenStackList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Narrow, opt-in access for LaserIO only. No injection into the upstream transfer methods. */
@Pseudo
@Mixin(targets = "hellfirepvp.astralsorcery.common.lumen.capability.LumenHandlerView", remap = false)
public interface LumenContentsAccessor {
    @Accessor("contents") LumenStackList eotp$laserContents();
    @Invoker("onContentChanged") void eotp$laserChanged(Lumen lumen);
}
