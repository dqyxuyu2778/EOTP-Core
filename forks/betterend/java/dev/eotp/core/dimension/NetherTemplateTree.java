package dev.eotp.core.dimension;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

/** Equally weighted BetterNether tree templates, centred on the selected floor. */
public final class NetherTemplateTree extends Feature<NoneFeatureConfiguration> {
    private final String prefix;
    private final int[] yOffsets;

    public NetherTemplateTree(String prefix, int... yOffsets) {
        super(NoneFeatureConfiguration.CODEC);
        this.prefix = prefix;
        this.yOffsets = yOffsets.clone();
    }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        var level = ctx.level();
        var random = ctx.random();
        int index = random.nextInt(yOffsets.length);
        var key = ForkContent.id( "betternether/trees/" + prefix + String.format(Locale.ROOT, "_%02d", index + 1));
        var tree = level.getLevel().getStructureManager().get(key).orElseThrow();
        var size = tree.getSize();
        var rotation = Rotation.getRandom(random);
        BlockPos pivot = new BlockPos(size.getX() / 2, 0, size.getZ() / 2);
        BlockPos anchor = ctx.origin().offset(-pivot.getX(), yOffsets[index], -pivot.getZ());
        if (anchor.getY() < level.getMinBuildHeight() || anchor.getY() + size.getY() > level.getMaxBuildHeight() ||
            !level.isEmptyBlock(ctx.origin().above(size.getY() - 2))) return false;
        var settings = new StructurePlaceSettings().setRotation(rotation).setRotationPivot(pivot)
            .setIgnoreEntities(true).addProcessor(BlockIgnoreProcessor.STRUCTURE_AND_AIR);
        return tree.placeInWorld(level, anchor, anchor, settings, random, 2);
    }
}
