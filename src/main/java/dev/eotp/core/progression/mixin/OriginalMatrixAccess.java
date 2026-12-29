package dev.eotp.core.progression.mixin;

import com.leclowndu93150.thaumaturge.content.infusion.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Use the installed matrix's calculations. No injection into its recipes or ticker. */
@Mixin(value = BlockEntityInfusionMatrix.class, remap = false)
public interface OriginalMatrixAccess {
    @Invoker("createCraftJob")
    static InfusionCraftJob eotp$makeJob(InfusionJobRecipe recipe, InfusionInput input,
                                        MatrixEnvironment environment, Player player, ServerLevel level) {
        throw new AssertionError();
    }

    @Invoker("preserveCatalystDamage")
    static ItemStack eotp$keepWear(ItemStack result, ItemStack catalyst) {
        throw new AssertionError();
    }

    @Invoker("researchName")
    static Component eotp$researchName(ServerLevel level, ResourceLocation key) {
        throw new AssertionError();
    }
}
