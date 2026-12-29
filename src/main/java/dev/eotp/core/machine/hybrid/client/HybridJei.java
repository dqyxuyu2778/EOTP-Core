package dev.eotp.core.machine.hybrid.client;

import appeng.api.client.AEKeyRendering;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.GenericStack;
import com.leclowndu93150.thaumaturge.compat.jei.category.InfusionCategory;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.machine.hybrid.*;
import dev.eotp.core.machine.hybrid.HybridCost.Kind;
import java.util.*;
import mezz.jei.api.*;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.*;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;

@JeiPlugin
public final class HybridJei implements IModPlugin {
    private static final RecipeType<RecipeHolder<HybridRecipe>> TYPE =
            RecipeType.createRecipeHolderType(EOTPCore.id(HybridRecipe.ID));

    @Override public ResourceLocation getPluginUid() { return EOTPCore.id("hybrid_infusion_jei"); }
    @Override public void registerCategories(IRecipeCategoryRegistration reg) {
        reg.addRecipeCategories(new Category(reg.getJeiHelpers().getGuiHelper()));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        for (var block : List.of(HybridInfusion.MATRIX,HybridInfusion.CORE,HybridInfusion.ITEM,HybridInfusion.FLUID,HybridInfusion.PROVIDER))
            reg.addRecipeCatalyst(new ItemStack(block.get()),TYPE);
        // Keep the original recipe pages, their research locks and dynamic examples.
        for (var block : List.of(HybridInfusion.MATRIX,HybridInfusion.CORE,HybridInfusion.ITEM,HybridInfusion.PROVIDER))
            reg.addRecipeCatalyst(new ItemStack(block.get()),InfusionCategory.RECIPE_TYPE,
                    InfusionCategory.ENCHANTMENT_RECIPE_TYPE,InfusionCategory.RUNIC_RECIPE_TYPE);
    }
    @Override public void registerRecipes(IRecipeRegistration reg) {
        var world = Minecraft.getInstance().level;
        if (world!=null) reg.addRecipes(TYPE,world.getRecipeManager().getAllRecipesFor(HybridRecipe.TYPE.get()));
    }

    private static String compact(long n) {
        if (n<10000) return Long.toString(n);
        int e=0;
        double v=n;
        while (v>=1000 && e<6) { v/=1000; e++; }
        return String.format(Locale.ROOT,v<10 ? "%.1f%s" : "%.0f%s",v," kMGTPE".charAt(e));
    }

    private static void text(GuiGraphics g, Component line, int x, int y, int width, boolean right) {
        var font = Minecraft.getInstance().font;
        float scale = Math.min(1f,width/(float)Math.max(1,font.width(line)));
        g.pose().pushPose();
        g.pose().translate(x,y+Math.round((1-scale)*font.lineHeight*.5f),210);
        g.pose().scale(scale,scale,1);
        g.drawString(font,line,right ? -font.width(line) : 0,0,0xffffffff,true);
        g.pose().popPose();
    }

    /** Keep the real AE key (including its subtype) inspectable; don't draw the wrapper item's default glyph. */
    private record Wrapped(int size, boolean amount, boolean mb) implements IIngredientRenderer<ItemStack> {
        @Override public int getWidth() { return size; }
        @Override public int getHeight() { return size; }
        @Override public void render(GuiGraphics g, ItemStack stack) {
            var key = GenericStack.unwrapItemStack(stack);
            if (key==null) { g.renderItem(stack,0,0); return; }
            g.pose().pushPose();
            try {
                g.pose().scale(size/16f,size/16f,1);
                AEKeyRendering.drawInGui(Minecraft.getInstance(),g,0,0,key.what());
            } finally { g.pose().popPose(); }
            if (amount) text(g,Component.literal(compact(key.amount())),size+1,size-6,21,true);
        }
        @Override @SuppressWarnings("removal")
        public List<Component> getTooltip(ItemStack stack, TooltipFlag flag) {
            var key = GenericStack.unwrapItemStack(stack);
            if (key==null) return List.of(stack.getHoverName());
            return List.of(key.what().getDisplayName(),Component.literal(key.amount()+(mb || key.what().getId().getNamespace().equals("iceandfire") ? " mB" : "")));
        }
    }

