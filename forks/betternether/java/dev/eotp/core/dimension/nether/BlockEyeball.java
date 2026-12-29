package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;


import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BlockEyeball extends BlockEyeBase {
    public BlockEyeball() {
        super(Properties.ofFullCopy(Blocks.NETHER_WART)
                .mapColor(MapColor.COLOR_BROWN)
                .sound(SoundType.SLIME_BLOCK)
                .strength(0.5F, 0.5F)
                .randomTicks()
        );
    }

    @OnlyIn(Dist.CLIENT)
    public void animateTick(BlockState state, Level world, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) == 0) {
            double x = pos.getX() + random.nextDouble();
            double y = pos.getY() + random.nextDouble() * 0.3;
            double z = pos.getZ() + random.nextDouble();
            world.addParticle(ParticleTypes.DRIPPING_WATER, x, y, z, 0, 0, 0);
        }
    }

    @Override
    public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (random.nextInt(64) == 0) {
            BlockPos down = pos.below();
            for(int distance = 1; distance < 64 && world.isEmptyBlock(down); distance++) down = down.below();
            BlockState target = world.getBlockState(down);
            if (target.is(Blocks.CAULDRON)) {
                world.setBlockAndUpdate(down, Blocks.WATER_CAULDRON.defaultBlockState());
            } else if (target.is(Blocks.WATER_CAULDRON) && target.getValue(LayeredCauldronBlock.LEVEL)<3) {
                world.setBlockAndUpdate(down, target.cycle(LayeredCauldronBlock.LEVEL));
            }
        }
    }

}
