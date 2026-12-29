package dev.eotp.core.compat.aurora.ae;
import gripe._90.arseng.me.key.SourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(value=SourceKey.class,remap=false)
public interface SourceKeyFactory {
    @Invoker("<init>") static SourceKey eotp$newKey() { throw new AssertionError(); }
}
