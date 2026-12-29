package dev.eotp.core.taiga;

import com.google.gson.JsonParser;
import dev.eotp.core.EOTPCore;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

/** TAIGA material port. Original material definitions: TAIGA, GPL-3.0; see META-INF/taiga. */
public final class TaigaContent {
    public static final Map<String, DeferredBlock<Block>> BLOCKS = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<Item>> ITEMS = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<BlockItem>> BLOCK_ITEMS = new LinkedHashMap<>();
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EOTPCore.MOD_ID);
    private TaigaContent() {}
    public static Block block(String name) { return BLOCKS.get(name).get(); }
    public static String id(String name) { return "taiga_" + name; }
    public static void register(IEventBus bus) {
        try (var in = Objects.requireNonNull(TaigaContent.class.getResourceAsStream("/eotp_taiga.json"));
             var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            var root = JsonParser.parseReader(reader).getAsJsonObject();
            for (var el : root.getAsJsonArray("items")) {
                String name = el.getAsString();
                ITEMS.put(name, EOTPCore.ITEMS.registerSimpleItem(id(name)));
            }
            for (var el : root.getAsJsonArray("blocks")) {
                var b = el.getAsJsonObject();
                String name = b.get("id").getAsString();
                float hardness = b.get("hardness").getAsFloat(), resistance = b.get("resistance").getAsFloat();
                int light = b.get("light").getAsInt();
                boolean ore = name.endsWith("_ore");
                var block = EOTPCore.BLOCKS.register(id(name), () -> {
                    var properties = BlockBehaviour.Properties.of().strength(hardness, resistance)
                        .requiresCorrectToolForDrops().sound(ore ? SoundType.STONE : SoundType.METAL).lightLevel(s -> light);
                    return ore ? new DropExperienceBlock(UniformInt.of(0, 3), properties) : new Block(properties);
                });
                BLOCKS.put(name, block);
                BLOCK_ITEMS.put(name, EOTPCore.ITEMS.registerSimpleBlockItem(block));
            }
        } catch (Exception e) {
            throw new IllegalStateException("Cannot load TAIGA material definitions", e);
        }
        for (String region : List.of("overworld", "nether", "end")) {
            FEATURES.register("taiga_" + region, () -> new TaigaWorldgenFeature(region));
        }
        FEATURES.register(bus);
        EOTPCore.TABS.register("taiga", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.eotp_core.taiga"))
            .icon(() -> ITEMS.get("aurorium_ingot").toStack())
            .displayItems((params, out) -> {
                ITEMS.values().forEach(i -> out.accept(i.get()));
                BLOCK_ITEMS.values().forEach(i -> out.accept(i.get()));
                EOTPCore.displayFluidBuckets(out, "taiga_buckets");
            }).build());
    }
}
