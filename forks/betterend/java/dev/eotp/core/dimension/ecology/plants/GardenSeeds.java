package dev.eotp.core.dimension.ecology.plants;

import dev.eotp.core.dimension.ecology.BlocksHelper;
import dev.eotp.core.dimension.ecology.nativeblocks.EndGarden;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class GardenSeeds {
    private static boolean amber(BlockState soil) {
        return soil.is(BuiltInRegistries.BLOCK.get(ResourceLocation.parse("betterend:betterend/basic/amber_moss")));
    }
    private static final TagKey<Block> MOSS = TagKey.create(Registries.BLOCK, ResourceLocation.parse("betterend:betterend/survives_on/moss_or_mycelium"));
    public static Block blueVine() {
        return new EndGarden.LandSeed(Properties.ofFullCopy(Blocks.WHEAT).ignitedByLava(), s -> s.is(MOSS), new BlueVineSeedBlockGrowth()::growAdult);
    }
    public static Block lanceleaf() {
        return new EndGarden.LandSeed(Properties.ofFullCopy(Blocks.WHEAT).sound(SoundType.HARD_CROP), GardenSeeds::amber, new LanceleafSeedBlockGrowth()::growAdult);
    }
    public static Block glowingPillar() {
        return new EndGarden.LandSeed(Properties.ofFullCopy(Blocks.WHEAT).lightLevel(s -> 3+3*s.getValue(BlockStateProperties.AGE_3)), GardenSeeds::amber, new GlowingPillarSeedBlockGrowth()::growAdult);
    }
    public static Block lily() {
        return new EndGarden.WaterSeed(s -> s.is(BlocksHelper.END_STONES), new EndLilySeedBlockGrowth()::grow);
    }
    public static Block lotus() {
        return new EndGarden.WaterSeed(s -> s.is(BlocksHelper.END_STONES), new EndLotusSeedBlockGrowth()::grow);
    }
}
