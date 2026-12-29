package dev.eotp.core.dimension.ecology.nativeblocks;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

import net.minecraft.world.level.block.state.BlockBehaviour;

public class UmbrellaTreeClusterBlock extends Block {
    public static final BooleanProperty NATURAL = dev.eotp.core.dimension.ecology.BlocksHelper.NATURAL;

    public UmbrellaTreeClusterBlock() {
        super(BlockBehaviour.Properties
                .ofFullCopy(Blocks.NETHER_WART_BLOCK)
                .mapColor(MapColor.COLOR_PURPLE)
                .lightLevel((bs) -> 15)
        );
        registerDefaultState(stateDefinition.any().setValue(NATURAL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(NATURAL);
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level world,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult blockHitResult
    ) {
        if (stack.getItem() == Items.GLASS_BOTTLE) {
            if (!world.isClientSide) {
                var juice = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/umbrella_cluster_juice"));
                player.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(stack,player,new ItemStack(juice)));
                world.playSound(null,pos,SoundEvents.BOTTLE_FILL,SoundSource.BLOCKS,1,1);
                world.setBlockAndUpdate(pos,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/umbrella_tree_cluster_empty")).defaultBlockState().setValue(NATURAL,state.getValue(NATURAL)));
            }
            return ItemInteractionResult.SUCCESS;
        }
        return ItemInteractionResult.FAIL;
    }
}
