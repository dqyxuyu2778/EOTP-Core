package dev.eotp.core.dimension.eden.blocks;

import com.google.common.collect.Maps;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;


import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class TexturedTerrainBlock extends GrassBlock {
	public TexturedTerrainBlock() {
		super(BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK));
	}
	
	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
		ItemStack tool = builder.getParameter(LootContextParams.TOOL);
		if (tool == null || !EnchantmentHelper.getEnchantmentsForCrafting(tool).keySet().stream().anyMatch(enchantment -> enchantment.is(Enchantments.SILK_TOUCH))) {
			return Collections.singletonList(new ItemStack(Blocks.DIRT));
		}
		return Collections.singletonList(new ItemStack(this));
	}
	
@Override
    public void performBonemeal(ServerLevel serverLevel, RandomSource randomSource, BlockPos blockPos, BlockState blockState) {
        super.performBonemeal(serverLevel, randomSource, blockPos, blockState);
		if (isValidBonemealTarget(serverLevel, blockPos, blockState)) {
			for (Direction direction : Direction.values()) {
				Boolean spread = false;
				BlockPos nearby = blockPos.relative(direction);
				spread = serverLevel.getBlockState(nearby).is(dev.eotp.core.dimension.eden.EdenFlora.EDEN_GRASS.get()) && serverLevel.getBlockState(nearby.above()).isAir();
				if (spread) {
					if (serverLevel.getBiome(nearby).is(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,dev.eotp.core.dimension.eden.EdenDevices.id("mycotic_forest"))) || serverLevel.getBiome(nearby).is(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,dev.eotp.core.dimension.eden.EdenDevices.id("old_mycotic_forest")))) {
						serverLevel.setBlock(nearby.above(), dev.eotp.core.dimension.eden.EdenFlora.MYCOTIC_GRASS.get().defaultBlockState(), 2);
					}
					break;
				}
			}
		}
    }
}
