package dev.eotp.core.optical;

import java.util.*;
import java.util.function.*;

/** One physical input may relay once per server tick. Chained exits can enqueue more hits. */
final class RelayCycle<P,B> {
    private record Hit<P,B>(P input,B ray) {}
    private final ArrayDeque<Hit<P,B>> pending = new ArrayDeque<>();
    private final Set<P> visited = new HashSet<>();
    private final Map<P,P> lit = new HashMap<>();
    private final Set<P> current = new HashSet<>();
    private final Consumer<P> off;

    RelayCycle(Consumer<P> off) { this.off = off; }
    void receive(P input,B ray) {
        if(visited.add(input)) pending.addLast(new Hit<>(input,ray));
    }
    void finish(Function<P,P> pair,BiConsumer<P,B> send) {
        if(pending.isEmpty() && lit.isEmpty()) { visited.clear(); return; }
        try {
            while(!pending.isEmpty()) {
                var hit = pending.removeFirst();
                P output = pair.apply(hit.input());
                if(output == null || !current.add(output)) continue;
                lit.put(output,hit.input());
                send.accept(output,hit.ray());
            }
            if (lit.size()!=current.size()) {
                var stale = new ArrayList<P>();
                for(P p : lit.keySet()) if(!current.contains(p)) stale.add(p);
                for(P p : stale) if(lit.remove(p)!=null) off.accept(p);
            }
        } finally {
            pending.clear();
            visited.clear();
            current.clear();
        }
    }
    void detach(P part) {
        pending.removeIf(hit -> hit.input()==part);
        var stale = new ArrayList<P>();
        lit.forEach((out,in) -> { if(out==part || in==part) stale.add(out); });
        for (P out : stale) {
            current.remove(out);
            if(lit.remove(out)!=null) off.accept(out);
        }
    }
    void stop() { lit.clear(); pending.clear(); visited.clear(); current.clear(); }
}
