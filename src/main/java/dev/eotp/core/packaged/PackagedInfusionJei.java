package dev.eotp.core.packaged;
import dev.eotp.core.EOTPCore;
import mezz.jei.api.*;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.resources.ResourceLocation;
import net.tslat.aoa3.integration.jei.recipe.infusion.InfusionRecipeCategory;
@JeiPlugin
public final class PackagedInfusionJei implements IModPlugin {
    public ResourceLocation getPluginUid(){return EOTPCore.id("packaged_infusion_jei");}
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration){registration.addRecipeCatalyst(PackagedInfusionContent.ITEM.toStack(),InfusionRecipeCategory.RECIPE_TYPE);}
}
