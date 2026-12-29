package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ForkContent;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
public enum PottedPlantShape implements StringRepresentable {
        AGAVE("agave", () -> plant("agave")),
        BARREL_CACTUS("barrel_cactus", () -> plant("barrel_cactus")),
        BLACK_APPLE("black_apple", () -> plant("black_apple_seed")),
        BLACK_BUSH("black_bush", () -> plant("black_bush")),
        EGG_PLANT("egg_plant", () -> plant("egg_plant")),
        INK_BUSH("ink_bush", () -> plant("ink_bush_seed")),
        REEDS("reeds", () -> plant("nether_reed_stem")),
        NETHER_CACTUS("nether_cactus", () -> plant("nether_cactus")),
        NETHER_GRASS("nether_grass", () -> plant("nether_grass")),
        ORANGE_MUSHROOM("orange_mushroom", () -> plant("orange_mushroom")),
        RED_MOLD("red_mold", () -> plant("red_mold")),
        GRAY_MOLD("gray_mold", () -> plant("gray_mold")),
        MAGMA_FLOWER("magma_flower", () -> plant("magma_flower")),
        NETHER_WART("nether_wart", () -> plant("wart_seed")),
        WILLOW("willow", () -> plant("willow_sapling")),
        SMOKER("smoker", () -> plant("smoker")),
        WART("wart", () -> Blocks.NETHER_WART),
        JUNGLE_PLANT("jungle_plant", () -> plant("jungle_plant")),
        JELLYFISH_MUSHROOM("jellyfish_mushroom", () -> plant("jellyfish_mushroom_sapling")),
        SWAMP_GRASS("swamp_grass", () -> plant("swamp_grass")),
        SOUL_GRASS("soul_grass", () -> plant("soul_grass")),
        BONE_GRASS("bone_grass", () -> plant("bone_grass")),
        BONE_MUSHROOM("bone_mushroom", () -> plant("bone_mushroom")),
        GLOOMWOOD("gloomwood", () -> plant("gloomwood_sapling"));

        private static Block plant(String name) {
            return BuiltInRegistries.BLOCK.getOptional(dev.eotp.core.dimension.ForkContent.id("betternether/"+name)).orElseThrow();
        }

        private final Supplier<Block> block;
        private final String name;

        PottedPlantShape(String name, Supplier<Block> block) {
            this.name = name;
            this.block = block;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        @Override
        public String toString() {
            return name;
        }

        public Item getItem() {
            return block.get().asItem();
        }

        public Block getBlock() {
            return block.get();
        }
    }
