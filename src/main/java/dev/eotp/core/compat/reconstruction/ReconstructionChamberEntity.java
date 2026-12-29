package dev.eotp.core.compat.reconstruction;

import appeng.api.inventories.InternalInventory;
import appeng.blockentity.AEBaseBlockEntity;
import de.ellpeck.actuallyadditions.api.ActuallyAdditionsAPI;
import de.ellpeck.actuallyadditions.api.internal.IAtomicReconstructor;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class ReconstructionChamberEntity extends AEBaseBlockEntity {
    private static final Direction[] FACES = Direction.values();
    static final int FLASH_TICKS = 30;
    final ChamberContents contents = new ChamberContents(this::contentsChanged);
    private int retryTicks;
    private ItemStack shown = ItemStack.EMPTY;
    private ItemStack projected = ItemStack.EMPTY;
    private long pulseStart;

    ReconstructionChamberEntity(BlockPos pos, BlockState state) {
        super(ReconstructionChamber.ENTITY.get(), pos, state);
    }

    private void contentsChanged() {
        if (!(level instanceof ServerLevel) || isRemoved()) return;
        // AE2 marks the chunk immediately and coalesces vanilla setChanged(), including comparators.
        saveChanges();
        var next = contents.display();
        if (!ItemStack.matches(shown, next)) {
            shown = next;
            markForClientUpdate();
        }
    }

    public void onLaser(IAtomicReconstructor emitter) {
        if (!(level instanceof ServerLevel server) || isRemoved() || emitter.getWorldObject() != server
                || emitter.getLens() != ActuallyAdditionsAPI.lensDefaultConversion) return;
        var made = contents.convert(emitter, server.registryAccess());
        if (made.isEmpty()) return;
        projected = made;
        pulseStart = server.getGameTime();
        exportToNeighbours();
        retryTicks = 20;
        markForClientUpdate();
    }

    void retryExport() {
        if (contents.count(ChamberContents.OUTPUT) == 0) return;
        if (--retryTicks <= 0) {
            retryTicks = 20;
            exportToNeighbours();
        }
    }

    private void exportToNeighbours() {
        if (!(level instanceof ServerLevel server)) return;
        for (Direction side : FACES) {
            if (contents.count(ChamberContents.OUTPUT) == 0 || isRemoved()) break;
            var neighbour = worldPosition.relative(side);
            if (server.getChunkSource().getChunkNow(neighbour.getX() >> 4, neighbour.getZ() >> 4) != null) {
                contents.eject(InternalInventory.wrapExternal(server, neighbour, side.getOpposite()));
            }
        }
    }

    @Override public void loadTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadTag(tag, registries);
        contents.load(tag, registries);
        shown = contents.display();
        retryTicks = 1;
    }

    @Override public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        contents.save(tag, registries);
    }

    @Override public void addAdditionalDrops(Level level, BlockPos pos, List<ItemStack> drops) {
        super.addAdditionalDrops(level, pos, drops);
        contents.addDrops(drops);
    }

    @Override public void clearContent() {
        super.clearContent();
        contents.clear();
    }

    @Override protected void writeToStream(RegistryFriendlyByteBuf buffer) {
        super.writeToStream(buffer);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, shown);
        boolean active = level != null && !projected.isEmpty() && level.getGameTime() - pulseStart < FLASH_TICKS;
        buffer.writeBoolean(active);
        if (active) {
            ItemStack.STREAM_CODEC.encode(buffer, projected);
            buffer.writeLong(pulseStart);
        }
    }

    @Override protected boolean readFromStream(RegistryFriendlyByteBuf buffer) {
        boolean redraw = super.readFromStream(buffer);
        var next = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
        redraw |= !ItemStack.matches(next, shown);
        shown = next;
        if (buffer.readBoolean()) {
            projected = ItemStack.STREAM_CODEC.decode(buffer);
            pulseStart = buffer.readLong();
            return true;
        }
        projected = ItemStack.EMPTY;
        return redraw;
    }

    ItemStack displayed() { return shown; }
    ItemStack projection() { return projected; }
    float projectionProgress(float partial) {
        if (projected.isEmpty() || level == null) return 1F;
        return Math.clamp((level.getGameTime() - pulseStart + partial) / FLASH_TICKS, 0F, 1F);
    }
}
