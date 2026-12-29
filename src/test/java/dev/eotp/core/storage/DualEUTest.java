package dev.eotp.core.storage;

import appeng.api.behaviors.StackTransferContext;
import appeng.api.config.FuzzyMode;
import appeng.api.networking.energy.IEnergySource;
import appeng.api.networking.security.IActionSource;
import appeng.api.networking.storage.IStorageService;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.me.cells.BasicCellInventory;
import appeng.util.prioritylist.IPartitionList;
import aztech.modern_industrialization.api.energy.MIEnergyStorage;
import cn.dancingsnow.neoecoae.api.ECOTier;
import cn.dancingsnow.neoecoae.api.storage.ECOCellType;
import cn.dancingsnow.neoecoae.items.ECOStorageCellItem;
import cn.dancingsnow.neoecoae.storage.ECOStorageCell;
import com.miophas.singularity_iteration.core.api.energy.storage.IEUEnergyStorage;
import com.mojang.serialization.Lifecycle;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.*;

import static appeng.api.config.Actionable.*;
import static dev.eotp.core.storage.EUKey.*;
import static org.junit.jupiter.api.Assertions.*;

class DualEUTest {
    private static IActionSource actor;
    private static RegistryAccess access;

    @BeforeAll static void bootstrap() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(),List.of(),List.of(),List.of(),Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var registry = new MappedRegistry<AEKeyType>(AEKeyType.REGISTRY_KEY, Lifecycle.stable());
        AEKeyTypesInternal.setRegistry(registry);
        AEKeyTypes.register(EUKeyType.INSTANCE);
        registry.freeze();
        access = new RegistryAccess.ImmutableRegistryAccess(List.of(registry));
        actor = IActionSource.empty();
    }

    @Test void oldNbtAndNewGenericStacks() {
        CompoundTag legacy = new CompoundTag();
        legacy.putString("#t", "eotp_core:eu");
        assertSame(SI, EUKey.INSTANCE);
        assertEquals(legacy, SI.toTagGeneric(access));
        assertSame(SI, AEKey.fromTagGeneric(access, legacy));
        assertSame(SI, EUKeyType.INSTANCE.loadKeyFromTag(access, new CompoundTag()));
        assertEquals("mi", MI.toTag(access).getString("source"));
        assertSame(MI, AEKey.fromTagGeneric(access, MI.toTagGeneric(access)));
        assertSame(MI, EUKeyType.INSTANCE.loadKeyFromTag(access, MI.toTag(access)));
        assertEquals("mio_icif:eu", SI.getId().toString());
        assertEquals("modern_industrialization:eu", MI.getId().toString());
        assertSame(SI.getType(), MI.getType());
        assertNotEquals(SI.getPrimaryKey(), MI.getPrimaryKey());
        assertNotEquals(SI.getDisplayName(), MI.getDisplayName());
        assertFalse(SI.fuzzyEquals(MI, FuzzyMode.IGNORE_ALL));
        for (EUKey key : VALUES) {
            var ops = access.createSerializationContext(NbtOps.INSTANCE);
            var stack = new GenericStack(key, 32_000_000_123L);
            var encoded = GenericStack.CODEC.encodeStart(ops, stack).getOrThrow();
            assertEquals(stack, GenericStack.CODEC.parse(ops, encoded).getOrThrow());
        }
        legacy.putString("source", "unknown");
        assertTrue(EUKey.CODEC.codec().parse(NbtOps.INSTANCE,legacy).isError());
        legacy.putInt("source", 1);
        assertTrue(EUKey.CODEC.codec().parse(NbtOps.INSTANCE,legacy).isError());
    }

    @Test void packetBoundariesAndInvalidSources() {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
        try {
            for (var key : List.of(SI, MI, MI, SI)) AEKey.writeKey(buf,key);
            buf.writeInt(57);
            for (var key : List.of(SI, MI, MI, SI)) assertSame(key, AEKey.readKey(buf));
            assertEquals(57, buf.readInt());
            assertFalse(buf.isReadable());
            buf.writeByte(99);
            assertThrows(DecoderException.class, () -> EUKeyType.INSTANCE.readFromPacket(buf));
        } finally { buf.release(); }
    }

    @Test void nativeAeAndEcoCellsPersistBothAndShareSpace() {
        var registry = (MappedRegistry<Item>) BuiltInRegistries.ITEM;
        registry.unfreeze();
        try {
            // The offline bootstrap does not run AE2's deferred registration event.
            // NeoECOAE resolves these upgrade items even when all its upgrade slots are empty.
            for (var id : List.of("inverter_card", "fuzzy_card", "void_card", "equal_distribution_card")) {
                var name = ResourceLocation.fromNamespaceAndPath("ae2", id);
                if (!registry.containsKey(name))
                    Registry.register(registry, name, new appeng.items.materials.UpgradeCardItem(new Item.Properties()));
            }
            for (int size : new int[]{1,4,16,64,256,1024,4096,16384,65536,262144}) {
                var item = new CoreCellItem(size, EUKeyType.INSTANCE);
                register(item, "eu_"+size);
                var stack = new ItemStack(item);
                var cell = BasicCellInventory.createInventory(stack, null);
                assertEquals(2, cell.getTotalItemTypes());
                fill(cell);
                cell.persist();
                var reloaded = BasicCellInventory.createInventory(stack.copy(), null);
                assertEquals(2, reloaded.getStoredItemTypes());
                assertEquals(1024L*size, reloaded.getTotalBytes());
                assertEquals(16L*size+12L, reloaded.getUsedBytes());
                balance(reloaded);
            }
            for (var tier : ECOTier.values()) {
                var item = new ECOStorageCellItem(new Item.Properties().stacksTo(1),tier,
                        EUKeyType.INSTANCE, () -> new ECOCellType(EUKeyType.INSTANCE.getDescription(),VALUES.size()));
                register(item, "eco_"+tier.name().toLowerCase(java.util.Locale.ROOT));
                var stack = new ItemStack(item);
                var cell = new ECOStorageCell(stack, null);
                assertEquals(2, cell.getTotalItemTypes());
                fill(cell);
                cell.persist();
                var reloaded = new ECOStorageCell(stack.copy(), null);
                assertEquals(2, reloaded.getStoredItemTypes());
                assertEquals(tier.getStorageTotalBytes(), reloaded.getTotalBytes());
                assertEquals(2L*reloaded.getBytesPerType()+12L, reloaded.getUsedBytes());
                balance(reloaded);
            }
        } finally { registry.freeze(); }
    }

    private static void register(Item item, String id) {
        Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath("test_eotp",id), item);
    }

    private static void fill(MEStorage cell) {
        assertEquals(4096, cell.insert(SI,4096,MODULATE,actor));
        assertEquals(0, cell.extract(MI,4096,MODULATE,actor));
        assertEquals(8192, cell.insert(MI,8192,MODULATE,actor));
    }

    private static void balance(MEStorage cell) {
        assertEquals(4096, cell.extract(SI,Long.MAX_VALUE,SIMULATE,actor));
        assertEquals(8192, cell.extract(MI,Long.MAX_VALUE,SIMULATE,actor));
        long remaining = cell.insert(MI,Long.MAX_VALUE,SIMULATE,actor);
        assertTrue(remaining > 0);
        assertEquals(remaining,cell.insert(SI,Long.MAX_VALUE,MODULATE,actor));
        assertEquals(0,cell.insert(MI,1,MODULATE,actor));
        assertEquals(321,cell.extract(SI,321,MODULATE,actor));
        assertEquals(321,cell.insert(MI,500,MODULATE,actor));
        assertEquals(8513,cell.extract(MI,Long.MAX_VALUE,MODULATE,actor));
        assertEquals(4096+remaining-321,cell.extract(SI,Long.MAX_VALUE,MODULATE,actor));
    }

    @Test void storageBusesDifferentiateSameFaceAndRespectDirection() {
        var si = new NativeTank();
        var mi = new NativeTank();
        var port = both(si,mi);
        var changes = new AtomicInteger();
        var wrapper = port.wrapper(false,changes::incrementAndGet);
        assertEquals(2048,wrapper.insert(SI,2048,SIMULATE,actor));
        assertEquals(0,si.amount);
        assertEquals(0,changes.get());
        fill(wrapper);
        assertEquals(2,changes.get());
        assertEquals(4096,si.amount);
        assertEquals(8192,mi.amount);
        mi.output=false;
        var listing = new KeyCounter();
        wrapper.getAvailableStacks(listing);
        assertEquals(2,listing.size());
        assertEquals(8192,listing.get(MI));
        assertEquals(1,listing.findFuzzy(SI,FuzzyMode.IGNORE_ALL).size());
        var extractable = new KeyCounter();
        port.wrapper(true,()->{}).getAvailableStacks(extractable);
        assertEquals(1,extractable.size());
        assertEquals(0,wrapper.extract(MI,1,MODULATE,actor));
        assertEquals(12,wrapper.extract(SI,12,MODULATE,actor));
        assertEquals(3,changes.get());
        assertEquals(4084,si.amount);
        assertEquals(8192,mi.amount);
        var onlySi = new EUTransport.Port(k -> k == SI ? si.si() : null);
        assertEquals(0,onlySi.push(MI,88,MODULATE));
        assertNull(new EUTransport.Port(k -> null).wrapper(false,()->{}));
    }

    @Test void filtersImportRoundRobinAndExportNoConversion() throws Exception {
        var si = new NativeTank(); si.amount=4096;
        var mi = new NativeTank(); mi.amount=4096;
        var networkSI = new NativeTank();
        var networkMI = new NativeTank();
        var grid=both(networkSI,networkMI).wrapper(false,()->{});
        var port=both(si,mi);
        var c=context(grid,1,List.of(MI),false);
        assertTrue(port.importToGrid(c));
        assertEquals(0,c.getOperationsRemaining());
        assertEquals(1024,networkMI.amount);
        assertEquals(0,networkSI.amount);
        assertTrue(port.importToGrid(context(grid,1,List.of(MI),true)));
        assertEquals(1024,networkSI.amount);
        assertEquals(1024,networkMI.amount);
        assertTrue(port.importToGrid(context(grid,1,List.of(),false)));
        assertTrue(port.importToGrid(context(grid,1,List.of(),false)));
        assertEquals(2048,networkSI.amount);
        assertEquals(2048,networkMI.amount);
        assertFalse(port.importToGrid(context(grid,0,List.of(),false)));
        assertEquals(128,port.transfer(context(grid,1,List.of(MI),false),MI,128));
        assertEquals(1920,networkMI.amount);
        assertEquals(2048,networkSI.amount);
        assertEquals(2176,mi.amount);
        assertEquals(2048,si.amount);
        mi.input=false;
        assertEquals(0,port.transfer(context(grid,1,List.of(),false),MI,128));
        assertEquals(1920,networkMI.amount);
        assertEquals(2048,si.amount);
    }

    @Test void importAndExportOnlyCreditActualReceiptsAndNeverRepeatARefund() throws Exception {
        for (var key : VALUES) for (long accepted : new long[]{0, 1025, 2048}) {
            for (long refund : new long[]{0, 128, 2048}) {
                var external = new NativeTank();
                var internal = new NativeTank();
                var other = new NativeTank();
                var port = key == SI ? both(external,other) : both(other,external);
                var grid = (key == SI ? both(internal,other) : both(other,internal)).wrapper(false, () -> {});
                long remaining = Math.min(refund, 2048 - accepted);

                internal.amount = 2048;
                internal.receiveLimit = refund;
                external.receiveLimit = accepted;
                assertEquals(accepted, port.transfer(context(grid,2,List.of(key),false),key,2048));
                assertEquals(accepted, external.amount);
                assertEquals(remaining, internal.amount);
                assertEquals(accepted < 2048 ? 1 : 0, internal.writes);
                assertEquals(0, other.amount);

                internal.amount = 0;
                external.amount = 2048;
                external.writes = 0;
                internal.receiveLimit = accepted;
                external.receiveLimit = refund;
                var ctx = context(grid,2,List.of(key),false);
                assertEquals(accepted > 0, port.importToGrid(ctx));
                assertEquals(accepted, internal.amount);
                assertEquals(remaining, external.amount);
                assertEquals(accepted < 2048 ? 1 : 0, external.writes);
                assertEquals(2 - Math.ceilDiv(accepted, key.getAmountPerOperation()), ctx.getOperationsRemaining());
                assertEquals(0, other.amount);
            }
        }
    }

    @Test void unsupportedSiRefundIsNotRetriedOrRoutedToMi() throws Exception {
        var si = new NativeTank();
        si.amount = 1024;
        si.defaultRefund = true;
        var mi = new NativeTank();
        var net = new NativeTank();
        net.receiveLimit = 256;
        var ctx = context(both(net,mi).wrapper(false, () -> {}),1,List.of(SI),false);
        assertTrue(both(si,mi).importToGrid(ctx));
        assertEquals(0, si.amount);
        assertEquals(0, mi.amount);
        assertEquals(256, net.amount);
        assertEquals(0, ctx.getOperationsRemaining());
    }

    @Test void neitherOfModernIndustrializationsFeWrappersCountsAsMI() throws Exception {
        var storage=dev.technici4n.grandpower.api.ILongEnergyStorage.of(
                new net.neoforged.neoforge.energy.EnergyStorage(40000, 40000, 40000, 20000));
        for(String name : List.of("WrappedExternalStorage","InsertOnlyExternalStorage")) {
            var type=Class.forName("aztech.modern_industrialization.api.energy.EnergyApi$"+name);
            var method=type.getDeclaredMethod("of",dev.technici4n.grandpower.api.ILongEnergyStorage.class);
            method.setAccessible(true);
            var cap=assertInstanceOf(MIEnergyStorage.class,method.invoke(null,storage));
            assertNull(EUTransport.Modern.nativeOnly(cap));
        }
    }

    static EUTransport.Port both(NativeTank si, NativeTank mi) {
        return new EUTransport.Port(key -> key==SI ? si.si() : mi.mi());
    }

    static StackTransferContext context(MEStorage storage,int operations,List<AEKey> filter,boolean inverted) throws Exception {
        var service=(IStorageService)Proxy.newProxyInstance(IStorageService.class.getClassLoader(),
                new Class[]{IStorageService.class},(p,m,a)->{
                    if(m.getName().equals("getInventory"))return storage;
                    throw new AssertionError(m.toString());
                });
        var items=new IPartitionList(){
            public boolean isListed(AEKey what){return filter.contains(what);}
            public boolean isEmpty(){return filter.isEmpty();}
            public Iterable<AEKey> getItems(){return filter;}
        };
        var ctor=Class.forName("appeng.parts.automation.StackTransferContextImpl").getDeclaredConstructors()[0];
        ctor.setAccessible(true);
        IEnergySource power=(amount,mode,multiplier)->amount;
        var ctx=(StackTransferContext) ctor.newInstance(service,power,actor,operations,items);
        ctx.setInverted(inverted);
        return ctx;
    }

    static final class NativeTank {
        long amount;
        long receiveLimit = Long.MAX_VALUE;
        int writes;
        boolean defaultRefund;
        boolean input=true,output=true;
        EUTransport.Endpoint si() { return EUTransport.singularity(api(IEUEnergyStorage.class)); }
        EUTransport.Endpoint mi() { return EUTransport.Modern.nativeOnly(api(MIEnergyStorage.class)); }
        <T> T api(Class<T> type) {
            return type.cast(Proxy.newProxyInstance(type.getClassLoader(),new Class[]{type},(p,m,a) -> switch(m.getName()) {
                case "canReceive" -> input;
                case "canExtract" -> output;
                case "getAmount" -> amount;
                case "getCapacity" -> 16384L;
                case "setStored" -> java.lang.reflect.InvocationHandler.invokeDefault(p,m,a);
                case "receive", "generateEnergy" -> {
                    if (defaultRefund && m.getName().equals("generateEnergy"))
                        yield java.lang.reflect.InvocationHandler.invokeDefault(p,m,a);
                    long n=Math.min((long)a[0],16384L-amount);
                    if(!(boolean)a[1]) {
                        writes++;
                        n=Math.min(n,receiveLimit);
                        amount+=n;
                    }
                    yield n;
                }
                case "extract" -> {
                    long n=Math.min((long)a[0],amount);
                    if(!(boolean)a[1]) amount-=n;
                    yield n;
                }
                default -> throw new AssertionError(m.toString());
            }));
        }
    }
}