    private record SmallItem(int size) implements IIngredientRenderer<ItemStack> {
        @Override public int getWidth() { return size; }
        @Override public int getHeight() { return size; }
        @Override public void render(GuiGraphics g, ItemStack stack) {
            g.pose().pushPose();
            try {
                g.pose().scale(size/16f,size/16f,1);
                g.renderItem(stack,0,0);
            } finally { g.pose().popPose(); }
        }
        @Override @SuppressWarnings("removal")
        public List<Component> getTooltip(ItemStack stack, TooltipFlag flag) {
            return net.minecraft.client.gui.screens.Screen.getTooltipFromItem(Minecraft.getInstance(),stack);
        }
    }

    private static final class Category implements IRecipeCategory<RecipeHolder<HybridRecipe>> {
        private static final ResourceLocation TT =
                ResourceLocation.fromNamespaceAndPath("thaumaturge","textures/gui/gui_researchbook_overlay.png");
        private static final Kind[] BARS = {Kind.FE,Kind.SI_EU,Kind.MI_EU,Kind.EMBER,Kind.MANA};
        private static final ChatFormatting[] RISK = {ChatFormatting.DARK_BLUE,ChatFormatting.BLUE,
                ChatFormatting.DARK_PURPLE,ChatFormatting.YELLOW,ChatFormatting.GOLD,ChatFormatting.DARK_RED};
        private final IDrawable icon;

        Category(IGuiHelper helper) { icon = helper.createDrawableItemStack(new ItemStack(HybridInfusion.MATRIX.get())); }
        @Override public RecipeType<RecipeHolder<HybridRecipe>> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return HybridInfusion.MATRIX.get().getName(); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 174; }
        @Override public int getHeight() { return 134; }

        private static void physicalFluid(IRecipeLayoutBuilder builder, FluidStack fluid, int x, int y, int size, boolean output) {
            var role = output ? RecipeIngredientRole.OUTPUT : RecipeIngredientRole.INPUT;
            builder.addInvisibleIngredients(role).addIngredient(NeoForgeTypes.FLUID_STACK,fluid.copy());
            builder.addSlot(role,x,y).setCustomRenderer(VanillaTypes.ITEM_STACK,new Wrapped(size,false,true))
                    .addItemStack(GenericStack.wrapInItemStack(AEFluidKey.of(fluid),fluid.getAmount()))
                    .addRichTooltipCallback((view,tip) -> tip.add(Component.translatable(output ?
                            "eotp_core.hybrid.result" : "eotp_core.hybrid.fluid")));
        }

