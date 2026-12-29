package dev.eotp.core.compat.reconstruction;

import de.ellpeck.actuallyadditions.mod.jei.JEIActuallyAdditionsPlugin;
import dev.eotp.core.EOTPCore;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

@JeiPlugin
public final class ReconstructionChamberJei implements IModPlugin {
    private static IJeiRuntime runtime;

    @Override public ResourceLocation getPluginUid() { return EOTPCore.id("reconstruction_chamber"); }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (ModList.get().isLoaded("actuallyadditions"))
            registration.addRecipeCatalyst(ReconstructionChamber.ITEM.toStack(), JEIActuallyAdditionsPlugin.LASER);
    }

    @Override public void onRuntimeAvailable(IJeiRuntime value) { runtime = value; }
    @Override public void onRuntimeUnavailable() { runtime = null; }

    /** Called only by the LDLib2 client button. The AA category owns the recipe rows. */
    public static void show() {
        if (runtime != null && ModList.get().isLoaded("actuallyadditions"))
            runtime.getRecipesGui().showTypes(List.of(JEIActuallyAdditionsPlugin.LASER));
    }
}
