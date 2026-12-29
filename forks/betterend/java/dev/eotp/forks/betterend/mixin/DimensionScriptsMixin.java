package dev.eotp.forks.betterend.mixin;

import dev.eotp.core.dimension.ForkContent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.latvian.mods.kubejs.script.ScriptManager;
import net.neoforged.fml.ModList;

@Mixin(value=ScriptManager.class, remap=false)
public abstract class DimensionScriptsMixin {
    @Inject(method="loadFromDirectory", at=@At("RETURN"))
    private void eotp$readDimensionScripts(CallbackInfo ci) {
        ScriptManager manager=(ScriptManager)(Object)this;
        for(String mod:ForkContent.MODS) {
            var file=ModList.get().getModFileById(mod).getFile();
            String dir=manager.scriptType.name+"_scripts";
            var root=file.findResource("fork_scripts",mod+"_"+dir);
            if (java.nio.file.Files.isDirectory(root)) manager.loadPackFromDirectory(root,mod+"_"+dir,false);
        }
    }
}
