package dev.eotp.core.compat.largejar;

import java.util.List;
import com.hollingsworth.arsnouveau.api.client.ITooltipProvider;
import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import net.minecraft.network.chat.Component;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class JarPart extends BlockEntity implements ITooltipProvider {
    BlockState original;
    JarPart(BlockPos pos, BlockState state) { super(LargeJar.PART.get(),pos,state); }
    void remember(BlockState state) { original=state; setChanged(); }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag,lookup);
        if (original!=null) tag.put("original",NbtUtils.writeBlockState(original));
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag,lookup);
        if (tag.contains("original")) original=NbtUtils.readBlockState(lookup.lookupOrThrow(Registries.BLOCK),tag.getCompound("original"));
    }
    private BlockPos controllerPos() {
        return worldPosition.subtract(LargeJar.offset(getBlockState().getValue(JarPartBlock.INDEX)));
    }

    @Override public void getTooltip(List<Component> lines) {
        if (level == null || isRemoved()) return;
        BlockPos center = controllerPos();
        if (level.hasChunkAt(center) && level.getBlockEntity(center) instanceof JarController jar) {
            jar.getTooltip(lines);
        }
    }

    private BlockCapabilityCache<ISourceCap, Direction> ownerPort;

    // Point every face at the actual Ars jar storage. If the owner's chunk unloads,
    // NeoForge invalidates cached capability handles on this part as well.
    ISourceCap sourcePort() {
        if (isRemoved() || level==null) return null;
        BlockPos center=controllerPos();
        if (level instanceof ServerLevel server) {
            if (ownerPort==null) {
                ownerPort=BlockCapabilityCache.create(CapabilityRegistry.SOURCE_CAPABILITY,server,center,null,
                        ()->!isRemoved(),this::invalidateCapabilities);
            }
            // Avoid forwarding to another proxy in a malformed or edited structure.
            if (server.hasChunkAt(center) && server.getBlockEntity(center) instanceof JarPart) return null;
            ISourceCap storage=ownerPort.getCapability();
            return storage!=null && server.getBlockEntity(center) instanceof JarController ? storage : null;
        }
        return level.hasChunkAt(center) && level.getBlockEntity(center) instanceof JarController jar
                ? jar.getSourceStorage() : null;
    }
}
