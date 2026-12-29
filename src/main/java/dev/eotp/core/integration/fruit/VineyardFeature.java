package dev.eotp.core.integration.fruit;

import com.github.ysbbbbbb.kaleidoscopetavern.block.plant.GrapeCropBlock;
import com.github.ysbbbbbb.kaleidoscopetavern.block.plant.GrapevineTrellisBlock;
import com.github.ysbbbbbb.kaleidoscopetavern.block.plant.GrowPerTickProbability;
import com.github.ysbbbbbb.kaleidoscopetavern.block.plant.ITrellis;
import com.github.ysbbbbbb.kaleidoscopetavern.block.properties.TrellisType;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModBlocks;
import dev.eotp.core.EOTPCore;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredRegister;

/** A short, free-standing row of Tavern vines. Harvest and subsequent crops belong to the trellis. */
final class VineyardFeature extends Feature<SimpleBlockConfiguration> {
    private record Vine(Supplier<? extends Block> crop, Supplier<? extends Block> trellis) {}
    private static final TagKey<Block> TURF = TagKey.create(Registries.BLOCK, EOTPCore.id("fruit_grass"));

    private final Vine[] vines;

    static void register(DeferredRegister<Feature<?>> features, Supplier<Item> kyoho, Supplier<Item> muscat) {
        var common = new Vine(ModBlocks.GRAPE_CROP, ModBlocks.GRAPEVINE_TRELLIS);
        var purple = variety("kyoho", kyoho);
        var green = variety("shine_muscat", muscat);
        features.register("grape_arbor", () -> new VineyardFeature(common, purple, green));
    }

    private static Vine variety(String id, Supplier<Item> fruit) {
        GrowPerTickProbability growth = (state, level, pos, random) -> .25F;
        // Tavern's default wild-crop XYZ offset can detach a bunch from this fixed crossbar.
        var crop = EOTPCore.BLOCKS.register(id + "_crop", () -> new GrapeCropBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission()
                        .randomTicks().instabreak().sound(SoundType.CROP).pushReaction(PushReaction.DESTROY),
                growth, () -> fruit.get().getDefaultInstance()));
        var trellis = EOTPCore.BLOCKS.register(id + "_trellis",
                () -> new GrapevineTrellisBlock(growth, () -> crop.get().defaultBlockState()));
        return new Vine(crop, trellis);
    }

    private VineyardFeature(Vine... vines) {
        super(SimpleBlockConfiguration.CODEC);
        this.vines = vines;
    }

    @Override
    public boolean place(FeaturePlaceContext<SimpleBlockConfiguration> context) {
        var random = context.random();
        var level = context.level();
        BlockPos root = context.origin();
        var selected = context.config().toPlace().getState(random, root);
        Vine vine = null;
        for (Vine v : vines) if (selected.is(v.crop().get())) { vine = v; break; }
        if (vine == null) return false;

        boolean eastWest = random.nextBoolean();
        Direction axis = eastWest ? Direction.EAST : Direction.SOUTH;
        // Check both posts and the entire headroom before writing anything. No partial rows on slopes.
        for (int i = -2; i <= 2; ++i) {
            BlockPos p = root.relative(axis, i);
            if (!level.ensureCanWrite(p) || !level.getBlockState(p.below()).is(TURF)) return false;
            for (int h = 0; h <= 2; ++h) {
                var state = level.getBlockState(p.above(h));
                if (!state.isAir()) return false;
            }
        }

        var stem = vine.trellis().get().defaultBlockState()
                .setValue(GrapevineTrellisBlock.AGE, GrapevineTrellisBlock.MAX_AGE)
                .setValue(ITrellis.TYPE, TrellisType.SINGLE);
        var corner = stem.setValue(ITrellis.TYPE,
                eastWest ? TrellisType.CROSS_EAST_WEST : TrellisType.CROSS_NORTH_SOUTH);
        var rail = stem.setValue(ITrellis.TYPE, eastWest ? TrellisType.EAST_WEST : TrellisType.NORTH_SOUTH);
        for (int i = -2; i <= 2; ++i) {
            BlockPos p = root.relative(axis, i);
            if (Math.abs(i) == 2) {
                setBlock(level, p, stem);
                setBlock(level, p.above(), stem);
                setBlock(level, p.above(2), corner);
            } else {
                setBlock(level, p.above(2), rail);
                // One ripe bunch in the middle. Side bunches mature naturally like planted Tavern vines.
                int age = i == 0 ? GrapeCropBlock.MAX_AGE : 2 + random.nextInt(4);
                setBlock(level, p.above(), selected.setValue(GrapeCropBlock.AGE, age));
            }
        }
        return true;
    }
}
