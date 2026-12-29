package dev.eotp.core.packaged;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.MapColor;
import thelm.packagedauto.block.BaseBlock;
import thelm.packagedauto.block.entity.BaseBlockEntity;
public final class InfusionCrafterBlock extends BaseBlock {
    public InfusionCrafterBlock(){super(BlockBehaviour.Properties.of().requiresCorrectToolForDrops().strength(10,15).mapColor(MapColor.METAL).sound(SoundType.METAL));}
    public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new InfusionCrafterEntity(pos,state);}
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return type==PackagedInfusionContent.ENTITY.get()?BaseBlockEntity::tick:null;}
}
