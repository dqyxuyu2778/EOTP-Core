package dev.eotp.core.packaged.machines;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.MapColor;
import thelm.packagedauto.block.BaseBlock;
import thelm.packagedauto.block.entity.BaseBlockEntity;
public final class MachineCrafterBlock extends BaseBlock {
    public final MachineKind kind;
    public MachineCrafterBlock(MachineKind kind){super(BlockBehaviour.Properties.of().requiresCorrectToolForDrops().strength(10,15).mapColor(MapColor.METAL).sound(SoundType.METAL));this.kind=kind;}
    public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!state.is(next.getBlock())&&level.getBlockEntity(pos) instanceof MachineCrafterEntity be)be.dropPending();
        super.onRemove(state,level,pos,next,moving);
    }
    public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineCrafterEntity(pos,state);}
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return type==PackagedMachinesContent.ENTITY.get()?BaseBlockEntity::tick:null;}
}
