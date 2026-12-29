package dev.eotp.core.integration.stardust;

import hellfirepvp.astralsorcery.common.lib.FluidsAS;
import hellfirepvp.astralsorcery.common.lumen.ILumenHandler;
import hellfirepvp.astralsorcery.common.lumen.transfer.LumenNetworkHelper;
import hellfirepvp.astralsorcery.common.lumen.transfer.LumenNode;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.BlockEvent;

final class ResonatorEntity extends BlockEntity {
    private static final String KEY = "Stardust";
    private final ResonanceTank tank = new ResonanceTank(Resonance.STARDUST.get(), this::inventoryChanged);
    private int age;
    private boolean dirty;

    ResonatorEntity(BlockPos pos, BlockState state) { super(Resonance.TYPE.get(), pos, state); }
    ILumenHandler output() { return tank.output; }

    private void inventoryChanged() {
        dirty = true;
        setChanged();
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putInt(KEY, tank.amount());
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        tank.restore(tag.getInt(KEY));
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup) { return saveCustomOnly(lookup); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    void serverTick(ServerLevel server) {
        if (age == 0) ensureSource(server);
        if (++age >= CrystalCycle.PERIOD) {
            age = 0;
            CrystalCycle.check(CrystalCycle.PERIOD, worldPosition, new Batch(server),
                    () -> server.random.nextInt(CrystalCycle.SOURCE_ROLLS));
        }
        if (dirty) {
            dirty = false;
            server.getChunkSource().blockChanged(worldPosition);
        }
    }

    private void ensureSource(ServerLevel server) {
        var node = LumenNetworkHelper.getNode(server, worldPosition)
                .or(() -> LumenNetworkHelper.createNode(server, worldPosition, worldPosition.getCenter(),
                        LumenNode.ConnectionType.SOURCE)).orElse(null);
        if (node != null && (node.getProvidedLumenTypes().size() != 1
                || !node.getProvidedLumenTypes().contains(Resonance.STARDUST.get())))
            LumenNetworkHelper.setNodeProvidedLumenTypes(server, node, Set.of(Resonance.STARDUST.get()));
    }

    // Resolve block identities lazily, once the registries have been populated.
    private static final class Inputs {
        static final Block[] TYPES = CrystalCycle.MATURE.stream().map(ResourceLocation::parse)
                .map(id -> BuiltInRegistries.BLOCK.getOptional(id).orElse(null)).toArray(Block[]::new);
    }

    private final class Batch implements CrystalCycle.World {
        private final ServerLevel server;
        private BlockState starlight;
        private Batch(ServerLevel server) { this.server = server; }
        @Override public boolean roomFor(int n) { return tank.roomFor(n); }

        @Override public boolean hasSource(BlockPos p) {
            starlight = server.getBlockState(p);
            var fluid = starlight.getFluidState();
            return starlight.getBlock() instanceof LiquidBlock && fluid.isSource()
                    && fluid.is(FluidsAS.LIQUID_STARLIGHT.getSource().get());
        }

        private BlockState loaded(BlockPos p) {
            if (server.isOutsideBuildHeight(p)) return null;
            var chunk = server.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
            return chunk == null ? null : chunk.getBlockState(p);
        }

        @Override public String loadedMature(BlockPos p) {
            BlockState b = loaded(p);
            if (b != null && !b.isAir()) {
                for (int i = 0; i < Inputs.TYPES.length; i++)
                    if (b.getBlock() == Inputs.TYPES[i]) return CrystalCycle.MATURE.get(i);
            }
            return null;
        }

        private boolean mayBreak(BlockPos p, BlockState state) {
            if (state.hasBlockEntity() || state.getDestroySpeed(server, p) < 0
                    || !server.getWorldBorder().isWithinBounds(p)) return false;
            var machine = FakePlayerFactory.getMinecraft(server);
            return state.canEntityDestroy(server, p, machine)
                    && !NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(server, p, state, machine)).isCanceled();
        }

        private boolean validSource() {
            return !isRemoved() && server.getBlockEntity(worldPosition) == ResonatorEntity.this
                    && server.getBlockState(worldPosition.below()) == starlight;
        }

        @Override public boolean commitBatch(List<BlockPos> roots, int amount) {
            if (roots.size() != Inputs.TYPES.length || !validSource() || !tank.roomFor(amount)) return false;
            BlockState[] before = new BlockState[roots.size()];
            BlockState[] after = new BlockState[roots.size()];
            for (int i = 0; i < roots.size(); i++) {
                BlockPos p = roots.get(i);
                BlockState state = loaded(p);
                if (state == null || state.getBlock() != Inputs.TYPES[i] || !mayBreak(p, state)) return false;
                before[i] = state;
                after[i] = state.getFluidState().createLegacyBlock(); // Return water in waterlogged cells.
            }
            if (!validSource() || !roomFor(amount)) return false;
            // Defer neighbor updates until all four changes have been committed. Never call destroyBlock.
            int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
            boolean committed = CrystalCycle.commitAll(roots.size(), i -> {
                BlockPos p = roots.get(i);
                return loaded(p) == before[i] && server.setBlock(p, after[i], flags);
            }, i -> {
                BlockPos p = roots.get(i);
                if (loaded(p) == after[i]) server.setBlock(p, before[i], flags);
            }, () -> {
                if (!validSource()) return false;
                for (int i = 0; i < roots.size(); i++) if (loaded(roots.get(i)) != after[i]) return false;
                return tank.deposit(amount);
            });
            if (!committed) return false;
            for (int i = 0; i < roots.size(); i++) {
                BlockPos p = roots.get(i);
                server.updateNeighborsAt(p, before[i].getBlock());
                after[i].updateNeighbourShapes(server, p, Block.UPDATE_CLIENTS);
                server.blockEvent(worldPosition, getBlockState().getBlock(), CrystalCycle.eventId(i, p.getY() - worldPosition.getY()),
                        CrystalCycle.eventParam(p.getX() - worldPosition.getX(), p.getZ() - worldPosition.getZ()));
            }
            return true;
        }

        @Override public void consumeSourceIfUnchanged(BlockPos p) {
            if (validSource() && mayBreak(p, starlight) && validSource() && server.setBlock(p,
                    net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS))
                server.blockEvent(worldPosition, getBlockState().getBlock(), CrystalCycle.SOURCE_FLASH, 0);
        }
    }

    @Override public boolean triggerEvent(int id, int param) {
        if (id != CrystalCycle.SOURCE_FLASH && !CrystalCycle.validEvent(id, param)) return super.triggerEvent(id, param);
        if (level != null && level.isClientSide) ResonanceFx.onResonance(worldPosition, id, param);
        return true;
    }
}
