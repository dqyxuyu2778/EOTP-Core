package dev.eotp.core.integration.solarjar;

import com.aetherteam.aether.entity.AetherEntityTypes;
import com.hollingsworth.arsnouveau.common.block.tile.MobJarTile;
import com.hollingsworth.arsnouveau.common.items.data.MobJarData;
import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import net.createmod.catnip.gui.element.GuiGameElement;
import dev.eotp.core.EOTPCore;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

@JeiPlugin
public final class SolarJarJei implements IModPlugin {
    private static final RecipeType<RecipeHolder<SolarJarRecipe>> TYPE =
            RecipeType.createRecipeHolderType(EOTPCore.id("solar_jar_conversion"));
    public ResourceLocation getPluginUid(){ return EOTPCore.id("solar_jar_jei"); }
    private static boolean enabled(){
        return ModList.get().isLoaded("aether") && ModList.get().isLoaded("ars_nouveau") && ModList.get().isLoaded("create");
    }
    public void registerCategories(IRecipeCategoryRegistration r){
        if(enabled()) r.addRecipeCategories(new Page(r.getJeiHelpers().getGuiHelper()));
    }
    public void registerRecipes(IRecipeRegistration r){
        var level=Minecraft.getInstance().level;
        if(enabled() && level!=null) {
            var order=List.of("solar_jar/iron_ore","solar_jar/copper_ore","solar_jar/gold_ore");
            r.addRecipes(TYPE,level.getRecipeManager().getAllRecipesFor(SolarJarRecipe.TYPE.get()).stream()
                .sorted(Comparator.<RecipeHolder<SolarJarRecipe>>comparingInt(h -> {
                    int i=order.indexOf(h.id().getPath()); return i<0?order.size():i;
                }).thenComparing(RecipeHolder::id)).toList());
        }
    }

    private static final class Page implements IRecipeCategory<RecipeHolder<SolarJarRecipe>> {
        private final ItemStack filled=new ItemStack(BlockRegistry.MOB_JAR.get());
        private final IDrawable icon;
        private final mezz.jei.api.gui.ITickTimer timer;
        private Level source;
        private MobJarTile jar;
        Page(IGuiHelper gui){
            var tag=new CompoundTag();
            tag.putString("id","aether:fire_crystal");
            filled.set(DataComponentRegistry.MOB_JAR.get(),new MobJarData(Optional.of(tag),Optional.empty()));
            icon=gui.createDrawableItemStack(filled);
            timer=gui.createTickTimer(80,79,false);
        }
        public RecipeType<RecipeHolder<SolarJarRecipe>> getRecipeType(){ return TYPE; }
        public Component getTitle(){ return Component.translatable("jei.eotp_core.solar_jar_conversion"); }
        public IDrawable getIcon(){ return icon; }
        public int getWidth(){ return 166; }
        public int getHeight(){ return 63; }
        public boolean needsRecipeBorder(){ return false; }
        public ResourceLocation getRegistryName(RecipeHolder<SolarJarRecipe> h){return h.id();}
        public void setRecipe(IRecipeLayoutBuilder b,RecipeHolder<SolarJarRecipe> h,IFocusGroup focus){
            b.addSlot(RecipeIngredientRole.CATALYST,17,44).setBackground(CreateRecipeCategory.getRenderedSlot(),-1,-1).addItemStack(filled);
            b.addSlot(RecipeIngredientRole.INPUT,46,44).setBackground(CreateRecipeCategory.getRenderedSlot(),-1,-1).addItemStack(new ItemStack(h.value().input()));
            b.addSlot(RecipeIngredientRole.OUTPUT,139,44).setBackground(CreateRecipeCategory.getRenderedSlot(),-1,-1).addItemStack(new ItemStack(h.value().result()));
        }
        public void draw(RecipeHolder<SolarJarRecipe> holder,IRecipeSlotsView slots,GuiGraphics g,double mx,double my){
            g.blit(ResourceLocation.fromNamespaceAndPath(EOTPCore.MOD_ID,"textures/gui/solar_jar/frame.png"),
                    0,0,0,0,166,63,166,63);
            g.fill(36,50,42,52,0xfffafafa); g.fill(38,48,40,54,0xfffafafa);
            AllGuiTextures.JEI_LONG_ARROW.render(g,65,47);
            var mc=Minecraft.getInstance();
            if(mc.level==null)return;
            if(source!=mc.level){
                source=mc.level;
                var world=new PonderLevel(BlockPos.ZERO,source);
                jar=new MobJarTile(BlockPos.ZERO,BlockRegistry.MOB_JAR.get().defaultBlockState());
                jar.setLevel(world);
                jar.setEntityData(AetherEntityTypes.FIRE_CRYSTAL.get().create(world));
            }
            int t=timer.getValue();
            var state=(t<42?holder.value().input():holder.value().result()).defaultBlockState();
            g.flush();
            var ps=g.pose(); ps.pushPose();
            try {
                ps.translate(83,31,110);
                ps.mulPose(Axis.XP.rotationDegrees(-15.5f));
                ps.mulPose(Axis.YP.rotationDegrees(-22.5f));
                // Let Catnip invert the GUI Y axis and set its two lights for both the blocks and the live jar.
                // A full-bright lightmap by itself still leaves the top faces dark under item lighting.
                for (int i = 0; i < SURROUND.length; i += 2) {
                    GuiGameElement.of(state).atLocal(SURROUND[i] - .5, 0, SURROUND[i + 1] - .5)
                            .scale(19.5).lighting(AnimatedKinetics.DEFAULT_LIGHTING).render(g);
                }
                GuiGameElement.of(jar).atLocal(-.5, 0, -.5)
                        .scale(19.5).lighting(AnimatedKinetics.DEFAULT_LIGHTING).render(g);
                g.flush();
            } finally {ps.popPose();}
        }
        private static final int[] SURROUND = {-1, -1, 1, -1, -1, 1};
    }
}
