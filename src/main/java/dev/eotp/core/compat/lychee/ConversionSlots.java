package dev.eotp.core.compat.lychee;

import java.util.List;
import java.util.function.Supplier;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

/** The world targets already have Lychee's invisible input/output index. Give them typed
 * visible slots without counting them twice as ingredients or turning buckets into inputs. */
record ConversionSlots(IRecipeLayoutBuilder layout, IDrawable frame) {
    private IRecipeSlotBuilder slot(RecipeIngredientRole role, int x, int y) {
        return layout.addSlot(role, x - 8, y - 8).setBackground(frame, -1, -1).setHoverPadding(1, 1, 1, 1);
    }

    static boolean displayable(BlockState state) {
        return state.getBlock() instanceof LiquidBlock
                ? !state.getBlock().defaultBlockState().getFluidState().isEmpty()
                : state.getBlock().asItem() != Items.AIR;
    }

    void trigger(ItemStack tnt, int x) {
        slot(RecipeIngredientRole.CATALYST, x, 26).addItemStack(tnt);
    }

    void target(BlockState state, boolean multiple, Supplier<List<Component>> tooltip) {
        world(state, 20, multiple ? 58 : 50, tooltip);
    }

    void results(BlockState replacement, ItemStack drop, ItemStack returned) {
        if (replacement != null && !replacement.isAir()) {
            world(replacement, returned.isEmpty() ? 151 : 140, 38, null);
        } else {
            slot(RecipeIngredientRole.OUTPUT, 151, 38).addItemStack(drop.copy());
        }
        if (!returned.isEmpty()) slot(RecipeIngredientRole.OUTPUT, 159, 38).addItemStack(returned.copy());
    }

    private void world(BlockState state, int x, int y, Supplier<List<Component>> tooltip) {
        var slot = slot(RecipeIngredientRole.RENDER_ONLY, x, y);
        if (!(state.getBlock() instanceof LiquidBlock)) {
            slot.addItemStack(state.getBlock().asItem().getDefaultInstance());
            return;
        }
        // A flowing state can have a distinct unregistered JEI focus. Use the source like Lychee.
        var fluid = state.getBlock().defaultBlockState().getFluidState().getType();
        slot.addFluidStack(fluid, FluidType.BUCKET_VOLUME);
        if (tooltip == null || fluid.getBucket() == Items.AIR) {
            slot.setFluidRenderer(FluidType.BUCKET_VOLUME, false, 16, 16);
        } else {
            slot.setCustomRenderer(NeoForgeTypes.FLUID_STACK, new Bucket(fluid.getBucket().getDefaultInstance(), tooltip));
        }
    }

    /** Preserve the old input icon and state tooltip. JEI owns focus, hit testing and hover. */
    private record Bucket(ItemStack icon, Supplier<List<Component>> lines) implements IIngredientRenderer<FluidStack> {
        @Override public void render(GuiGraphics graphics, FluidStack ingredient) {
            graphics.renderItem(icon, 0, 0);
        }

        @Override public List<Component> getTooltip(FluidStack ingredient, TooltipFlag flag) {
            return lines.get();
        }
    }
}
