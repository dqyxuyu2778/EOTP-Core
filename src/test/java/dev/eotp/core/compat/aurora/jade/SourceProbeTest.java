package dev.eotp.core.compat.aurora.jade;

import com.hollingsworth.arsnouveau.api.source.*;
import com.hollingsworth.arsnouveau.common.capability.SourceStorage;
import dev.eotp.core.compat.aurora.AuroraTank;
import dev.eotp.core.compat.aurora.SpecialSource;
import dev.eotp.core.compat.aurora.SpecialSourcePort;
import dev.eotp.core.compat.aurora.jade.SourceReading.Role;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SourceProbeTest {
    @org.junit.jupiter.api.BeforeAll static void bootstrap() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static SourceReading only(ISourceCap cap) {
        List<SourceReading> rows = SourceProbe.read(null, face -> cap);
        assertEquals(1, rows.size());
        var row = rows.getFirst();
        assertEquals(row, SourceReading.load(row.save()));
        return row;
    }

    @Test void nativeCreativeStorageIsOneMillionAndNeverDecrements() throws Exception {
        // Instantiate the anonymous storage actually shipped by this version of Ars.
        var cls = Class.forName("com.hollingsworth.arsnouveau.common.block.tile.CreativeSourceJarTile$1");
        var constructor = cls.getDeclaredConstructors()[0];
        constructor.setAccessible(true);
        var creative = (ISourceCap) constructor.newInstance(null, 1000000, 1000000, 1000000, 1000000);
        var row = new SourceReading(null, 1000000, 1000000, Role.STORAGE);
        assertEquals(row, only(creative));
        assertEquals(2_000_000, creative.extractSource(2_000_000, false));
        assertEquals(row, only(creative));
    }

    @Test void typedCreativeJarsUseThePhysicalCapacityAndStayFull() {
        for (var type : SpecialSource.values()) {
            var tank = AuroraTank.creative(null, type);
            assertEquals(0, tank.getSourceCapacity());
            var row = only(tank);
            assertEquals(new SourceReading(type, 1_000_000, 1_000_000, Role.STORAGE), row);
            assertEquals(1F, row.fill());
            assertEquals(3_000_000, tank.extract(type, 3_000_000, false));
            assertEquals(row, only(tank));
            assertEquals(0, tank.receiveSource(1, false));
        }
    }

    @Test void emptyAndPartlyFullNormalStoresAndNoStaleSnapshots() {
        var tank = new SourceStorage(10_000);
        assertEquals(new SourceReading(null, 0, 10000, Role.STORAGE), only(tank));
        tank.setSource(6250);
        assertEquals(.625F, only(tank).fill());
        assertEquals(6250, tank.getSource());
        tank.setSource(0);
        assertEquals(0, only(tank).amount());
    }

    @Test void outputOnlyGeneratorAndSharedLargeJarUseRealStorage() {
        var generator = new AuroraTank(null, true);
        assertEquals(20000, only(generator).capacity());
        assertEquals(0, generator.getSourceCapacity());
        generator.restore(SpecialSource.BUBBLE,12000);
        assertEquals(new SourceReading(SpecialSource.BUBBLE,12000,20000,Role.STORAGE), only(generator));
        var large = new AuroraTank(null,false);
        large.setMaxSource(10_240_000);
        large.restore(SpecialSource.AURORIAN,8_040_000);
        assertEquals(new SourceReading(SpecialSource.AURORIAN,8_040_000,10_240_000,Role.STORAGE),only(large));
    }

    @Test void unknownAddonMayExposeOnlyOneOfSixSidesWithoutAClassOrIdEntry() {
        var custom = new SourceStorage(7450) {
            @Override public int receiveSource(int n, boolean simulate) { throw new AssertionError("write"); }
            @Override public int extractSource(int n, boolean simulate) { throw new AssertionError("withdraw"); }
        };
        custom.setSource(1279);
        for (var side : Direction.values()) {
            var views = SourceProbe.read(new Object(), dir -> dir == side ? custom : null);
            assertEquals(List.of(new SourceReading(null,1279,7450,Role.STORAGE)),views);
        }
        assertEquals(1279, custom.getSource());
        assertTrue(SourceProbe.read(new Object(), dir -> null).isEmpty());
        assertTrue(SourceProbe.read(null, dir -> new SourceStorage(0)).isEmpty());
    }

    @Test void noDuplicateWhenTheSameStorageIsOnEveryFaceOrRewrappedPerLookup() {
        var tank = new SourceStorage(20000,1000,1000,4960);
        assertEquals(1,SourceProbe.read(tank,dir -> tank).size());
        assertEquals(1,SourceProbe.read(null,dir -> new SourceStorage(20000,1000,1000,4960)).size());
        assertEquals(1,SourceProbe.read(tank,dir -> null).size());
    }

    @Test void equalButIndependentFaceStoresAreNotCollapsed() {
        var a = new SourceStorage(10000,10000,10000,500);
        var b = new SourceStorage(10000,10000,10000,500);
        assertEquals(2,SourceProbe.read(null,dir -> dir == Direction.WEST ? b : a).size());
    }

    @Test void realEnchantingVesselsAreDetectedByTheirPortsNotTheirBlock() throws Exception {
        var cls = Class.forName("dev.eotp.core.compat.aurora.EnchantingVessel");
        var ctor = cls.getDeclaredConstructor(boolean.class,Runnable.class, Predicate.class);
        ctor.setAccessible(true);
        Runnable sync = () -> {};
        Predicate<SpecialSource> any = t -> true;
        var in = (ISourceCap)ctor.newInstance(false,sync,any);
        var out = (ISourceCap)ctor.newInstance(true,sync,any);
        var restore = Arrays.stream(cls.getDeclaredMethods()).filter(m -> m.getName().equals("restore")).findFirst().orElseThrow();
        restore.setAccessible(true);
        var dose = restore.getParameterTypes()[0].getDeclaredMethod("of",SpecialSource.class,int.class);
        dose.setAccessible(true);
        restore.invoke(in,dose.invoke(null,SpecialSource.CELEBRATION,4000));
        restore.invoke(out,dose.invoke(null,SpecialSource.CREEPONIA,2000));
        var rows = SourceProbe.read(null,dir -> dir==Direction.UP ? out : in);
        assertEquals(List.of(new SourceReading(SpecialSource.CELEBRATION,4000,10000,Role.INPUT),
                new SourceReading(SpecialSource.CREEPONIA,2000,10000,Role.OUTPUT)), rows);
        assertEquals(0,out.getSourceCapacity());
        for (var row : rows) assertEquals(row,SourceReading.load(row.save()));
        assertEquals(4000,((SpecialSourcePort)in).specialAmount());
        assertEquals(2000,((SpecialSourcePort)out).specialAmount());
    }

    @Test void tileAndLegacyProviderAreFallbacksNeverADuplicate() {
        ISourceTile tile = new ISourceTile() {
            public int getSource(){ return 410; }
            public int getMaxSource(){ return 1000; }
            public boolean canAcceptSource(){return true;}
            public int getTransferRate(){return 100;}
            public int setSource(int n){throw new AssertionError();}
            public int addSource(int n){throw new AssertionError();}
            public int removeSource(int n){throw new AssertionError();}
        };
        ISpecialSourceProvider bridge = new ISpecialSourceProvider() {
            public ISourceTile getSource(){return tile;}
            public BlockPos getCurrentPos(){return BlockPos.ZERO;}
            public boolean isValid(){return true;}
        };
        assertTrue(SourceProbe.exposesSource(tile));
        assertTrue(SourceProbe.exposesSource(bridge));
        assertEquals(new SourceReading(null,410,1000,Role.STORAGE),SourceProbe.read(tile,d -> null).getFirst());
        assertEquals(SourceProbe.read(tile,d -> null),SourceProbe.read(bridge,d -> null));
        var main = new SourceStorage(300,300,300,15);
        assertEquals(List.of(only(main)), SourceProbe.read(bridge,d -> main));
    }

    @Test void pureTypedPortIsVisibleAndNeverProbedByInsertingOrExtracting() {
        var typed = new SpecialSourcePort() {
            public SpecialSource kind() { return SpecialSource.CELEBRATION; }
            public int specialAmount() { return 741; }
            public int physicalCapacity() { return 1234; }
            public boolean acceptsExternalSpecial() { return false; }
            public int receive(SpecialSource k, long n, boolean simulate) { throw new AssertionError("insert"); }
            public int extract(SpecialSource k, long n, boolean simulate) { throw new AssertionError("extract"); }
        };
        assertTrue(SourceProbe.exposesSource(typed));
        assertEquals(List.of(new SourceReading(SpecialSource.CELEBRATION,741,1234,Role.STORAGE)),
                SourceProbe.read(typed,d -> null));
        var nativeCap = new SourceStorage(1300,500,500,125);
        assertEquals(List.of(only(nativeCap)), SourceProbe.read(typed,d -> nativeCap));
    }

    @Test void unreadableIdsAndMissingDataNeverPretendToBeOrdinary() {
        assertNull(SourceReading.load(new CompoundTag()));
        var tag = only(new SourceStorage(400)).save();
        tag.putString("kind","not a valid source");
        assertNull(SourceReading.load(tag));
        tag.putString("kind","other:undefined");
        assertNull(SourceReading.load(tag));
        tag.remove("kind");
        tag.putInt("amount",-2);
        assertNull(SourceReading.load(tag));
        var amountOnly=new SourceReading(null,25000,120,Role.STORAGE);
        assertEquals(0,amountOnly.capacity());
        assertEquals(0F,amountOnly.fill());
        assertEquals(amountOnly,SourceReading.load(amountOnly.save()));
    }
}
