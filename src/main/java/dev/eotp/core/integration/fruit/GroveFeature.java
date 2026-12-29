package dev.eotp.core.integration.fruit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.EOTPCore;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/** A single canopy roll picks an orchard OR one of the decorative templates. No chunk-load/event placement. */
final class GroveFeature extends Feature<GroveFeature.Config> {
    static final TagKey<Block> TURF = TagKey.create(Registries.BLOCK, EOTPCore.id("fruit_grass"));
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    record Config(String region, ResourceLocation template, BlockPos pivot, boolean planted) implements FeatureConfiguration {
        static final Codec<Config> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.STRING.validate(s -> FruitWilds.REGIONS.contains(s) ? DataResult.success(s)
                        : DataResult.error(() -> "Invalid orchard region: " + s)).fieldOf("region").forGetter(Config::region),
                ResourceLocation.CODEC.fieldOf("template").forGetter(Config::template),
                BlockPos.CODEC.fieldOf("pivot").forGetter(Config::pivot),
                Codec.BOOL.optionalFieldOf("planted", false).forGetter(Config::planted)).apply(b, Config::new));
    }
    GroveFeature() { super(Config.CODEC); }

    @Override public boolean place(FeaturePlaceContext<Config> ctx) {
        Config cfg = ctx.config();
        var level = ctx.level();
        var stem = ctx.origin();
        boolean lotus = cfg.template().getPath().endsWith("_lotus");
        if (!level.getBlockState(stem).isAir()) return false;
        if (cfg.planted()) {
            if (!cfg.template().getPath().matches("fruit/" + cfg.region() + "_[012]")) return false;
            if (!level.getBlockState(stem.below()).is(BlockTags.DIRT)
                    && !level.getBlockState(stem.below()).is(net.minecraft.world.level.block.Blocks.FARMLAND)) return false;
        } else if (lotus ? !FruitWilds.juice(level.getBlockState(stem.below())) :
                !level.getBlockState(stem.below()).is(TURF)) return false;
        var tree = level.getLevel().getStructureManager().get(cfg.template()).orElse(null);
        if (tree == null) return false;
        BlockPos origin = stem.subtract(cfg.pivot());
        var set = new StructurePlaceSettings().setRotationPivot(cfg.pivot());
        // The placement modifiers choose one position in this chunk. Rotating a canopy never rerolls its position.
        ChunkPos chunk = new ChunkPos(stem);
        // Preserve the original orientations and random streams for old orchard saves.
        int first = (lotus || cfg.template().getPath().equals("fruit/apple_old")) ? 0 : ctx.random().nextInt(4);
        int attempt = 0;
        for (; attempt < 4; attempt++) {
            set.setRotation(Rotation.values()[(first + attempt) & 3]);
            var box = tree.getBoundingBox(set, origin);
            if (box.minX() >= chunk.getMinBlockX() - 16 && box.maxX() <= chunk.getMaxBlockX() + 16
                    && box.minZ() >= chunk.getMinBlockZ() - 16 && box.maxZ() <= chunk.getMaxBlockZ() + 16
                    && box.minY() >= level.getMinBuildHeight() && box.maxY() < level.getMaxBuildHeight()) break;
        }
        if (attempt == 4) return false;
        if (lotus) return lotus(level, tree, origin, set);
        var trunk = FruitWilds.part(cfg.region(), "log");
        List<StructureBlockInfo> logs, leaves, vines, ornaments;
        // Vanilla lazily indexes a palette by block. Several generation workers can share the same template.
        synchronized (tree) {
            logs = tree.filterBlocks(origin, set, trunk);
            leaves = tree.filterBlocks(origin, set, FruitWilds.part(cfg.region(), "leaves"));
            vines = tree.filterBlocks(origin, set, FruitWilds.part(cfg.region(), "tassel"));
            ornaments = new ArrayList<>();
            if (cfg.region().equals("apple")) {
                for (String kind : GiantAppleBlock.KINDS)
                    ornaments.addAll(tree.filterBlocks(origin, set, FruitWilds.part("apple", kind)));
            }
        }
        if (logs.isEmpty()) return false;
        if (cfg.planted()) {
            var canopy = new dev.eotp.core.integration.wood.PlantedCanopy(level, stem);
            for (var e : logs) {
                if (e.pos().getY() < stem.getY()) continue;
                if (!canopy.empty(e.pos())) return false;
                canopy.add(e.pos(), e.state()); // StructureTemplate.filterBlocks has already rotated the log axis.
            }
            int count = 0;
            for (var e : leaves) {
                if (!canopy.empty(e.pos())) continue;
                canopy.add(e.pos(), e.state());
                count++;
            }
            if (count * 10 < 7 * leaves.size() || !canopy.plant()) return false;
            vines.sort(Comparator.comparingInt((StructureBlockInfo v) -> v.pos().getY()).reversed());
            for (var v : vines) {
                if (v.pos().getY() > stem.getY() && level.getLevel().hasChunkAt(v.pos())
                        && level.getBlockState(v.pos()).isAir() && v.state().canSurvive(level, v.pos()))
                    level.setBlock(v.pos(), v.state(), FLAGS);
            }
            return true;
        }
        var place = new ArrayList<StructureBlockInfo>(logs.size() + leaves.size());
        for (var entry : logs) {
            var pos = entry.pos();
            var current = level.getBlockState(pos);
            if (current.isAir() || current.is(BlockTags.REPLACEABLE_BY_TREES) || current.is(BlockTags.LEAVES)) {
                place.add(entry);
            } else if (pos.getY() > stem.getY() + 3 || current.hasBlockEntity() || current.is(BlockTags.LOGS)) {
                return false;
            }
        }
        for (var entry : leaves) {
            var current = level.getBlockState(entry.pos());
            if (current.isAir() || current.is(BlockTags.REPLACEABLE_BY_TREES)) place.add(entry);
        }
        if (place.size() < (logs.size() + leaves.size()) * .70) return false;
        for (var entry : ornaments) if (!level.getBlockState(entry.pos()).isAir()) return false;
        // Support the far end of the old vine on a real bank. Never write half a bridge.
        List<BlockPos> foot = new ArrayList<>();
        if (cfg.template().getPath().equals("fruit/grape_old")) {
            var far = logs.stream().filter(l -> l.pos().distManhattan(stem) > 31 && l.pos().getY() < stem.getY() + 10)
                    .min(Comparator.comparingInt(l -> l.pos().getY())).orElse(null);
            if (far == null) return false;
            var p = far.pos().below();
            while (level.getBlockState(p).isAir() || FruitWilds.juice(level.getBlockState(p))) {
                if (foot.size() >= 17) return false;
                foot.add(p);
                p = p.below();
            }
            if (!level.getBlockState(p).isSolidRender(level, p)) return false;
        }
        for (var entry : place) level.setBlock(entry.pos(), entry.state(), FLAGS);
        for (var p : foot) level.setBlock(p, trunk.defaultBlockState(), FLAGS);
        for (var entry : ornaments) level.setBlock(entry.pos(), entry.state(), FLAGS);
        vines.sort(Comparator.comparingInt((StructureBlockInfo v) -> v.pos().getY()).reversed());
        for (var entry : vines) {
            if (level.getBlockState(entry.pos()).isAir() && entry.state().canSurvive(level, entry.pos()))
                level.setBlock(entry.pos(), entry.state(), FLAGS);
        }
        return true;
    }

    private boolean lotus(WorldGenLevel level, StructureTemplate shape, BlockPos origin, StructurePlaceSettings settings) {
        List<StructureBlockInfo> pieces;
        synchronized (shape) { pieces = shape.filterBlocks(origin, settings, FruitWilds.inlay()); }
        for (var piece : pieces) {
            var pos = piece.pos();
            if (!level.getBlockState(pos).isAir()) return false;
            if (pos.getY() == origin.getY() && !FruitWilds.juice(level.getBlockState(pos.below()))) return false;
        }
        for (var piece : pieces) level.setBlock(piece.pos(), piece.state(), FLAGS);
        return !pieces.isEmpty();
    }
}
