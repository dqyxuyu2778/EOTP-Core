package dev.eotp.core.dimension.nether;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;

enum FoodShape implements StringRepresentable {
        NONE("none"), WART("wart"), MUSHROOM("mushroom"), APPLE("apple");

        private final String name;
        private Item item;

        FoodShape(String name) {
            this.name = name;
        }

        public void setItem(Item item) {
            this.item = item;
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
            return item;
        }
    }