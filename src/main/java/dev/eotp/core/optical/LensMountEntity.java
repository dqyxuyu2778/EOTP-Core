package dev.eotp.core.optical;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class LensMountEntity extends BlockEntity {
    private ItemStack lens = ItemStack.EMPTY;

    public LensMountEntity(BlockPos pos,BlockState state) { super(OpticalContent.HOLDERS.get(),pos,state); }
    public ItemStack lens() { return lens; }
    ItemStack replace(ItemStack next) {
        var old = lens;
        lens = next;
        setChanged();
        if(level != null) level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);
        return old;
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag,provider);
        if(!lens.isEmpty()) tag.put("Lens",lens.save(provider));
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag,provider);
        var saved = ItemStack.parseOptional(provider,tag.getCompound("Lens"));
        lens = saved.getItem() instanceof MountedLens ? saved.copyWithCount(1) : ItemStack.EMPTY;
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        return saveWithoutMetadata(provider);
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
