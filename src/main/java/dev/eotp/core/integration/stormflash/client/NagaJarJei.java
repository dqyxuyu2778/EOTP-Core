package dev.eotp.core.integration.stormflash.client;

import com.hollingsworth.arsnouveau.common.items.data.MobJarData;
import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import dev.eotp.core.EOTPCore;
import java.util.List;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import twilightforest.init.TFItems;

@JeiPlugin
public final class NagaJarJei implements IModPlugin {
    @Override public ResourceLocation getPluginUid() { return EOTPCore.id("naga_jar"); }

    @Override public void registerRecipes(IRecipeRegistration registration) {
        var data = new CompoundTag();
        data.putString("id", "twilightforest:naga");
        var jar = new ItemStack(BlockRegistry.MOB_JAR.get());
        jar.set(DataComponentRegistry.MOB_JAR.get(), new MobJarData(Optional.of(data), Optional.empty()));
        registration.addItemStackInfo(List.of(jar, new ItemStack(TFItems.NAGA_SCALE.get())),
                Component.translatable("jei.eotp_core.naga_jar.shear"));
    }
}
