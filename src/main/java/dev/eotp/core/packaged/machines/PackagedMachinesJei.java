package dev.eotp.core.packaged.machines;
import dev.eotp.core.EOTPCore;
import mezz.jei.api.*;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.resources.ResourceLocation;
@JeiPlugin
public final class PackagedMachinesJei implements IModPlugin {
    public ResourceLocation getPluginUid(){return EOTPCore.id("packaged_machines_jei");}
    public void registerRecipeCatalysts(IRecipeCatalystRegistration r){
        r.addRecipeCatalyst(item(MachineKind.DIVINE),divinerpg.compat.jei.category.InfusionTableCategory.RECIPE_TYPE);
        r.addRecipeCatalyst(item(MachineKind.SCROLL),io.redspace.ironsspellbooks.jei.ScrollForgeRecipeCategory.SCROLL_FORGE_RECIPE_RECIPE_TYPE);
        r.addRecipeCatalyst(item(MachineKind.FUSION),com.github.L_Ender.cataclysm.jei.LEnderCataclysmJEIPlugin.WEAPON_FUSION);
        r.addRecipeCatalyst(item(MachineKind.SHAKER),com.github.ysbbbbbb.kaleidoscopetavern.compat.jei.category.ShakerRecipeCategory.TYPE);
        r.addRecipeCatalyst(item(MachineKind.POUND),com.gunmu.northeast_china_delight.compat.jei.NortheastJeiPlugin.POUND_TYPE);
        r.addRecipeCatalyst(item(MachineKind.GRILL),com.gunmu.northeast_china_delight.compat.jei.NortheastJeiPlugin.GRILL_TYPE);
        r.addRecipeCatalyst(item(MachineKind.ROCKET),com.st0x0ef.stellaris.common.compats.jei.RocketStationCategory.RECIPE);
    }
    private net.minecraft.world.item.ItemStack item(MachineKind kind){return PackagedMachinesContent.entries.get(kind).item().toStack();}
}
