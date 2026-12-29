package dev.eotp.core.machine;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import dev.eotp.core.EOTPCore;
public final class EnvironmentExtractorBlock extends BaseEntityBlock {
    public static final MapCodec<EnvironmentExtractorBlock> CODEC=simpleCodec(p->new EnvironmentExtractorBlock());
    public EnvironmentExtractorBlock(){super(BlockBehaviour.Properties.of().strength(3.5f).sound(SoundType.METAL).requiresCorrectToolForDrops());}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new EnvironmentExtractorEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return level.isClientSide?null:createTickerHelper(type,EOTPCore.EXTRACTOR_ENTITY.get(),EnvironmentExtractorEntity::tick);}
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){if(placer instanceof Player p&&level.getBlockEntity(pos) instanceof EnvironmentExtractorEntity be)be.setOwner(p);}
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(stack.is(appeng.core.definitions.AEItems.SPEED_CARD.asItem())){
            if(!level.isClientSide&&level.getBlockEntity(pos) instanceof EnvironmentExtractorEntity be)be.insertCard(player,stack);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(!level.isClientSide&&level.getBlockEntity(pos) instanceof EnvironmentExtractorEntity be){
            if(player.isShiftKeyDown())be.interact(player);
            else appeng.menu.MenuOpener.open(EOTPCore.EXTRACTOR_MENU.get(),player,appeng.menu.locator.MenuLocators.forBlockEntity(be));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!state.is(next.getBlock())&&level.getBlockEntity(pos) instanceof EnvironmentExtractorEntity be)
            for(var stack:be.getUpgrades())if(!stack.isEmpty())popResource(level,pos,stack.copy());
        super.onRemove(state,level,pos,next,moving);
    }
}
