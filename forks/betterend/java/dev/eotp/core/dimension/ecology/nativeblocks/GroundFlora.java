package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;

public class GroundFlora extends BasePlantBlock {
    private final List<ResourceLocation> blocks;
    private final TagKey<Block> tag;
    public GroundFlora(String... substrates) {
        super(Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.FERN).replaceable().ignitedByLava().offsetType(OffsetType.XZ));
        boolean tagged = substrates.length == 1 && substrates[0].startsWith("#");
        tag = tagged ? TagKey.create(Registries.BLOCK, ResourceLocation.parse(substrates[0].substring(1))) : null;
        blocks = tagged ? List.of() : java.util.Arrays.stream(substrates).map(ResourceLocation::parse).toList();
    }
    @Override protected boolean isTerrain(BlockState state) {
        return tag == null ? state.getBlockHolder().unwrapKey().map(key -> blocks.contains(key.location())).orElse(false) : state.is(tag);
    }
}
