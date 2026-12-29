package dev.eotp.core.compat.essentiaarray;

import dev.eotp.core.EOTPCore;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class NexusMenu extends AbstractContainerMenu {
    public static final Supplier<MenuType<NexusMenu>> TYPE = EOTPCore.MENUS.register("arcane_nexus_inventory",
            () -> IMenuTypeExtension.create((id,inv,buf) -> new NexusMenu(id,inv,null,buf.readEnum(EssentiaArray.Tier.class))));
    final EssentiaArray.Tier tier;
    private final Player viewer;
    private final ArrayMember<?> controller;
    private ArrayPort lastPort;
    private long lastRevision = -1;
    Stock stock;
    NexusMenu(int id, Inventory inventory, ArrayMember<?> controller, EssentiaArray.Tier tier) {
        super(TYPE.get(),id);
        this.tier = tier;
        this.controller = controller;
        viewer = inventory.player;
        stock = new Stock(id,false,CellStock.EMPTY);
    }
    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(Stock.ID,Stock.CODEC,
                (stock,ctx) -> {
                    if (ctx.player().containerMenu instanceof NexusMenu menu && menu.containerId == stock.menuId)
                        menu.stock = stock;
                }));
    }
    record CellStock(long usedBytes, long bytes, long usedTypes, long types, Map<ResourceLocation,Long> amounts) {
        static final CellStock EMPTY = new CellStock(0,0,0,0,Map.of());
    }

    static final class StockBuilder {
        private final appeng.api.stacks.KeyCounter keys = new appeng.api.stacks.KeyCounter();
        private long usedBytes, bytes, usedTypes, types;
        void add(appeng.api.storage.cells.StorageCell cell) {
            cell.getAvailableStacks(keys);
            if (cell instanceof appeng.me.cells.BasicCellInventory inv) {
                usedBytes += inv.getUsedBytes();
                bytes += inv.getTotalBytes();
                usedTypes += inv.getStoredItemTypes();
                types += inv.getTotalItemTypes();
            }
        }
        CellStock finish() {
            var amounts = new java.util.HashMap<ResourceLocation,Long>();
            for (var entry : keys) {
                var id = ArcaneResource.encode(entry.getKey());
                if (id != null && entry.getLongValue() > 0) amounts.put(id,entry.getLongValue());
            }
            return new CellStock(usedBytes, bytes, usedTypes, types, Map.copyOf(amounts));
        }
    }

    record Stock(int menuId, boolean online, CellStock cells) implements CustomPacketPayload {
        static final Type<Stock> ID = new Type<>(EOTPCore.id("arcane_nexus_stock"));
        static final StreamCodec<RegistryFriendlyByteBuf,Stock> CODEC = StreamCodec.of((buf,s) -> {
            buf.writeVarInt(s.menuId);
            buf.writeBoolean(s.online);
            buf.writeVarLong(s.cells.usedBytes);
            buf.writeVarLong(s.cells.bytes);
            buf.writeVarLong(s.cells.usedTypes);
            buf.writeVarLong(s.cells.types);
            buf.writeMap(s.cells.amounts,(b,id) -> b.writeResourceLocation(id),(b,n) -> b.writeVarLong(n));
        },buf -> new Stock(buf.readVarInt(),buf.readBoolean(),new CellStock(buf.readVarLong(),buf.readVarLong(),
                buf.readVarLong(),buf.readVarLong(),buf.readMap(b -> b.readResourceLocation(), b -> b.readVarLong()))));
        @Override public Type<Stock> type() { return ID; }
    }
    @Override public void broadcastChanges() {
        super.broadcastChanges();
        if (!(viewer instanceof ServerPlayer server) || server.containerMenu != this || !stillValid(server)) return;
        if (lastRevision != -1 && server.tickCount % 10 != 0) return;
        var level = server.level();
        var cluster = controller.getCluster();
        ArrayPort port = controller instanceof ArrayPort p ? p : null;
        if (cluster != null && !cluster.isDestroyed() && level.isLoaded(cluster.port)
                && level.getBlockEntity(cluster.port) instanceof ArrayPort p && p.getCluster() == cluster) port = p;
        var node = controller.getActionableNode();
        boolean online = port != null && port.isOperating() && node != null && node.isOnline();
        long revision = port == null ? 0 : port.stockRevision();
        if (lastPort == port && lastRevision == revision && stock.online == online) return;
        lastPort = port;
        lastRevision = revision;
        stock = new Stock(containerId,online,port == null ? CellStock.EMPTY : port.cellStock());
        PacketDistributor.sendToPlayer(server,stock);
    }
    @Override public boolean stillValid(Player player) {
        return controller == null || (!controller.isRemoved() && player.level() == controller.getLevel()
                && player.canInteractWithBlock(controller.getBlockPos(),4));
    }
    @Override public ItemStack quickMoveStack(Player player,int index) { return ItemStack.EMPTY; }
}
