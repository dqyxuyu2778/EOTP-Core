package dev.eotp.core.integration.hymn;

import dev.eotp.core.EOTPCore;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = "eotp_core")
public final class HymnVoidConversion {
    private static final String LAUNCH_Y = "eotp_hymn_launch_y";
    private static final String SUSPENDED = "eotp_hymn_at_void";
    public static final ResourceLocation RESULT = id("hymn_crystal");
    private static final ResourceLocation SLAG = id("ambrosium_slag");
    public static final List<ResourceLocation> INPUTS = List.of(id("material_holystone_fragment"),
            id("spirit_holystone_fragment"), id("soul_holystone_fragment"), SLAG);

    // Keep the original public INPUTS and RESULT for CorePonder's hymn scene.
    static final Recipe HYMN = new Recipe(EOTPCore.id("hymn_void_conversion"), INPUTS, SLAG, RESULT);
    private static final ResourceLocation GOLDEN_ICE = id("golden_apple_ice");
    static final Recipe APPLE = new Recipe(EOTPCore.id("green_apple_void_conversion"),
            List.of(id("apple_ice"), id("green_apple_ice"), GOLDEN_ICE), GOLDEN_ICE,
            EOTPCore.id("budding_green_apple_crystal"));
    static final List<Recipe> RECIPES = List.of(HYMN, APPLE);

    record Recipe(ResourceLocation id, List<ResourceLocation> inputs, ResourceLocation anchor, ResourceLocation result) {
        boolean available() {
            return BuiltInRegistries.ITEM.containsKey(result)
                    && inputs.stream().allMatch(BuiltInRegistries.ITEM::containsKey);
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("kubejs", path);
    }

    private static ResourceLocation keyOf(ItemEntity entity) {
        return BuiltInRegistries.ITEM.getKey(entity.getItem().getItem());
    }

    private static Recipe recipeFor(ItemEntity entity) {
        var key = keyOf(entity);
        if (HYMN.inputs().contains(key)) return HYMN;
        // A partial pack overlay must not suspend unrelated or unconvertible ice.
        return APPLE.inputs().contains(key) && APPLE.available() ? APPLE : null;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel) || !(event.getEntity() instanceof ItemEntity item)
                || recipeFor(item) == null) return;
        var data = item.getPersistentData();
        if (!data.contains(LAUNCH_Y)) data.putDouble(LAUNCH_Y, item.getY());
    }

    @SubscribeEvent
    public static void atVoid(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ItemEntity anchor) || !(anchor.level() instanceof ServerLevel level)) return;
        int floor = level.getMinBuildHeight();
        if (anchor.getY() >= floor && !anchor.isNoGravity()) return;
        if (!anchor.isAlive()) return;
        var recipe = recipeFor(anchor);
        if (recipe == null) return;
        var data = anchor.getPersistentData();
        if (anchor.getY() >= floor) {
            if (data.getBoolean(SUSPENDED)) {
                anchor.setNoGravity(false);
                data.remove(SUSPENDED);
            }
            return;
        }
        anchor.setPos(anchor.getX(), floor - 1, anchor.getZ());
        anchor.setDeltaMovement(Vec3.ZERO);
        anchor.setNoGravity(true);
        data.putBoolean(SUSPENDED, true);
        if (anchor.tickCount % 5 != 0 || !recipe.anchor().equals(keyOf(anchor))) return;
        Item crystal = BuiltInRegistries.ITEM.getOptional(recipe.result()).orElse(null);
        if (crystal == null) return;

        var nearby = level.getEntitiesOfClass(ItemEntity.class, anchor.getBoundingBox().inflate(4),
                e -> e.isAlive() && e.getY() < floor && recipe.inputs().contains(keyOf(e))
                        && anchor.distanceToSqr(e) <= 16);
        var batch = new ArrayList<ItemEntity>(recipe.inputs().size());
        for (var key : recipe.inputs()) {
            var input = key.equals(recipe.anchor()) ? anchor : nearby.stream()
                    .filter(e -> key.equals(keyOf(e)))
                    .findFirst().orElse(null);
            if (input == null) return;
            batch.add(input);
        }
        double top = data.contains(LAUNCH_Y) ? data.getDouble(LAUNCH_Y) : floor + 3.5;
        var result = HymnCrystalDrop.form(level, new ItemStack(crystal), anchor.position(), top);
        if (!level.addFreshEntity(result)) return;
        for (var entity : batch) {
            var remaining = entity.getItem().copy();
            remaining.shrink(1);
            if (remaining.isEmpty()) entity.discard();
            else entity.setItem(remaining);
        }
    }
}
