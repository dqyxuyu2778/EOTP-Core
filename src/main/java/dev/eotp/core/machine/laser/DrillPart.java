package dev.eotp.core.machine.laser;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import java.util.List;
import dev.eotp.core.machine.tank.ZaniteTank;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

final class DrillPart extends Block implements EntityBlock {
    DrillPart(Properties properties) { super(properties); }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new Member(pos,state); }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx) {
        return level.getBlockEntity(pos) instanceof Member member && member.original!=null
                ? member.original.getShape(level,pos,ctx) : Shapes.block();
    }
    @Override protected List<ItemStack> getDrops(BlockState state,LootParams.Builder loot) {
        if(!(loot.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof Member member) || member.original==null)
            return List.of();
        var original=member.original;
        loot.withParameter(LootContextParams.BLOCK_STATE,original);
        var data=member.materialData();
        if(data!=null && original.getBlock() instanceof EntityBlock material){
            var be=material.newBlockEntity(member.getBlockPos(),original);
            if(be!=null){
                be.loadWithComponents(data,loot.getLevel().registryAccess());
                loot.withParameter(LootContextParams.BLOCK_ENTITY,be);
            }
        }
        return original.getDrops(loot);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,
            Player player,InteractionHand hand,BlockHitResult hit){
        if(level.getBlockEntity(pos) instanceof Member m && m.reservoir!=null && FluidUtil.getFluidHandler(stack).isPresent()){
            if(level.isClientSide || FluidUtil.interactWithFluidHandler(player,hand,m.reservoir))
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if(player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof Member member && member.owner()!=null)
            BlockUIMenuType.openUI(server,member.anchor);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void onRemove(BlockState old,Level level,BlockPos pos,BlockState next,boolean piston) {
        if(!old.is(next.getBlock()) && level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof Member member){
            var owner=member.owner();
            if(owner!=null)owner.disassemble(server,pos);
        }
        super.onRemove(old,level,pos,next,piston);
    }

    static final class Member extends BlockEntity {
        private BlockPos anchor;
        BlockState original;
        private CompoundTag savedEntity;
        FluidTank reservoir;
        private void initReservoir(HolderLookup.Provider registries, CompoundTag data){
            if(original==null || !(original.getBlock() instanceof ZaniteTank)){reservoir=null;return;}
            reservoir=new FluidTank(DrillEntity.CAPACITY){
                @Override protected void onContentsChanged(){
                    setChanged();
                    if(level instanceof ServerLevel server)
                        server.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);
                }
            };
            if(data!=null)reservoir.readFromNBT(registries,data);
        }
        private CompoundTag materialData(){
            if(reservoir==null)return savedEntity;
            var data=savedEntity!=null?savedEntity.copy():new CompoundTag();
            data.put("Tank",reservoir.writeToNBT(level.registryAccess(),new CompoundTag()));return data;
        }
        Member(BlockPos pos,BlockState state){super(FluidLaserDrill.MEMBER.get(),pos,state);}
        boolean belongsTo(BlockPos pos){return pos.equals(anchor);}
        DrillEntity owner(){
            return level!=null && anchor!=null && level.hasChunkAt(anchor) && level.getBlockEntity(anchor) instanceof DrillEntity drill ? drill : null;
        }
        void bind(BlockPos origin,BlockState before,CompoundTag data){
            anchor=origin.immutable();original=before;savedEntity=data;
            initReservoir(level.registryAccess(),data==null?null:data.getCompound("Tank"));setChanged();
        }
        void restore(ServerLevel world){
            if(original==null)return;
            var data=materialData();
            world.setBlock(worldPosition,original,Block.UPDATE_CLIENTS);
            var be=world.getBlockEntity(worldPosition);
            if(data!=null && be!=null){
                be.loadWithComponents(data,world.registryAccess());be.setChanged();
            }
        }
        @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){
            super.saveAdditional(tag,registries);
            if(anchor!=null)tag.putLong("Anchor",anchor.asLong());
            if(original!=null)tag.put("Original",NbtUtils.writeBlockState(original));
            if(savedEntity!=null)tag.put("OriginalEntity",savedEntity);
            if(reservoir!=null)tag.put("Tank",reservoir.writeToNBT(registries,new CompoundTag()));
        }
        @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){
            super.loadAdditional(tag,registries);
            anchor=tag.contains("Anchor")?BlockPos.of(tag.getLong("Anchor")):null;
            original=tag.contains("Original")?NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK),tag.getCompound("Original")):null;
            savedEntity=tag.contains("OriginalEntity")?tag.getCompound("OriginalEntity"):null;
            var previous = reservoir;
            initReservoir(registries,tag.getCompound("Tank"));
            if (previous != reservoir && level instanceof ServerLevel) invalidateCapabilities();
        }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){
            var tag=saveWithoutMetadata(registries);tag.remove("OriginalEntity");return tag;
        }
        @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
