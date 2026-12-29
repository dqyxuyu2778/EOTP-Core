package dev.eotp.core.compat.aurora.client;

import appeng.api.stacks.GenericStack;
import com.hollingsworth.arsnouveau.client.jei.EnchantingApparatusRecipeCategory;
import com.hollingsworth.arsnouveau.client.jei.MultiInputCategory;
import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.aurora.*;
import dev.eotp.core.compat.aurora.SourceEnchantingRecipe.Dose;
import mezz.jei.api.*;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.phys.Vec2;

@JeiPlugin
public final class SourceEnchantingJei implements IModPlugin {
    private static final RecipeType<RecipeHolder<SourceEnchantingRecipe>> TYPE=
            RecipeType.createRecipeHolderType(EOTPCore.id(SourceEnchantingRecipe.ID));
    @Override public ResourceLocation getPluginUid() { return EOTPCore.id("source_enchanting_jei"); }
    @Override public void registerCategories(IRecipeCategoryRegistration r) {
        r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper()));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r) {
        r.addRecipeCatalyst(new ItemStack(SourceEnchanting.CENTER.get()),TYPE);
        r.addRecipeCatalyst(new ItemStack(SourceEnchanting.STAND.get()),TYPE);
        r.addRecipeCatalyst(new ItemStack(BlockRegistry.ARCANE_CORE_BLOCK.get()),TYPE);
    }
    @Override public void registerRecipes(IRecipeRegistration r) {
        var level=Minecraft.getInstance().level;
        if (level!=null) r.addRecipes(TYPE,level.getRecipeManager().getAllRecipesFor(SourceEnchantingRecipe.TYPE.get()));
    }

    private static final class Category implements IRecipeCategory<RecipeHolder<SourceEnchantingRecipe>> {
        private final IDrawable background,icon;
        private Category(IGuiHelper gui) {
            background=new EnchantingApparatusRecipeCategory<>(gui).getBackground();
            icon=gui.createDrawableItemStack(new ItemStack(SourceEnchanting.CENTER.get()));
        }
        @Override public RecipeType<RecipeHolder<SourceEnchantingRecipe>> getRecipeType() { return TYPE; }
        @Override public Component getTitle(){return SourceEnchanting.CENTER.get().getName();}
        @Override public IDrawable getIcon() { return icon; }
        @Override public IDrawable getBackground() { return background; }
        @Override public int getWidth() { return background.getWidth(); }
        @Override public int getHeight() { return background.getHeight(); }
        @Override public ResourceLocation getRegistryName(RecipeHolder<SourceEnchantingRecipe> r) { return r.id(); }

        private static void slot(IRecipeLayoutBuilder b,Dose dose,int x,int y,boolean output) {
            var stack=GenericStack.wrapInItemStack(AuroraKeys.key(dose.special()),dose.amount());
            var slot=output ? b.addOutputSlot(x,y) : b.addInputSlot(x,y);
            slot.setCustomRenderer(VanillaTypes.ITEM_STACK,SourcelinkJei.SourceIcon.INSTANCE).addItemStack(stack);
        }
        @Override public void setRecipe(IRecipeLayoutBuilder b, RecipeHolder<SourceEnchantingRecipe> holder, IFocusGroup f) {
            var r=holder.value();
            slot(b,r.center(),48,45,false);
            Vec2 p=new Vec2(48,13), origin=new Vec2(48,45);
            double angle=360D/r.pedestals().size();
            for (var dose:r.pedestals()) {
                slot(b,dose,(int)p.x,(int)p.y,false);
                p=MultiInputCategory.rotatePointAbout(p,origin,angle);
            }
            slot(b,r.result(),86,10,true);
        }
    }
}
