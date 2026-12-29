package dev.eotp.core.compat.aurora;

import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import com.hollingsworth.arsnouveau.setup.registry.CreativeTabRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab.TabVisibility;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/** One Ars item, with one filled stack for every registered special source. */
public final class CreativeSourceJars {
    private CreativeSourceJars() {}

    public static SpecialSource kind(BlockState state) {
        return SpecialSource.byState(state.getValue(AuroraLink.AURORA));
    }

    public static ItemStack stack(SpecialSource kind) {
        return fill(new ItemStack(BlockRegistry.CREATIVE_SOURCE_JAR.get()), kind);
    }

    public static ItemStack fill(ItemStack stack, SpecialSource kind) {
        stack.set(kind.amountComponent(), (long) AuroraTank.CREATIVE_CAPACITY);
        stack.set(DataComponents.ITEM_NAME, Component.translatable("item.eotp_core.typed_creative_jar",
                Component.translatable(stack.getItem().getDescriptionId()), Component.translatable(kind.translationKey())));
        return stack;
    }

    static void addToTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeTabRegistry.BLOCKS.getKey()) return;
        ItemStack previous = new ItemStack(BlockRegistry.CREATIVE_SOURCE_JAR.get());
        for (SpecialSource type : SpecialSource.all()) {
            ItemStack next = stack(type);
            if (event.getParentEntries().contains(previous) && event.getSearchEntries().contains(previous)) {
                event.insertAfter(previous, next, TabVisibility.PARENT_AND_SEARCH_TABS);
            } else {
                event.accept(next);
            }
            previous = next;
        }
    }
}
