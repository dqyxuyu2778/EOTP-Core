package dev.eotp.core.dimension.machine;

import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class EternalPedestal extends EndPedestal {
    public static final BooleanProperty ACTIVATED=dev.eotp.core.dimension.end.RunedFlavolite.ACTIVATED;
    EternalPedestal() {
        super(Blocks.BEDROCK,false);
        registerDefaultState(defaultBlockState().setValue(ACTIVATED,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(ACTIVATED);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new EternalPedestalEntity(pos,state);}
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit){
        var result=super.useItemOn(stack,state,world,pos,player,hand,hit);
        if (!world.isClientSide && result.consumesAction()) checkRitual(world,player,pos);
        return result;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit){
        var result=super.useWithoutItem(state,world,pos,player,hit);
        if (!world.isClientSide && result.consumesAction()) checkRitual(world,player,pos);
        return result;
    }
    public void checkRitual(Level sourceLevel, Player player, BlockPos pos) {
        BlockEntity blockEntity = sourceLevel.getBlockEntity(pos);
        if (blockEntity instanceof EternalPedestalEntity pedestal) {
            BlockState updatedState = sourceLevel.getBlockState(pos);
            if (pedestal.item().isEmpty()) {
                if (pedestal.hasRitual()) {
                    EternalRitual ritual = pedestal.getRitual();
                    if (ritual.willActivate()) {
                        ritual.cancelActivation();
                    }
                    if (ritual.isActive()) {
                        if (ritual.getWorld() == null) ritual.setWorld(sourceLevel);
                        ResourceLocation targetWorld = ritual.getTargetWorldId();
                        int portalId;
                        if (targetWorld != null) {
                            portalId = EndPortals.getPortalIdByWorld(targetWorld);
                        } else {
                            portalId = EndPortals.getPortalIdByWorld(EndPortals.OVERWORLD_ID);
                        }
                        ritual.disablePortal(portalId);
                    }
                }
                sourceLevel.setBlockAndUpdate(pos, updatedState.setValue(ACTIVATED, false));
            } else {
                ItemStack itemStack = pedestal.item();
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(itemStack.getItem());
                if (EndPortals.isAvailableItem(id)) {
                    sourceLevel.setBlockAndUpdate(
                            pos,
                            updatedState.setValue(ACTIVATED, true)
                    );
                    if (pedestal.hasRitual() && pedestal.getRitual().getCenter() != null) {
                        if (pedestal.getRitual().getWorld() == null) pedestal.getRitual().setWorld(sourceLevel);
                        pedestal.getRitual().checkStructure(player);
                    } else {
                        EternalRitual ritual = new EternalRitual(sourceLevel, pos);
                        if (ritual.getCenter() != null) {
                            pedestal.linkRitual(ritual);
                            ritual.checkStructure(player);
                        } else {
                            pedestal.linkRitual(null);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof EternalPedestalEntity pedestal && pedestal.hasRitual()) {
            pedestal.getRitual().finishActivation();
        }
    }

}
