package dev.eotp.core.engraving;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/** JSON is shared by the registry, JEI, both drawing surfaces and the laser. No client-side answer key. */
public record CircuitPattern(String key, String item, String name, String motif, int order, int color,
                             String board, String silicon, String result, Set<Integer> edges, List<Integer> motion) {
    private static final String ROOT = "/data/eotp_core/photomask/";

    // Both the placed selection box and the engraver bed must fit the same mesh.
    enum Plate {
        SHORT(12, 10.5F), NARROW(9, 14.75F), STANDARD(12, 14.75F), COMPACT(9, 10.5F);
        final float width, bedDepth;
        Plate(float width, float bedDepth) {
            this.width = width;
            this.bedDepth = bedDepth;
        }
    }

    Plate plate() {
        return switch (key) {
            case "logic", "orichalcum", "vinium", "astral", "lumen", "complex_link" -> Plate.SHORT;
            case "calculation", "mythril", "aurora", "crataegium", "simple", "energy", "omni_link", "fiery" -> Plate.NARROW;
            case "accumulation" -> Plate.COMPACT;
            default -> Plate.STANDARD;
        };
    }

    String boardOwner() {
        return board.substring(0, board.indexOf(':'));
    }

    boolean isAddon() {
        return !boardOwner().equals("ae2") && !boardOwner().equals("eotp_core");
    }

    public static List<CircuitPattern> load(Path bundled, Path extension) {
        return load(bundled, extension, mod -> true);
    }

    static List<CircuitPattern> load(Path bundled, Path extension, Predicate<String> loaded) {
        Map<String, CircuitPattern> definitions = new LinkedHashMap<>();
        try (var reader = resource("/eotp_photomasks.json")) {
            for (var entry : JsonParser.parseReader(reader).getAsJsonArray()) {
                String key = entry.getAsString();
                try (var data = resource(ROOT + key + ".json")) {
                    if (definitions.putIfAbsent(key, parse(key, data)) != null) throw invalid(key, "duplicate resource");
                }
            }
            // Also discover additional JSON files in a rebuilt mod and private pack configurations.
            var placed = Set.copyOf(definitions.keySet());
            readDirectory(bundled, definitions, false);
            readDirectory(extension, definitions, true);
            // Apply the gate after scanning, so the bundled directory cannot re-add a missing add-on.
            // A private laser-only mask remains independent of the placed-board catalog.
            definitions.values().removeIf(d -> placed.contains(d.key) && d.isAddon() && !loaded.test(d.boardOwner()));
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read EOTP photomask definitions", e);
        }
        return validate(definitions.values().stream().toList());
    }

    static List<CircuitPattern> validate(List<CircuitPattern> input) {
        var items = new HashSet<String>();
        var graphs = new HashSet<Set<Integer>>();
        if (input.isEmpty()) throw invalid("catalog", "no designs");
        for (var def : input) {
            if (!items.add(def.item)) throw invalid(def.key, "duplicate item " + def.item);
            if (!graphs.add(def.edges)) throw invalid(def.key, "drawing already matches another mask");
        }
        return input.stream().sorted(Comparator.comparingInt(CircuitPattern::order).thenComparing(CircuitPattern::key)).toList();
    }

    static Reader resource(String path) {
        return new InputStreamReader(Objects.requireNonNull(CircuitPattern.class.getResourceAsStream(path), path),
                StandardCharsets.UTF_8);
    }

    private static void readDirectory(Path dir, Map<String, CircuitPattern> defs, boolean allowOverride) throws IOException {
        if (dir == null || !Files.isDirectory(dir)) return;
        try (var paths = Files.list(dir)) {
            for (Path p : paths.filter(Files::isRegularFile).filter(f -> f.toString().endsWith(".json")).sorted().toList()) {
                String file = p.getFileName().toString();
                String key = file.substring(0, file.length() - 5);
                if (!allowOverride && defs.containsKey(key)) continue;
                try (var reader = Files.newBufferedReader(p)) {
                    CircuitPattern next = parse(key, reader);
                    var previous = defs.get(key);
                    if (previous != null && (!previous.item.equals(next.item) || !previous.board.equals(next.board)
                            || !previous.silicon.equals(next.silicon) || !previous.result.equals(next.result))) {
                        throw invalid(key, "keep built-in IDs stable, add a new file for another laser recipe");
                    }
                    defs.put(key, next);
                } catch (RuntimeException e) {
                    throw new IllegalArgumentException("Invalid photomask " + p, e);
                }
            }
        }
    }

    public static CircuitPattern parse(String key, Reader reader) {
        if (key.length() > 128 || !key.matches("[a-z][a-z0-9_]*") || key.equals("blank")) throw invalid(key, "invalid or reserved name");
        JsonObject obj = JsonParser.parseReader(reader).getAsJsonObject();
        String item = id(obj, "item");
        if (!item.matches("eotp_core:photomask_[a-z][a-z0-9_]*") || item.equals("eotp_core:photomask_blank"))
            throw invalid(key, "use a unique eotp_core:photomask_<name> item ID");
        String color = string(obj, "color");
        if (!color.matches("#[A-Fa-f0-9]{6}")) throw invalid(key, "expected #RRGGBB");
        var edges = new HashSet<Integer>();
        var path = new ArrayList<Integer>();
        for (JsonElement stroke : obj.getAsJsonArray("strokes")) {
            if (stroke.getAsJsonArray().size() < 2) throw invalid(key, "stroke requires two points");
            int from = -1;
            for (JsonElement pt : stroke.getAsJsonArray()) {
                var xy = pt.getAsJsonArray();
                if (xy.size() != 2) throw invalid(key, "point is [x,y]");
                int x = integer(xy.get(0)), y = integer(xy.get(1));
                if (x < 0 || x >= 5 || y < 0 || y >= 5) throw invalid(key, "socket outside grid");
                int to = x + y * 5;
                if (from >= 0) {
                    int step = CircuitTrace.step(from, to);
                    if (step == 0) throw invalid(key, "use a horizontal, vertical or 45 degree line");
                    for (int a = from; a != to; a += step) {
                        if (edges.add(CircuitTrace.edge(a, a + step))) path.add(a * 25 + a + step);
                    }
                }
                from = to;
            }
        }
        if (edges.isEmpty()) throw invalid(key, "missing drawing");
        return new CircuitPattern(key, item, string(obj, "name"), string(obj, "pattern_name"),
                obj.has("order") ? integer(obj.get("order")) : 0, Integer.parseInt(color.substring(1), 16),
                id(obj, "board"), id(obj, "silicon"), id(obj, "result"), Set.copyOf(edges), List.copyOf(path));
    }

    private static int integer(JsonElement el) {
        if (!el.isJsonPrimitive() || !el.getAsJsonPrimitive().isNumber()) throw invalid("number", "expected integer");
        return el.getAsBigDecimal().intValueExact();
    }
    private static String string(JsonObject obj, String key) {
        var value = obj.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()
                || value.getAsString().isBlank()) throw invalid(key, "missing string");
        return value.getAsString().strip();
    }
    private static String id(JsonObject obj, String key) {
        String s = string(obj, key);
        if (!s.matches("[a-z0-9_.-]+:[a-z0-9][a-z0-9_/.-]*") || s.contains("..") || s.contains("//") || s.endsWith("/") || s.equals("minecraft:air"))
            throw invalid(key, "invalid item ID " + s);
        return s;
    }
    private static IllegalArgumentException invalid(String key, String why) {
        return new IllegalArgumentException("Photomask " + key + " — " + why);
    }
}
