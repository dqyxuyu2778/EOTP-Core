package dev.eotp.core.dimension.ecology.nativeblocks;
import dev.eotp.core.dimension.ecology.PlantStates;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;


import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import com.google.common.collect.Lists;

import java.util.Collections;
import java.util.List;

public class HydraluxBlock extends Block {

    public static final net.minecraft.world.level.block.state.properties.Property<String> SHAPE = PlantStates.HYDRALUX;

    public HydraluxBlock() {
        super(
                Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.SEAGRASS)
                        .lightLevel((state) -> state.getValue(SHAPE).startsWith("flower") ? 15 : 0)
        );
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(SHAPE);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        BlockState down = world.getBlockState(pos.below());
        String shape = state.getValue(SHAPE);
        if (shape.equals("flower_big_top") || shape.equals("flower_small_top")) {
            return down.is(this);
        } else if (shape.equals("roots")) {
            return down.is(EndGarden.block("betterend:betterend/basic/sulphuric_rock")) && world.getBlockState(pos.above()).is(this);
        } else {
            return down.is(this) && world.getBlockState(pos.above()).is(this);
        }
    }




    @Override protected net.minecraft.world.level.material.FluidState getFluidState(BlockState state){return net.minecraft.world.level.material.Fluids.WATER.getSource(false);}
    @Override protected BlockState updateShape(BlockState state,net.minecraft.core.Direction side,BlockState neighbor,net.minecraft.world.level.LevelAccessor level,BlockPos pos,BlockPos adjacent){
        if(!canSurvive(state,level,pos))level.scheduleTick(pos,this,1);
        return state;
    }
    @Override protected void tick(BlockState state,net.minecraft.server.level.ServerLevel level,BlockPos pos,RandomSource random){
        if(!canSurvive(state,level,pos))level.destroyBlock(pos,true);
    }
    @Override
    @OnlyIn(Dist.CLIENT)
    public ItemStack getCloneItemStack(LevelReader levelReader, BlockPos blockPos, BlockState blockState) {
        return new ItemStack(EndGarden.block("betterend:betterend/hydralux_sapling"));
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        String shape = state.getValue(SHAPE);
        if (shape.equals("flower_big_bottom") || shape.equals("flower_small_bottom")) {
            return Lists.newArrayList(new ItemStack(
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/basic/hydralux_petal")),
                    1 + builder.getLevel().random.nextInt(4)
            ));
        } else if (shape.equals("roots")) {
            return Lists.newArrayList(new ItemStack(
                    EndGarden.block("betterend:betterend/hydralux_sapling"),
                    1 + builder.getLevel().random.nextInt(2)
            ));
        }
        return Collections.emptyList();
    }
}
