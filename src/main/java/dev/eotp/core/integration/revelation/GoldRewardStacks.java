package dev.eotp.core.integration.revelation;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.EOTPCore;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class GoldRewardStacks extends LootModifier {
    private static final MapCodec<GoldRewardStacks> CODEC =
            RecordCodecBuilder.mapCodec(instance -> codecStart(instance).apply(instance, GoldRewardStacks::new));
    private static final int BAG_CHEST_SLOTS = 26;

    private GoldRewardStacks(LootItemCondition[] conditions) {
        super(conditions);
    }

    public static void register(IEventBus bus) {
        var types = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, EOTPCore.MOD_ID);
        types.register("compact_gold_rewards", () -> CODEC);
        types.register(bus);
    }

    @Override public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }

    @Override protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        // A gold bag already holds one trophy when the 27-slot chest table is filled.
        for (int i = loot.size() - 1; i > 0 && loot.size() > BAG_CHEST_SLOTS; i--) {
            ItemStack source = loot.get(i);
            if (!source.isStackable()) continue;
            for (int j = 0; j < i; j++) {
                ItemStack target = loot.get(j);
                if (!ItemStack.isSameItemSameComponents(target, source)) continue;
                int moved = Math.min(source.getCount(), target.getMaxStackSize() - target.getCount());
                if (moved <= 0) continue;
                target.grow(moved);
                source.shrink(moved);
                if (source.isEmpty()) {
                    loot.remove(i);
                    break;
                }
            }
        }
        return loot;
    }
}
