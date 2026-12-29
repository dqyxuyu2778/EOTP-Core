package dev.eotp.core.dimension.machine;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.*;
import com.lowdragmc.lowdraglib2.gui.ui.elements.*;
import com.lowdragmc.lowdraglib2.gui.texture.ItemStackTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.Comparator;

final class InfusionBook {
    static ModularUI create(BlockUIMenuType.BlockUIHolder holder) {
        UI ui;
        try (var stream = InfusionBook.class.getResourceAsStream("/assets/betterend/ui/end_infusion.xml")) {
            ui = UI.of(javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(stream));
        } catch (Exception e) {
            throw new IllegalStateException("Cannot open BetterEnd infusion recipe book", e);
        }
        var world = holder.player.level();
        var recipes = world.getRecipeManager().getAllRecipesFor(EndPedestals.RECIPES.get()).stream()
                .sorted(Comparator.comparing(r -> r.id().toString())).toList();
        int[] page = {0};
        Label caption = ui.selectId("caption",Label.class).findFirst().orElseThrow();
        Runnable refresh = () -> {
            if (recipes.isEmpty()) { caption.setValue(Component.translatable("gui.recipebook.toggleRecipes.all")); return; }
            var recipe = recipes.get(page[0]).value();
            for (int i=0; i<10; i++) {
                var icon = ui.selectId("slot"+i,UIElement.class).findFirst().orElseThrow();
                ItemStack[] stacks = i==9 ? new ItemStack[]{recipe.result()} : recipe.ingredients().get(i).getItems();
                ItemStack item = stacks.length == 0 ? ItemStack.EMPTY : stacks[0];
                icon.style(style -> style.background(new ItemStackTexture(item)));
                icon.style(style -> style.tooltips(item.isEmpty() ? new Component[0] : new Component[]{item.getHoverName()}));
            }
            caption.setValue(Component.literal((page[0]+1)+" / "+recipes.size()));
        };
        ui.selectId("prev",Button.class).findFirst().orElseThrow().setText(Component.literal("<")).setOnClick(e -> {
            if (!recipes.isEmpty()) page[0]=Math.floorMod(page[0]-1,recipes.size());
            refresh.run();
        });
        ui.selectId("next",Button.class).findFirst().orElseThrow().setText(Component.literal(">")).setOnClick(e -> {
            if (!recipes.isEmpty()) page[0]=(page[0]+1)%recipes.size();
            refresh.run();
        });
        refresh.run();
        return ModularUI.of(ui,holder.player);
    }
}
