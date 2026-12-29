package dev.eotp.core.integration.fruit;

import dev.eotp.core.EOTPCore;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.fml.ModList;

/** Only cultivars missing from the pack. Existing fruit and their plants keep their own namespaces. */
final class FruitCultivars {
    private static final Map<String, Supplier<Item>> FRUIT = new LinkedHashMap<>();
    private static final Map<String, Supplier<? extends Block>> TREES = new LinkedHashMap<>();

    private FruitCultivars() {}

    static void register(DeferredRegister<Feature<?>> features) {
        fruit(3, "shiranui", "red_madonna", "himekoharu", "kanpei", "orah_mandarin");
        fruit(3, "murcott", "gonggan", "chachi_mandarin", "satsuma", "kiyomi");
        fruit(3, "beni_princess", "golden_beauty", "gannan_navel", "bingtang_orange", "cara_cara");
        fruit(3, "summer_orange", "seville_orange", "moro_orange", "bergamot", "shatian_pomelo");
        fruit(3, "wendan_pomelo", "guanxi_pomelo", "sanhong_pomelo", "golden_pomelo", "star_ruby");
        fruit(3, "oroblanco", "valentine_pomelo", "cocktail_pomelo", "yuzu", "perfume_lemon");
        fruit(3, "meyer_lemon", "pink_eureka", "ponderosa", "makrut_lime", "key_lime");
        fruit(3, "sudachi", "kabosu", "limequat", "buddhas_hand", "citron");
        fruit(3, "trifoliate_orange", "striped_kumquat", "calamondin", "golden_bean");
        fruit(2, "golden_raspberry", "pink_lemonade_blueberry", "cherry", "kumquat", "finger_lime",
                "dajinxing_hawthorn", "damianqiu_hawthorn", "waibahong_hawthorn", "jinruyi_hawthorn");
        fruit(3, "blood_orange", "lime", "hyuganatsu", "shatang_mandarin", "harumi",
                "kyoho", "manicure_finger", "sweet_sapphire", "ruby_roman", "shine_muscat",
                "cabernet_sauvignon", "chardonnay");
        fruit(4, "granny_smith", "golden_delicious", "pink_lady", "black_diamond_apple",
                "yellow_peach", "nectarine", "flat_peach", "blood_peach");

        var solar = EOTPCore.BLOCKS.registerSimpleBlock("solarnium_casing", BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
        EOTPCore.ITEMS.registerSimpleBlockItem(solar);
        TREES.put("solarnium_casing", solar);
        FRUIT.put("thaumic_citrus", EOTPCore.ITEMS.registerSimpleItem("thaumic_citrus"));
        FRUIT.put("attuned_citrinium_ingot", EOTPCore.ITEMS.registerSimpleItem("attuned_citrinium_ingot"));
        if (ModList.get().isLoaded("fruitsdelight")) {
            for (String name : new String[]{"cherry", "granny_smith", "golden_delicious",
                    "yellow_peach", "blood_orange", "kumquat"}) {
                Trees.register(name);
            }
        }
        if (ModList.get().isLoaded("kaleidoscope_tavern"))
            VineyardFeature.register(features, FRUIT.get("kyoho"), FRUIT.get("shine_muscat"));
    }

    private static void fruit(int food, String... names) {
        for (String name : names) {
            FRUIT.put(name, EOTPCore.ITEMS.register(name, () -> new Item(new Item.Properties().food(
                    new FoodProperties.Builder().nutrition(food).saturationModifier(.3F).build()))));
        }
    }

    static void display(CreativeModeTab.Output out) {
        FRUIT.values().forEach(it -> out.accept(it.get()));
        TREES.values().forEach(block -> out.accept(block.get()));
    }

    // Keep optional Fruits Delight classes out of the loader path if the mod is absent.
    private static final class Trees {
        static void register(String name) {
            var leaves = EOTPCore.BLOCKS.register(name + "_leaves", () ->
                    new dev.xkmc.fruitsdelight.content.block.PassableLeavesBlock(
                            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)));
            var sapling = EOTPCore.BLOCKS.register(name + "_sapling", () -> new SaplingBlock(
                    new TreeGrower(EOTPCore.id(name).toString(), Optional.empty(), Optional.of(ResourceKey.create(
                            Registries.CONFIGURED_FEATURE, EOTPCore.id("fruit/" + name + "_tree"))),
                            Optional.empty()), BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING)));
            EOTPCore.ITEMS.registerSimpleBlockItem(leaves);
            EOTPCore.ITEMS.registerSimpleBlockItem(sapling);
            TREES.put(name + "_sapling", sapling);
            TREES.put(name + "_leaves", leaves);
        }
    }
}
