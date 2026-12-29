package dev.eotp.core.dimension.nether;
import net.minecraft.util.StringRepresentable;
public final class NetherPlantShapes {
    public enum BrownMushroomShape implements StringRepresentable {
        TOP("top"),
        SIDE_N("side_n"),
        SIDE_S("side_s"),
        SIDE_E("side_e"),
        SIDE_W("side_w"),
        CORNER_N("corner_n"),
        CORNER_S("corner_s"),
        CORNER_E("corner_e"),
        CORNER_W("corner_w"),
        MIDDLE("middle"),
        BOTTOM("bottom");

        final String name;

        BrownMushroomShape(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        @Override
        public String toString() {
            return name;
        }
    }
    public enum WillowBranchShape implements StringRepresentable {
        END("end"),
        MIDDLE("middle");

        final String name;

        WillowBranchShape(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        @Override
        public String toString() {
            return name;
        }
    }
    public enum JellyShape implements StringRepresentable {
        NORMAL("normal"), SEPIA("sepia"), POOR("poor");

        final String name;

        JellyShape(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        @Override
        public String toString() {
            return name;
        }
    }
    public enum EnumLucisShape implements StringRepresentable {
        CORNER("corner"),
        SIDE("side"),
        CENTER("center");

        final String name;

        EnumLucisShape(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        @Override
        public String toString() {
            return name;
        }
    }
}
