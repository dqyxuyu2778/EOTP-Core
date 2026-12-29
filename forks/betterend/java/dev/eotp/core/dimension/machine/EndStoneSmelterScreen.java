package dev.eotp.core.dimension.machine;


import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class EndStoneSmelterScreen extends AbstractContainerScreen<EndStoneSmelterMenu> implements RecipeUpdateListener {
    private FurnacePanel panel;

    public final EndStoneSmelterRecipeBookScreen recipeBook;
    private boolean narrow;

    public EndStoneSmelterScreen(EndStoneSmelterMenu handler, Inventory inventory, Component title) {
        super(handler, inventory, title);
        recipeBook = new EndStoneSmelterRecipeBookScreen();
    }

    public void init() {
        super.init();
        if (panel != null) panel.close();
        panel = FurnacePanel.smelter(menu);
        narrow = width < 379;
        recipeBook.init(width, height, minecraft, narrow, menu);
        leftPos = recipeBook.updateScreenPosition(width, imageWidth);
        final var button = new ImageButton(
                leftPos + 20,
                height / 2 - 49,
                20,
                18,
                RecipeBookComponent.RECIPE_BUTTON_SPRITES,
                (buttonWidget) -> {
                    recipeBook.initVisuals();
                    recipeBook.toggleVisibility();
                    leftPos = recipeBook.updateScreenPosition(width, imageWidth);
                    buttonWidget.setPosition(leftPos + 20, height / 2 - 49);
                }
        );

        addRenderableWidget(button);
        titleLabelX = (imageWidth - font.width(title)) / 2;
    }

    @Override
    public void containerTick() {
        super.containerTick();
        recipeBook.tick();
    }


    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
        if (recipeBook.isVisible() && narrow) {
            renderBackground(guiGraphics, mouseX, mouseY, delta);
            recipeBook.render(guiGraphics, mouseX, mouseY, delta);
        } else {
            super.render(guiGraphics, mouseX, mouseY, delta);
            recipeBook.render(guiGraphics, mouseX, mouseY, delta);
            recipeBook.renderGhostRecipe(guiGraphics, leftPos, topPos, true, delta);
        }
        renderTooltip(guiGraphics, mouseX, mouseY);
        recipeBook.renderTooltip(guiGraphics, leftPos, topPos, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.recipeBook.mouseClicked(mouseX, mouseY, button)) {
            return true;
        } else {
            return narrow && recipeBook.isVisible() || super.mouseClicked(mouseX, mouseY, button);
        }
    }

    @Override
    protected void slotClicked(Slot slot, int invSlot, int clickData, ClickType actionType) {
        super.slotClicked(slot, invSlot, clickData, actionType);
        this.recipeBook.slotClicked(slot);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return recipeBook.keyPressed(keyCode, scanCode, modifiers) || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        boolean isMouseOut = mouseX < left || mouseY < top || mouseX >= (left + imageWidth) || mouseY >= (top + imageHeight);
        return this.recipeBook.hasClickedOutside(
                mouseX,
                mouseY,
                leftPos,
                topPos,
                imageWidth,
                imageHeight,
                button
        ) && isMouseOut;
    }

    @Override
    public boolean charTyped(char chr, int keyCode) {
        return recipeBook.charTyped(chr, keyCode) || super.charTyped(chr, keyCode);
    }

    @Override
    public void recipesUpdated() {
        recipeBook.recipesUpdated();
    }

    @Override
    public RecipeBookComponent getRecipeBookComponent() {
        return recipeBook;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float delta, int mouseX, int mouseY) {
        panel.render(guiGraphics, leftPos, topPos, mouseX, mouseY, delta);
    }

    @Override
    public void removed() {
        if (panel != null) panel.close();
        super.removed();
    }
}
