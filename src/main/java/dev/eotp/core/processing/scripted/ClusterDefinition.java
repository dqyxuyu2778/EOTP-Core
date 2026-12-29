package dev.eotp.core.processing.scripted;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
/** Optional native JDT raw-ore companion; models, textures, loot and tags remain external. */
public final class ClusterDefinition {
    public final ResourceLocation id, resourceId;
    public final int jeiCount;
    private java.util.function.Supplier<Block> factory = com.direwolf20.justdirethings.common.blocks.resources.RawCelestigemOre::new;
    public ClusterDefinition coalTier(int tier) {
        ProcessingRegistry.checkOpen();
        factory = switch (tier) {
            case 1 -> com.direwolf20.justdirethings.common.blocks.resources.RawCoal_T1::new;
            case 2 -> com.direwolf20.justdirethings.common.blocks.resources.RawCoal_T2::new;
            case 3 -> com.direwolf20.justdirethings.common.blocks.resources.RawCoal_T3::new;
            case 4 -> com.direwolf20.justdirethings.common.blocks.resources.RawCoal_T4::new;
            default -> throw new IllegalArgumentException("Raw coal tier must be 1..4");
        };
        return this;
    }
    Block createBlock() { return factory.get(); }
    public Block block;
    public Item item, resource;
    public ClusterDefinition(String id, String resource, int count) {
        this.id = ProcessingRegistry.id(id); resourceId = ProcessingRegistry.id(resource);
        if (count < 1 || count > 64) throw new IllegalArgumentException("JEI resource count must be 1..64");
        jeiCount = count;
    }
    public void register() { ProcessingRegistry.add(this); }
}
