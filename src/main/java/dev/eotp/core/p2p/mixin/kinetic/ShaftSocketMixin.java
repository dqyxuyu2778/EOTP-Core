package dev.eotp.core.p2p.mixin.kinetic;

import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import dev.eotp.core.p2p.ShaftLink;
import dev.eotp.core.p2p.ShaftSocket;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SimpleKineticBlockEntity.class, remap = false)
abstract class ShaftSocketMixin extends KineticBlockEntity implements ShaftSocket {
    @Unique private ShaftLink eotp$link;
    @Unique private BlockPos eotp$staleSource;

    protected ShaftSocketMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state); }
    @Override public ShaftLink eotp$shaftLink() { return eotp$link; }
    @Override public void eotp$shaftLink(ShaftLink link) {
        // A chunk may serialize a detached shaft after it stopped ticking, but before
        // Create had a chance to clear the remote source. Remember only that exact source.
        eotp$staleSource = link == null && eotp$link != null && eotp$link.ownsSource(this) ? source : null;
        eotp$link = link;
    }

    @Inject(method = "addPropagationLocations", at = @At("RETURN"))
    private void eotp$neighbor(IRotate block, BlockState state, List<BlockPos> old,
                               CallbackInfoReturnable<List<BlockPos>> cir) {
        if (eotp$link == null) return;
        BlockPos to = eotp$link.neighbor(this);
        if (to != null && !cir.getReturnValue().contains(to)) cir.getReturnValue().add(to);
    }

    @Override public float propagateRotationTo(KineticBlockEntity other, BlockState a, BlockState b,
                                               BlockPos diff, boolean axes, boolean gears) {
        float modifier = eotp$link == null ? 0 : eotp$link.modifier(this, other);
        return modifier != 0 ? modifier : super.propagateRotationTo(other, a, b, diff, axes, gears);
    }

    // A non-local Create source in a save must never keep turning when the other chunk is unloaded.
    // Keep Create's normal network accounting through initialize(), then require a fresh live pair.
    @Override protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (!clientPacket && source != null && (source.equals(eotp$staleSource) || (eotp$link != null && eotp$link.ownsSource(this))))
            tag.putBoolean("EotpKineticP2P", true);
    }
    @Override protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (!clientPacket) eotp$staleSource = tag.getBoolean("EotpKineticP2P") ? source : null;
    }
    @Override public void initialize() {
        super.initialize();
        if (eotp$staleSource != null && eotp$staleSource.equals(source)
                && eotp$link == null && !level.isClientSide) ShaftLink.release(this);
        eotp$staleSource = null;
    }
}
