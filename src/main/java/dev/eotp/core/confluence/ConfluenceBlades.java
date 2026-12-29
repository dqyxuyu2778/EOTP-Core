package dev.eotp.core.confluence;

import dev.eotp.core.EOTPCore;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;

public final class ConfluenceBlades {
    private static final List<DeferredItem<?>> blades = new ArrayList<>();

    private ConfluenceBlades() {}

    public static void register(IEventBus bus) {
        blades("copper", 250, 4, 1, 5, 2, 5);
        blades("tin", 270, 4, 1, 6, 2, 5);
        blades("iron", 286, 5, 2, 7, 4, 0);
        blades("lead", 304, 6, 2, 8, 4, 6);
        blades("silver", 546, 6, 2, 9, 4, 6);
        blades("tungsten", 890, 7, 2, 10, 5, 6);
        blades("gold", 1600, 10, 3, 11, 6, 7);
        blades("platinum", 1661, 10, 3, 11, 7, 8);
        bus.addListener(ConfluenceBlades::addToTab);
    }

    private static void blades(String metal, int durability, float miningSpeed, float tierBonus,
                               int enchantability, int shortDamage, int broadDamage) {
        var repair = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/" + metal));
        var tier = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, durability, miningSpeed, tierBonus,
                enchantability, () -> Ingredient.of(repair));
        String prefix = metal.equals("gold") ? "golden" : metal;
        blades.add(EOTPCore.ITEMS.register(prefix + "_short_sword", () -> new ShortSword(tier, shortDamage)));
        if (broadDamage > 0) {
            blades.add(EOTPCore.ITEMS.register(prefix + "_broadsword",
                    () -> new SwordItem(tier, properties(tier, broadDamage, 1.6F))));
        }
    }

    private static Item.Properties properties(Tier tier, int damage, float speed) {
        return new Item.Properties().durability(tier.getUses()).attributes(
                SwordItem.createAttributes(tier, damage - 1 - tier.getAttackDamageBonus(), speed - 4));
    }

    private static final class ShortSword extends SwordItem {
        ShortSword(Tier tier, int damage) {
            super(tier, properties(tier, damage, 3));
        }

        @Override
        public boolean canPerformAction(ItemStack stack, ItemAbility action) {
            return action != ItemAbilities.SWORD_SWEEP && super.canPerformAction(stack, action);
        }
    }

    private static void addToTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) blades.forEach(item -> event.accept(item.get()));
    }
}
