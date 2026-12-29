package dev.eotp.core.machine.tank;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public final class ZaniteTankEntity extends BlockEntity {
    final FluidTank storage = new FluidTank(ZaniteTank.CAPACITY) {
        @Override protected void onContentsChanged() {
            setChanged();
            if (level != null && !level.isClientSide)
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    };
    ZaniteTankEntity(BlockPos pos, BlockState state) { super(ZaniteTank.TYPE.get(), pos, state); }
    @Override protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        storage.setFluid(input.getOrDefault(ZaniteTank.CONTENT.get(), SimpleFluidContent.EMPTY).copy());
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (!storage.isEmpty()) builder.set(ZaniteTank.CONTENT.get(), SimpleFluidContent.copyOf(storage.getFluid()));
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.put("Tank", storage.writeToNBT(lookup, new CompoundTag()));
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        storage.readFromNBT(lookup, tag.getCompound("Tank"));
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup) { return saveWithoutMetadata(lookup); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
