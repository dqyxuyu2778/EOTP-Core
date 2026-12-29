package dev.eotp.core.material;

import com.google.gson.JsonParser;
import dev.eotp.core.EOTPCore;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredItem;

/** The selected materials only. The existing TAIGA and pack metals keep their own registrations. */
public final class MetallurgyMaterials {
    private record Metal(DeferredItem<Item> ingot, DeferredItem<BlockItem> block) {}
    private static final Map<String, Metal> METALS = new LinkedHashMap<>();

    private MetallurgyMaterials() {}

    public static void register() {
        try (var stream = Objects.requireNonNull(MetallurgyMaterials.class.getResourceAsStream("/eotp_metallurgy.json"));
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            for (var value : JsonParser.parseReader(reader).getAsJsonArray()) {
                String key = value.getAsString();
                if (METALS.containsKey(key)) throw new IllegalStateException("Duplicate metal " + key);
                var block = EOTPCore.BLOCKS.register(key + "_block", () ->
                        new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops()));
                METALS.put(key, new Metal(EOTPCore.ITEMS.registerSimpleItem(key + "_ingot"),
                        EOTPCore.ITEMS.registerSimpleBlockItem(block)));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read EOTP metal catalog", e);
        }
        EOTPCore.TABS.register("metallurgy", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.eotp_core.metallurgy"))
                .icon(() -> METALS.get("hepatizon").ingot().toStack())
                .displayItems((params, output) -> METALS.values().forEach(metal -> {
                    output.accept(metal.ingot().get());
                    output.accept(metal.block().get());
                })).build());
    }
}
