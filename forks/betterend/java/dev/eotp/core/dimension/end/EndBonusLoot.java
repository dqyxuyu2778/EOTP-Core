package dev.eotp.core.dimension.end;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.advancements.critereon.LocationPredicate;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.predicates.LocationCheck;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.neoforge.event.LootTableLoadEvent;

/** End-city and End-fishing additions from the upstream LootTableUtil. */
public final class EndBonusLoot {
    private static Item item(String path) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("betterend", "betterend/" + path)).orElseThrow();
    }

    private static ResourceKey<LootTable> fishing(String kind) {
        return ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath("betterend", "betterend/gameplay/fishing/" + kind));
    }

    public static void onLootTableLoad(LootTableLoadEvent event) {
        final ResourceLocation id = event.getName();
        final LootTable table = event.getTable();

        final LootItemCondition.Builder IN_END = LocationCheck.checkLocation(LocationPredicate.Builder
                .location()
                .setDimension(Level.END));

        if (BuiltInLootTables.END_CITY_TREASURE.location().equals(id)) {
            LootPool.Builder builder = LootPool.lootPool();
            builder.setRolls(ConstantValue.exactly(1));
            builder.when(LootItemRandomChanceCondition.randomChance(0.2f));
            builder.add(LootItem.lootTableItem(Items.GHAST_TEAR));
            table.addPool(builder.build());

            builder = LootPool.lootPool();
            builder.setRolls(UniformGenerator.between(0, 3));
            builder.add(LootItem.lootTableItem(item("basic/music_disc_strange_and_alien")));
            builder.add(LootItem.lootTableItem(item("basic/music_disc_grasping_at_stars")));
            builder.add(LootItem.lootTableItem(item("basic/music_disc_endseeker")));
                builder.add(LootItem.lootTableItem(item("basic/music_disc_eo_dracona")));
                builder.add(LootItem.lootTableItem(item("basic/music_disc_ender_hollow")));
                builder.add(LootItem.lootTableItem(item("basic/music_disc_moonlit_undercurrents")));
            table.addPool(builder.build());

            table.addPool(LootPool
                    .lootPool()
                    .setRolls(UniformGenerator.between(2, 4))
                    .add(EmptyLootItem.emptyItem().setWeight(12))
                    .add(LootItem.lootTableItem(item("netherite_upgrade_smithing_template")).setWeight(3))
                    .add(LootItem.lootTableItem(item("handle_attachment_smithing_template")).setWeight(2))
                    .add(LootItem.lootTableItem(item("leather_handle_attachment_smithing_template")).setWeight(1))
                    .add(LootItem.lootTableItem(item("tool_assembly_smithing_template")).setWeight(1))
                    .add(LootItem.lootTableItem(item("aeternium_upgrade_smithing_template")).setWeight(1))
                    .add(LootItem.lootTableItem(item("thallasium_upgrade_smithing_template")).setWeight(2))
                    .add(LootItem.lootTableItem(item("terminite_upgrade_smithing_template")).setWeight(2))
                    .build());
        } else if (BuiltInLootTables.FISHING.location().equals(id)) {
            table.addPool(LootPool.lootPool().when(IN_END).setRolls(ConstantValue.exactly(1.0F))
                                      .add(NestedLootTable.lootTableReference(fishing("fish"))
                                                          .setWeight(85)
                                                          .setQuality(-1))
                                      .add(NestedLootTable.lootTableReference(fishing("treasure"))
                                                          .setWeight(5)
                                                          .setQuality(2))
                                      .add(NestedLootTable.lootTableReference(fishing("junk"))
                                                          .setWeight(10)
                                                          .setQuality(-2)).build());
        }
    }

}
