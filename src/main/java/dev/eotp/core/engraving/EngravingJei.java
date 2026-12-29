package dev.eotp.core.engraving;

import dev.eotp.core.EOTPCore;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class EngravingJei implements IModPlugin {
    private static final RecipeType<CircuitPattern> MASK = RecipeType.create(EOTPCore.MOD_ID,"photomask",CircuitPattern.class);
    private static final RecipeType<CircuitPattern> HAND = RecipeType.create(EOTPCore.MOD_ID,"circuit_engraving",CircuitPattern.class);
    private static final RecipeType<CircuitPattern> MACHINE = RecipeType.create(EOTPCore.MOD_ID,"laser_engraving",CircuitPattern.class);
    private static IJeiRuntime runtime;

    @Override public ResourceLocation getPluginUid() { return EOTPCore.id("circuit_engraving_jei"); }
    @Override public void registerCategories(IRecipeCategoryRegistration reg) {
        var gui = reg.getJeiHelpers().getGuiHelper();
        reg.addRecipeCategories(new Row(gui, MASK, "mask", Circuits.BLANK.toStack()),
                new Row(gui, HAND, "board", Circuits.ENGRAVERS.getFirst().toStack()),
                new Row(gui, MACHINE, "laser", Circuits.LASER_ITEM.toStack()));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        reg.addRecipeCatalyst(Circuits.LASER_ITEM.toStack(), MACHINE);
        reg.addRecipeCatalyst(Circuits.EXTENDED_ITEM.toStack(), MACHINE);
        for (var tool : Circuits.ENGRAVERS) reg.addRecipeCatalyst(tool.toStack(), HAND);
    }
    @Override public void registerRecipes(IRecipeRegistration reg) {
        var rows = List.copyOf(Circuits.TYPES.values());
        reg.addRecipes(MASK, rows);
        reg.addRecipes(HAND, rows.stream().filter(d -> Circuits.PLACED.containsKey(d.key())).toList());
        reg.addRecipes(MACHINE, rows.stream().filter(d -> !new ItemStack(Circuits.item(d.board())).isEmpty()
                && !new ItemStack(Circuits.item(d.silicon())).isEmpty() && !new ItemStack(Circuits.item(d.result())).isEmpty()).toList());
    }
    @Override public void onRuntimeAvailable(IJeiRuntime value) { runtime = value; }
    @Override public void onRuntimeUnavailable() { runtime = null; }
    @Override public void registerGuiHandlers(mezz.jei.api.registration.IGuiHandlerRegistration r) {
        r.addGuiContainerHandler(LaserPanel.class,new mezz.jei.api.gui.handlers.IGuiContainerHandler<LaserPanel>(){
            private final java.util.List<mezz.jei.api.gui.handlers.IGuiClickableArea> normal=zone(41), extended=zone(52);
            private java.util.List<mezz.jei.api.gui.handlers.IGuiClickableArea> zone(int y){
                return java.util.List.of(mezz.jei.api.gui.handlers.IGuiClickableArea.createBasic(82,y,22,12,MACHINE));
            }
            @Override public java.util.List<mezz.jei.api.gui.handlers.IGuiClickableArea> getGuiClickableAreas(LaserPanel screen,double x,double y){
                return screen.getMenu().extended()?extended:normal;
            }
        });
    }
    static void showLaser() { if (runtime != null) runtime.getRecipesGui().showTypes(List.of(MACHINE)); }

    private static final class Row implements IRecipeCategory<CircuitPattern> {
        private final RecipeType<CircuitPattern> type;
        private final String label;
        private final IDrawable icon;
        Row(IGuiHelper gui, RecipeType<CircuitPattern> type, String label, ItemStack stack) {
            this.type = type;
            this.label = label;
            this.icon = gui.createDrawableItemStack(stack);
        }
        @Override public RecipeType<CircuitPattern> getRecipeType() { return type; }
        @Override public Component getTitle() { return Circuits.tr(type == HAND ? "patterns" : label); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 166; }
        @Override public int getHeight() { return type == MACHINE ? 51 : 61; }
        @Override public ResourceLocation getRegistryName(CircuitPattern row) {
            return EOTPCore.id("engraving/" + label + "/" + row.key());
        }

        @Override public void setRecipe(IRecipeLayoutBuilder b, CircuitPattern row, IFocusGroup focus) {
            if (type == MASK) {
                b.addSlot(RecipeIngredientRole.INPUT, 8, 22).addItemStack(Circuits.BLANK.toStack());
                b.addSlot(RecipeIngredientRole.OUTPUT, 136, 17).addItemStack(Circuits.mask(row));
                return;
            }
            if (type == HAND) {
                // The template identifies the pattern. The manual route still uses the printed circuit and silicon.
                b.addInvisibleIngredients(RecipeIngredientRole.INPUT)
                        .addItemStack(new ItemStack(Circuits.item(row.board())))
                        .addItemStack(new ItemStack(Circuits.item(row.silicon())));
                b.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(new ItemStack(Circuits.item(row.result())));
                b.addSlot(RecipeIngredientRole.RENDER_ONLY, 126, 22).addItemStack(Circuits.mask(row));
                return;
            }
            b.addSlot(RecipeIngredientRole.INPUT, 8, 5).addItemStack(new ItemStack(Circuits.item(row.board())));
            b.addSlot(RecipeIngredientRole.INPUT, 8, 29).addItemStack(new ItemStack(Circuits.item(row.silicon())));
            if (type == MACHINE)
                b.addSlot(RecipeIngredientRole.CATALYST, 57, 17).addItemStack(Circuits.mask(row));
            b.addSlot(RecipeIngredientRole.OUTPUT, 136, 17).addItemStack(new ItemStack(Circuits.item(row.result())));
        }

        @Override public void draw(CircuitPattern row, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            int y = type == MACHINE ? 25 : 30;
            int ink = 0xff898989;
            if (type == HAND) {
                EngravingArt.pattern(g, 14, 3, 10, row.edges(), row.color());
                g.fill(81, 29, 102, 32, ink);
                for (int i=0; i<8; i++) g.fill(101+i, 23+i, 102+i, 38-i, ink);
                g.fill(121, 17, 147, 43, -1);
                g.fill(121, 17, 146, 42, 0xff747687);
                g.fill(122, 18, 146, 42, 0xffabb0c1);
                return;
            }
            if (type == MASK) {
                slot(g,16,30,9);
                g.fill(28,29,40,32,ink); g.fill(33,24,36,37,ink);
                slot(g,144,25,13);
                var font = Minecraft.getInstance().font;
                Component name = Circuits.mask(row).getHoverName();
                int width = font.width(name);
                float scale=Math.min(1F, 43F / Math.max(1, width));
                g.pose().pushPose();
                g.pose().translate(144 - width * scale / 2, 43, 0);
                g.pose().scale(scale,scale,1);
                g.drawString(font,name,0,0,0xff41414c,false);
                g.pose().popPose();
            } else {
                int gap=12;
                slot(g,16,y-gap,9); slot(g,16,y+gap,9); slot(g,144,y,13);
                g.fill(25,y-gap-1,34,y-gap+1,ink); g.fill(25,y+gap-1,34,y+gap+1,ink);
                g.fill(32,y-gap,34,y+gap,ink); g.fill(34,y-1,52,y+1,ink);
            }
            if (type != MACHINE) EngravingArt.pattern(g,44,3,10,row.edges(),row.color());
            else {
                slot(g,65,y,11);
                g.fill(76,y-1,100,y+2,ink);
                g.fill(84,9,98,12,EngravingArt.INK);
                g.fill(87,12,95,15,0xff80849a);
                g.fill(89,15,93,27,0xff000000|row.color());
                g.fill(90,15,92,26,-1);
                g.fill(84,27,98,29,EngravingArt.INK);
            }
            g.fill(103,y-1,118,y+2,ink);
            for (int j=0;j<8;++j) g.fill(117+j,y-7+j,118+j,y+8-j,ink);
        }

        @Override public void getTooltip(ITooltipBuilder tooltip, CircuitPattern row, IRecipeSlotsView slots,
                                         double mx, double my) {
            if (type == MACHINE) {
                if (mx>=80 && mx<125) {
                    tooltip.add(Circuits.tr("mask_reusable"));
                    tooltip.add(Circuits.tr("machine_warning"));
                }
            } else if (mx >= (type == HAND ? 14 : 44) && mx < (type == HAND ? 69 : 99) && my>=3 && my<58) {
                tooltip.add(Circuits.tr(type==MASK ? "mask_hint" : "board_hint"));
            }
        }

        private static void slot(GuiGraphics g, int x, int y, int r) {
            g.fill(x-r,y-r,x+r,y+r,-1);
            g.fill(x-r,y-r,x+r-1,y+r-1,0xff373737);
            g.fill(x-r+1,y-r+1,x+r-1,y+r-1,0xff8b8b8b);
        }
    }
}