        private static void costs(IRecipeLayoutBuilder builder,List<HybridCost> row,int y,int columns) {
            int count = Math.min(columns,row.size());
            for (int i=0;i<count;i++) {
                int x = 87 - (count-1)*11 + i*22;
                List<ItemStack> alternatives = new ArrayList<>();
                for (int k=i;k<row.size();k+=columns) {
                    var c = row.get(k);
                    var key = c.key();
                    if (key!=null) alternatives.add(GenericStack.wrapInItemStack(key,c.units(c.amount())));
                    else {
                        var missing = new ItemStack(net.minecraft.world.item.Items.BARRIER);
                        missing.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.translatable(
                                "eotp_core.hybrid.invalid",c.id().map(Object::toString).orElse(c.kind().getSerializedName())));
                        alternatives.add(missing);
                    }
                }
                builder.addInputSlot(x-8,y-8).setCustomRenderer(VanillaTypes.ITEM_STACK,new Wrapped(16,true,false))
                        .addItemStacks(alternatives);
            }
        }

        @Override public void setRecipe(IRecipeLayoutBuilder b, RecipeHolder<HybridRecipe> holder, IFocusGroup focus) {
            var r = holder.value();
            boolean dual = r.output().isPresent() && r.fluidOutput().isPresent();
            r.output().ifPresent(s -> b.addOutputSlot(dual ? 19 : 37,4).addItemStack(s.copy())
                    .addRichTooltipCallback((view,tip) -> tip.add(Component.translatable("eotp_core.hybrid.result"))));
            r.fluidOutput().ifPresent(f -> physicalFluid(b,f,dual ? 55 : 37,4,16,true));
            b.addInputSlot(37,41).addIngredients(r.catalyst())
                    .addRichTooltipCallback((view,tip) -> tip.add(Component.translatable("eotp_core.hybrid.input")));

            int n = r.items().size()+r.fluids().size();
            int size = n>9 ? 11 : n>7 ? 13 : 16;
            int radius = n>7 ? 26 : 21;
            int it=0,fl=0;
            for (int i=0;i<n;i++) {
                double angle = Math.PI*2*i/n;
                int x = 45 + (int)Math.round(radius*Math.sin(angle)) - size/2;
                int y = 49 - (int)Math.round(radius*Math.cos(angle)) - size/2;
                if (fl==r.fluids().size() || (it<r.items().size() && i%2==0)) {
                    var slot = b.addInputSlot(x,y).addIngredients(r.items().get(it++));
                    if (size<16) slot.setCustomRenderer(VanillaTypes.ITEM_STACK,new SmallItem(size));
                    slot.addRichTooltipCallback((view,tip) -> tip.add(Component.translatable("eotp_core.hybrid.item")));
                } else physicalFluid(b,r.fluids().get(fl++),x,y,size,false);
            }

            List<HybridCost> aspects=new ArrayList<>(), other=new ArrayList<>();
            for (HybridCost c : r.costs()) {
                if (c.kind()==Kind.ASPECT) aspects.add(c);
                else if (!c.kind().energyBar()) other.add(c);
                else if (c.key()!=null) b.addInvisibleIngredients(RecipeIngredientRole.INPUT)
                        .addItemStack(GenericStack.wrapInItemStack(c.key(),c.units(c.amount())));
            }
            costs(b,aspects,89,7);
            costs(b,other,109,7);
        }

        private static Component label(Kind k) {
            return switch (k) {
                case FE -> Component.literal("FE");
                case SI_EU -> Component.literal("SI EU");
                case MI_EU -> Component.literal("MI EU");
                default -> Component.translatable("eotp_core.hybrid."+k.getSerializedName());
            };
        }

        private static long amount(HybridRecipe r, Kind kind) {
            for (var c : r.costs()) if (c.kind()==kind) return c.amount();
            return 0;
        }

        private static int tint(int color, float f) {
            return 0xff000000 | Math.min(255,(int)((color>>16&255)*f))<<16
                    | Math.min(255,(int)((color>>8&255)*f))<<8 | Math.min(255,(int)((color&255)*f));
        }

        private static void bar(GuiGraphics g,HybridRecipe recipe,int i) {
            int x=92,y=1+i*16;
            var kind=BARS[i];
            long value=amount(recipe,kind);
            int rgb=value==0 ? 0x55545b : kind.barColor();
            g.fill(x,y,x+78,y+14,0xff222127);
            g.fill(x+1,y+1,x+77,y+13,tint(rgb,.5f));
            for(int j=2;j<76;j+=2) {
                g.fillGradient(x+j,y+2,x+j+1,y+12,tint(rgb,1.22f),tint(rgb,.68f));
                g.fillGradient(x+j+1,y+2,x+j+2,y+12,tint(rgb,1.01f),tint(rgb,.55f));
            }
            text(g,label(kind),x+4,y+3,35,false);
            text(g,Component.literal(compact(value)),x+73,y+3,33,true);
        }

        @Override public void draw(RecipeHolder<HybridRecipe> holder,IRecipeSlotsView slots,GuiGraphics g,double mx,double my) {
            var r=holder.value();
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            g.blit(TT,22,26,47,47,413,154,86,86,512,512);
            if (r.fluidOutput().isPresent() && r.output().isPresent()) {
                g.blit(TT,15,0,24,24,40,6,32,32,512,512);
                g.blit(TT,51,0,24,24,40,6,32,32,512,512);
            } else g.blit(TT,33,0,24,24,40,6,32,32,512,512);
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
            for(int i=0;i<BARS.length;i++) bar(g,r,i);
            int tier=Math.min(5,r.instability()/2);
            var risk=Component.translatable("gui.thaumaturge.infusion.instability."+tier).withStyle(RISK[tier]);
            Component status=Component.translatable("gui.thaumaturge.infusion.instability",risk);
            var font=Minecraft.getInstance().font;
            g.drawString(font,status,(getWidth()-font.width(status))/2,123,0xff504030,false);
        }

        @Override public void getTooltip(ITooltipBuilder tip,RecipeHolder<HybridRecipe> holder,IRecipeSlotsView slots,
                                         double x,double y) {
            if (x>=92 && x<170 && y>=1 && y<81 && (y-1)%16<14) {
                var kind=BARS[((int)y-1)/16];
                tip.add(Component.translatable("eotp_core.hybrid.amount",label(kind),amount(holder.value(),kind)));
            }
            if (y>=122 && y<133) tip.add(Component.translatable("eotp_core.hybrid.instability",holder.value().instability()));
        }
    }
}
