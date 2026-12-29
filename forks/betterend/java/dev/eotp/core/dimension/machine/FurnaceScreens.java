package dev.eotp.core.dimension.machine;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.recipebook.SmeltingRecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = "betterend", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class FurnaceScreens {
    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(FurnaceMenus.SMELTER.get(), EndStoneSmelterScreen::new);
        event.register(FurnaceMenus.FURNACE.get(), OrdinaryScreen::new);
    }

    private static final class OrdinaryScreen extends AbstractFurnaceScreen<FurnaceMenus.Ordinary> {
        private final FurnacePanel panel;

        OrdinaryScreen(FurnaceMenus.Ordinary menu, Inventory inventory, Component title) {
            super(menu, new SmeltingRecipeBookComponent(), inventory, title,
                    ResourceLocation.withDefaultNamespace("textures/gui/container/furnace.png"),
                    FurnacePanel.LIT, FurnacePanel.ARROW);
            panel = FurnacePanel.ordinary(menu);
        }

        @Override
        protected void renderBg(GuiGraphics graphics, float delta, int mouseX, int mouseY) {
            panel.render(graphics, leftPos, topPos, mouseX, mouseY, delta);
        }

        @Override
        public void removed() {
            panel.close();
            super.removed();
        }
    }
}
