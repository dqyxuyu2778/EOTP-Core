package dev.eotp.core.compat.sourcerouter;

import com.hollingsworth.arsnouveau.common.capability.SourceStorage;
import dev.eotp.core.compat.aurora.AuroraTank;
import dev.eotp.core.compat.aurora.SpecialSource;
import dev.eotp.core.compat.aurora.SpecialSourcePort;
import java.util.List;
import java.util.Map;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static dev.eotp.core.compat.sourcerouter.SourceTransfer.move;
import static org.junit.jupiter.api.Assertions.*;

class SourceTransferTest {
    @BeforeAll static void bootstrap() {
        if (LoadingModList.get() == null) LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** Simulations succeed, but the same sided port can offer less when committed. */
    private static final class Limited extends SourceStorage implements SpecialSourcePort {
        final AuroraTank tank = new AuroraTank(null, false);
        int maxIn = 10000, maxOut = 10000;
        int writes;
        Limited() { super(10000, 10000, 10000); }
        @Override public int getSource() { return tank.getSource(); }
        @Override public SpecialSource kind() { return tank.kind(); }
        @Override public int specialAmount() { return tank.specialAmount(); }
        @Override public boolean acceptsExternalSpecial() { return true; }
        @Override public int receiveSource(int n, boolean sim) {
            if (!sim) writes++;
            return tank.receiveSource(sim ? n : Math.min(n, maxIn), sim);
        }
        @Override public int extractSource(int n, boolean sim) {
            return tank.extractSource(sim ? n : Math.min(n, maxOut), sim);
        }
        @Override public int receive(SpecialSource k, long n, boolean sim) {
            if (!sim) writes++;
            return tank.receive(k, sim ? n : Math.min(n, maxIn), sim);
        }
        @Override public int extract(SpecialSource k, long n, boolean sim) {
            return tank.extract(k, sim ? n : Math.min(n, maxOut), sim);
        }
        int total() { return getSource() + specialAmount(); }
    }

    @Test void actualAmountsBoundDeliveryAndOneRefund() {
        check(null);
        for (var type : SpecialSource.all()) check(type);
    }

    private void check(SpecialSource type) {
        for (boolean pull : new boolean[]{true,false}) for (int take : new int[]{0,650,1000})
            for (int accept : new int[]{0,375,1000}) for (int refund : new int[]{0,125,1000}) {
                var sender = new Limited();
                var receiver = new Limited();
                if (type == null) sender.tank.receiveSource(1000,false);
                else sender.tank.receive(type,1000,false);
                sender.maxOut = take;
                sender.maxIn = refund;
                receiver.maxIn = accept;
                var jar = pull ? receiver : sender;
                var remote = pull ? sender : receiver;
                assertEquals(1000, move(jar,remote,pull,1000,0,true));
                assertEquals(1000, sender.total());
                assertEquals(0, receiver.total());
                assertEquals(0, sender.writes + receiver.writes);

                int delivered = Math.min(take,accept);
                int returned = Math.min(refund,take-delivered);
                assertEquals(delivered, move(jar,remote,pull,1000,0,false));
                assertEquals(1000-take+returned, sender.total());
                assertEquals(delivered, receiver.total());
                assertEquals(take > delivered ? 1 : 0, sender.writes);
                assertEquals(take > 0 ? 1 : 0, receiver.writes);
                assertSame(sender.total() == 0 ? null : type, sender.kind());
                assertSame(delivered == 0 ? null : type, receiver.kind());
            }
    }

    @Test void outputOnlyGeneratorCannotReceiveAReverseTransfer() {
        var generator = new AuroraTank(null,true);
        generator.receive(SpecialSource.STEAM,1000,false);
        var target = new Limited();
        target.maxIn = 400;
        assertEquals(400, move(target,generator,true,1000,0,false));
        assertEquals(400, target.specialAmount());
        assertEquals(0, generator.specialAmount());
        assertEquals(0, move(target,generator,false,1000,0,false));
    }

    @Test void regulationAndPhysicalJarKeepTypesSeparate() {
        var jar = new AuroraTank(null,false);
        var remote = new AuroraTank(null,false);
        remote.receive(SpecialSource.AURORIAN,3000,false);
        assertEquals(500, move(jar,remote,true,1000,2500,false));
        assertEquals(0, move(jar,remote,true,1000,2500,false));
        assertEquals(250, move(jar,remote,false,1000,2750,false));
        assertEquals(250, jar.specialAmount());
        remote.extract(SpecialSource.AURORIAN,2750,false);
        remote.receiveSource(500,false);
        assertEquals(0, move(jar,remote,false,1000,0,false));
        assertEquals(0, move(jar,remote,true,1000,0,false));
        assertEquals(500, remote.extractSource(500,false));
        remote.receive(SpecialSource.STEAM,500,false);
        assertEquals(0, move(jar,remote,false,1000,0,false));
        assertEquals(0, move(jar,remote,true,1000,0,false));
        assertEquals(250, jar.specialAmount());
        assertEquals(500, remote.specialAmount());
    }
}
