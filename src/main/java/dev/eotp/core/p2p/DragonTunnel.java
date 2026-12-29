package dev.eotp.core.p2p;

import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.*;
import appeng.api.parts.*;
import appeng.items.parts.PartModels;
import appeng.parts.p2p.P2PModels;
import com.iafenvoy.iceandfire.api.DragonBreathReceiver;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.item.block.entity.DragonForgeInputBlockEntity;
import com.iafenvoy.iceandfire.util.DragonTypeProvider;
import dev.eotp.core.EOTPCore;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Actual contact only, without synthesizing dragons, invoking an attack, or accessing ME breath storage. */
public final class DragonTunnel extends DirectTunnel<DragonTunnel> {
    public static final String ID = "dragon_breath_p2p_tunnel";
    private static final P2PModels MODELS = new P2PModels(EOTPCore.id("part/p2p/" + ID));
    private static final Direction[] SIDES = Direction.values();
    private static final TickingRequest PULSE = new TickingRequest(1, 1, false);
    private Receiver receiver;

    static void register() { TunnelParts.add(ID, DragonTunnel.class, DragonTunnel::new); }
    public DragonTunnel(IPartItem<?> item) { super(item); }

    @PartModels public static List<IPartModel> getModels() { return MODELS.getModels(); }
    @Override public IPartModel getStaticModels() { return MODELS.getModel(isPowered(), isActive()); }

    @Override public TickingRequest getTickingRequest(IGridNode node) { return PULSE; }

    @Override public TickRateModulation tickingRequest(IGridNode node, int elapsed) {
        if (!isOutput() && getLevel() instanceof ServerLevel level && getFrequency() != 0
                && Math.floorMod(level.getGameTime() + getBlockEntity().getBlockPos().asLong(), 20) == 0
                && view(getBlockEntity()) instanceof Receiver contact && contact == receiver) {
            DragonBreathReceiver.request(contact);
        }
        return TickRateModulation.SAME;
    }

    /** Only IAF's receiver lookups see this facade. The actual cable remains an ordinary cable everywhere else. */
    public static BlockEntity view(BlockEntity block) {
        if (!(block instanceof IPartHost host) || !(block.getLevel() instanceof ServerLevel)
                || block.isRemoved() || block instanceof DragonBreathReceiver) return block;
        for (Direction side : SIDES) {
            if (host.getPart(side) instanceof DragonTunnel in && !in.isOutput() && in.paired() != null) {
                if (in.receiver == null || in.receiver.host != block) in.receiver = new Receiver(block);
                return in.receiver;
            }
        }
        return block;
    }

    /** Same position and type as the cable, never added to a level, a chunk or the BE registry. */
    private static final class Receiver extends BlockEntity implements DragonBreathReceiver {
        private final BlockEntity host;
        private final BreathPulse hits = new BreathPulse();

        Receiver(BlockEntity host) {
            super(host.getType(), host.getBlockPos(), host.getBlockState());
            this.host = host;
            setLevel(host.getLevel());
        }

        private BlockEntity destination(DragonBaseEntity dragon) {
            if (host.isRemoved() || !(level instanceof ServerLevel world) || dragon.level() != world
                    || !dragon.isAlive() || dragon.isModelDead() || !world.isLoaded(worldPosition)
                    || world.getBlockEntity(worldPosition) != host) return null;
            // IAF targets a position, not a face. Choose one matching endpoint even on a multipart bus.
            for (Direction side : SIDES) {
                if (!(((IPartHost)host).getPart(side) instanceof DragonTunnel input) || input.isOutput()) continue;
                DragonTunnel output = input.paired();
                if (output == null) continue;
                BlockEntity tile = output.adjacent();
                if (tile == null || tile.isRemoved() || tile instanceof IPartHost) continue;
                if (tile instanceof DragonForgeInputBlockEntity forge) {
                    if (forge.getBlockState().getBlock() instanceof DragonTypeProvider provider
                            && provider.getDragonType() == dragon.dragonType
                            && forgeLoaded(forge) && forge.isAssembled()) return forge;
                } else if (tile instanceof DragonBreathReceiver port && port.wantsBreath(dragon)) return tile;
            }
            return null;
        }

        // The core can lie one block behind its aperture and checks the surrounding shell.
        // Don't force-load the other side of a chunk border to validate the multiblock.
        private static boolean forgeLoaded(DragonForgeInputBlockEntity forge) {
            if (!(forge.getLevel() instanceof ServerLevel level)) return false;
            var pos = forge.getBlockPos();
            int x = pos.getX(), z = pos.getZ();
            for (int cx = (x - 2) >> 4; cx <= (x + 2) >> 4; cx++) {
                for (int cz = (z - 2) >> 4; cz <= (z + 2) >> 4; cz++) {
                    if (!level.getChunkSource().hasChunk(cx, cz)) return false;
                }
            }
            return true;
        }

        @Override public boolean wantsBreath(DragonBaseEntity dragon) { return destination(dragon) != null; }

        @Override public void onBreathContact(DragonBaseEntity dragon) {
            BlockEntity tile = destination(dragon);
            if (tile == null || !hits.first(level.getGameTime(), dragon.getId())) return;
            if (tile instanceof DragonForgeInputBlockEntity forge) forge.onHitWithFlame(dragon);
            else if (tile instanceof DragonBreathReceiver port) port.onBreathContact(dragon);
        }
    }
}
