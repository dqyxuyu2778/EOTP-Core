package dev.eotp.core.compat.sourcepipe;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import dev.eotp.core.compat.aurora.SpecialSource;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.EnumMap;
import java.util.Locale;

public final class SourcePipeEntity extends BlockEntity {
    private static final String STORAGE = "eotp_source_pipe";
    private static final Direction[] SIDES = Direction.values();
    private final EnumMap<Direction, PipeSide> access = new EnumMap<>(Direction.class);
    private final EnumMap<Direction, BlockCapabilityCache<ISourceCap, Direction>> neighbors = new EnumMap<>(Direction.class);
    final PipeStore store = new PipeStore(this::setChanged);
    PipeGrid grid;
    PipeNetwork cluster;
    boolean building, present;
    long lastTick = Long.MIN_VALUE;
    int pipeMask;

    private int shownFill, inputs, outputs, shownPipes;
    private SpecialSource shownType;
    private long until, nextSync;
    private boolean forceSync = true;
    private int meshKey = -1;
    private ModelData appearanceData = ModelData.EMPTY;

    SourcePipeEntity(BlockPos pos, BlockState state) { super(SourcePipe.ENTITY.get(), pos, state); }

    public int fill() { return shownFill; }
    public SpecialSource kind() { return shownType; }
    public int inputMask() { return inputs; }
    public int outputMask() { return outputs; }
    public long activeUntil() { return until; }
    public boolean connected(Direction side) { return SourcePipe.connected(getBlockState(), side); }
    public PipeMode mode(Direction side) { return store.mode(side); }
    int appearance(int mask) {
        int adjacent = level != null && level.isClientSide ? shownPipes : pipeMask;
        return PipeFaces.key(mask, store.modes(), adjacent);
    }
    public PipeMode renderMode(Direction side) {
        int adjacent = level != null && level.isClientSide ? shownPipes : pipeMask;
        return (adjacent & 1 << side.ordinal()) == 0 ? mode(side) : PipeMode.NORMAL;
    }
    @Override public ModelData getModelData() { return appearanceData; }

    ISourceCap capability(Direction side) {
        // A null side is an area query, not a physical port. It must not bypass a valve.
        if (isRemoved() || side == null || mode(side) == PipeMode.NONE || store.unknown()) return null;
        return access.computeIfAbsent(side, d -> new PipeSide(store, d, this::network));
    }

    ISourceCap endpoint(ServerLevel world, Direction side) {
        // NeoForge also tracks unloaded neighbors; getCapability returns null without loading them.
        return neighbors.computeIfAbsent(side, d -> BlockCapabilityCache.create(
                CapabilityRegistry.SOURCE_CAPABILITY, world, worldPosition.relative(d), d.getOpposite(),
                () -> present && !isRemoved() && level == world, this::invalidateGrid)).getCapability();
    }

    PipeNetwork network() {
        if (!(level instanceof ServerLevel world) || !world.getServer().isSameThread()
                || !present || isRemoved() || building || !world.isLoaded(worldPosition)
                || world.getBlockEntity(worldPosition) != this) return null;
        return PipeGrid.get(world, this) == null ? null : cluster;
    }

    void serverTick() {
        if (!present || isRemoved() || !(level instanceof ServerLevel world) || lastTick == world.getGameTime()) return;
        var current = PipeGrid.get(world, this);
        if (current != null) current.tick(world);
    }

    void invalidateGrid() { if (grid != null) grid.invalidate(); }

    private void invalidateAround() {
        invalidateGrid();
        if (level instanceof ServerLevel world) {
            for (Direction d : SIDES) {
                var neighbor = PipeGrid.neighbor(world, worldPosition.relative(d));
                if (neighbor != null) neighbor.invalidateGrid();
            }
        }
    }

    @Override public void onLoad() {
        super.onLoad();
        present = true;
        invalidateAround();
    }

    private void detach() {
        present = false;
        invalidateGrid();
        grid = null;
        cluster = null;
        neighbors.clear();
    }

