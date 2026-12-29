package dev.eotp.core.dimension.ecology;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
public final class CanopyBlocks {
    private static Block find(String id) { return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElseThrow(() -> new IllegalStateException(id)); }
    public record Wood(String bark,String log) {
        public Block getBark() { return find(bark); }
        public Block getLog() { return find(log); }
        public boolean isTreeLog(BlockState s) { return isTreeLog(s.getBlock()); }
        public boolean isTreeLog(Block b) {return b == getBark() || b == getLog();}
    }
    public static final Wood DRAGON_TREE = new Wood("betterend:betterend/basic/dragon_tree_bark","betterend:betterend/basic/dragon_tree_log");
    public static final Wood HELIX_TREE = new Wood("betterend:betterend/basic/helix_tree_bark","betterend:betterend/basic/helix_tree_log");
    public static final Wood JELLYSHROOM = new Wood("betterend:betterend/basic/jellyshroom_bark","betterend:betterend/basic/jellyshroom_log");
    public static final Wood LACUGROVE = new Wood("betterend:betterend/basic/lacugrove_bark","betterend:betterend/basic/lacugrove_log");
    public static final Wood LUCERNIA = new Wood("betterend:betterend/basic/lucernia_bark","betterend:betterend/basic/lucernia_log");
    public static final Wood MOSSY_GLOWSHROOM = new Wood("betterend:betterend/basic/mossy_glowshroom_bark","betterend:betterend/basic/mossy_glowshroom_log");
    public static final Wood PYTHADENDRON = new Wood("betterend:betterend/basic/pythadendron_bark","betterend:betterend/basic/pythadendron_log");
    public static final Wood TENANEA = new Wood("betterend:betterend/basic/tenanea_bark","betterend:betterend/basic/tenanea_log");
    public static final Wood UMBRELLA_TREE = new Wood("betterend:betterend/basic/umbrella_tree_bark","betterend:betterend/basic/umbrella_tree_log");
    public static Block AMARANITA_CAP() {return find("betterend:betterend/basic/amaranita_cap");}
    public static Block AMARANITA_FUR() {return find("betterend:betterend/amaranita_fur");}
    public static Block AMARANITA_HYMENOPHORE() {return find("betterend:betterend/basic/amaranita_hymenophore");}
    public static Block AMARANITA_HYPHAE() {return find("betterend:betterend/amaranita_hyphae");}
    public static Block AMARANITA_LANTERN() {return find("betterend:betterend/amaranita_lantern");}
    public static Block AMARANITA_STEM() {return find("betterend:betterend/amaranita_stem");}
    public static Block BULB_VINE() {return find("betterend:betterend/bulb_vine");}
    public static Block CHORUS_NYLIUM() {return find("betterend:betterend/basic/chorus_nylium");}
    public static Block DRAGON_TREE_LEAVES() {return find("betterend:betterend/dragon_tree_leaves");}
    public static Block ENDSTONE_DUST() {return find("betterend:betterend/endstone_dust");}
    public static Block END_MOSS() {return find("betterend:betterend/end_moss");}
    public static Block END_MYCELIUM() {return find("betterend:betterend/basic/end_mycelium");}
    public static Block FILALUX() {return find("betterend:betterend/filalux");}
    public static Block HELIX_TREE_LEAVES() {return find("betterend:betterend/helix_tree_leaves");}
    public static Block JELLYSHROOM_CAP_PURPLE() {return find("betterend:betterend/jellyshroom_cap_purple");}
    public static Block LACUGROVE_LEAVES() {return find("betterend:betterend/lacugrove_leaves");}
    public static Block LUCERNIA_LEAVES() {return find("betterend:betterend/lucernia_leaves");}
    public static Block LUCERNIA_OUTER_LEAVES() {return find("betterend:betterend/lucernia_outer_leaves");}
    public static Block MOSSY_GLOWSHROOM_CAP() {return find("betterend:betterend/mossy_glowshroom_cap");}
    public static Block MOSSY_GLOWSHROOM_FUR() {return find("betterend:betterend/mossy_glowshroom_fur");}
    public static Block MOSSY_GLOWSHROOM_HYMENOPHORE() {return find("betterend:betterend/basic/mossy_glowshroom_hymenophore");}
    public static Block PALLIDIUM_FULL() {return find("betterend:betterend/pallidium_full");}
    public static Block PALLIDIUM_HEAVY() {return find("betterend:betterend/pallidium_heavy");}
    public static Block PALLIDIUM_THIN() {return find("betterend:betterend/pallidium_thin");}
    public static Block PALLIDIUM_TINY() {return find("betterend:betterend/pallidium_tiny");}
    public static Block PYTHADENDRON_LEAVES() {return find("betterend:betterend/pythadendron_leaves");}
    public static Block SANGNUM() {return find("betterend:betterend/sangnum");}
    public static Block TENANEA_FLOWERS() {return find("betterend:betterend/tenanea_flowers");}
    public static Block TENANEA_LEAVES() {return find("betterend:betterend/tenanea_leaves");}
    public static Block TENANEA_OUTER_LEAVES() {return find("betterend:betterend/tenanea_outer_leaves");}
    public static Block UMBRELLA_TREE_CLUSTER() {return find("betterend:betterend/umbrella_tree_cluster");}
    public static Block UMBRELLA_TREE_MEMBRANE() {return find("betterend:betterend/umbrella_tree_membrane");}
}
