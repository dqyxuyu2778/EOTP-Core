package dev.eotp.core.machine;
import dev.eotp.core.MissionContent;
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
public final class EnvironmentReformerBlock extends BaseEntityBlock {
 public EnvironmentReformerBlock(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));}
 @Override protected MapCodec<? extends BaseEntityBlock> codec(){return simpleCodec(p->new EnvironmentReformerBlock());}
 @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
 @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new EnvironmentReformerEntity(p,s);}
 @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide?null:createTickerHelper(t,MissionContent.REFORMER_ENTITY.get(),EnvironmentReformerEntity::tick);}
 @Override public void setPlacedBy(Level l,BlockPos p,BlockState s,LivingEntity e,ItemStack stack){if(e instanceof Player player&&l.getBlockEntity(p) instanceof EnvironmentReformerEntity b)b.setOwner(player);}
 @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit){if(!l.isClientSide&&l.getBlockEntity(p) instanceof EnvironmentReformerEntity b)appeng.menu.MenuOpener.open(MissionContent.MACHINE_MENU.get(),player,appeng.menu.locator.MenuLocators.forBlockEntity(b));return InteractionResult.sidedSuccess(l.isClientSide);}
}