    @Override public void onChunkUnloaded() { detach(); super.onChunkUnloaded(); }
    @Override public void setRemoved() { detach(); super.setRemoved(); }

    void inspect(Player player, Direction side, boolean cycle) {
        if (cycle) {
            store.setMode(side, mode(side).next());
            forceSync = true;
            invalidateAround();
            invalidateCapabilities();
        }
        var n = network();
        if (n == null) return;
        String prefix = "message.eotp_core.source_pipe.";
        Component label = n.sealed() ? Component.translatable(prefix + "sealed", store.id())
                : n.amount() == 0 ? Component.translatable(prefix + "empty")
                : Component.translatable(n.kind() == null ? "gui.eotp_core.source.ordinary" : n.kind().translationKey());
        player.displayClientMessage(Component.translatable(prefix + "status",
                Component.translatable(prefix + side.getName()),
                Component.translatable(prefix + mode(side).name().toLowerCase(Locale.ROOT)),
                label, n.amount(), n.capacity()), true);
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.put(STORAGE, store.save());
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        store.load(tag.getCompound(STORAGE));
        invalidateGrid();
        forceSync = true;
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder out) {
        super.collectImplicitComponents(out);
        if (!store.emptyDefault()) {
            CompoundTag data = new CompoundTag();
            data.put(STORAGE, store.save());
            out.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        }
    }

    @Override protected void applyImplicitComponents(DataComponentInput in) {
        super.applyImplicitComponents(in);
        CustomData custom = in.get(DataComponents.CUSTOM_DATA);
        if (custom == null) return;
        CompoundTag data = custom.copyTag();
        if (!data.contains(STORAGE)) return;
        store.load(data.getCompound(STORAGE));
        invalidateGrid();
        forceSync = true;
    }

    void updateDisplay(ServerLevel world, long now) {
        if (cluster == null) return;
        int fill = cluster.sealed() ? 0 : cluster.fill();
        boolean active = (store.inMask | store.outMask) != 0;
        SpecialSource key = cluster.displayKind();
        int nextMesh = appearance(SourcePipe.mask(getBlockState()));
        boolean changed = shownType != key || shownFill != fill || shownPipes != pipeMask
                || active && (inputs != store.inMask || outputs != store.outMask || until <= now + 4);
        // Do not let the flow animation's packet throttle delay an actual collision/model change.
        if (meshKey == nextMesh && !forceSync && (!changed || now < nextSync && shownType == key && (shownFill == 0) == (fill == 0))) return;
        meshKey = nextMesh;
        forceSync = false;
        nextSync = now + 4;
        if (active) {
            inputs = store.inMask;
            outputs = store.outMask;
            until = now + 12;
        } else if (shownType != key) {
            inputs = outputs = 0;
            until = 0;
        }
        shownFill = fill;
        shownType = key;
        shownPipes = pipeMask;
        var state = getBlockState();
        world.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("modes", store.modes());
        tag.putInt("adjacent", pipeMask);
        tag.putInt("links", SourcePipe.mask(getBlockState()));
        tag.putInt("level", shownFill);
        if (shownType != null) tag.putString("type", shownType.id.toString());
        tag.putInt("input", inputs);
        tag.putInt("output", outputs);
        tag.putLong("until", until);
        return tag;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider provider) {
        handleUpdateTag(packet.getTag(), provider);
    }

    @Override public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider provider) {
        store.readModes(tag.getInt("modes"));
        shownPipes = tag.getInt("adjacent") & 63;
        shownFill = Math.clamp(tag.getInt("level"), 0, SourcePipe.CAPACITY);
        shownType = tag.contains("type") ? PipeStore.parse(tag.getString("type")) : null;
        inputs = tag.getInt("input") & 63;
        outputs = tag.getInt("output") & 63;
        until = tag.getLong("until");
        int nextMesh = PipeFaces.key(tag.getInt("links"), store.modes(), shownPipes);
        if (nextMesh != meshKey) {
            meshKey = nextMesh;
            appearanceData = PipeFaces.data(nextMesh);
            if (level != null && level.isClientSide) {
                requestModelDataUpdate();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }
}
