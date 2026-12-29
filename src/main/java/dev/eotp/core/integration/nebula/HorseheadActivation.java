package dev.eotp.core.integration.nebula;

import dev.eotp.core.EOTPCore;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import snownee.lychee.action.CustomAction;
import snownee.lychee.recipes.EntityTickingRecipe;
import snownee.lychee.util.CommonProxy;
import snownee.lychee.util.context.LycheeContext;
import snownee.lychee.util.context.LycheeContextKey;
import snownee.lychee.util.input.ItemStackHolderCollection;

/** Dispatch one Lychee recipe at the click, before Horse.mobInteract handles mounting or feeding. */
@EventBusSubscriber(modid = EOTPCore.MOD_ID)
public final class HorseheadActivation {
    private static final ResourceLocation RECIPE =
            ResourceLocation.fromNamespaceAndPath("kubejs", "nebula/activate_horsehead_nebula_fragment");
    private static final ResourceLocation INPUT =
            ResourceLocation.fromNamespaceAndPath("kubejs", "horsehead_nebula_fragment");
    private static final String ACTION = "eotp_core:activate_horsehead_nebula_fragment";

    private HorseheadActivation() {}

    @EventBusSubscriber(modid = EOTPCore.MOD_ID)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void setup(FMLCommonSetupEvent event) {
            event.enqueueWork(() -> CommonProxy.registerCustomActionListener((id, action, recipe) -> {
                if (!ACTION.equals(id) || !(recipe instanceof EntityTickingRecipe)) return false;
                var data = action.data();
                var input = data.get("item_in");
                var result = data.get("result");
                if (input == null || !input.isJsonPrimitive() || !INPUT.toString().equals(input.getAsString())
                        || result == null || !result.isJsonPrimitive()) return false;
                var output = ResourceLocation.tryParse(result.getAsString());
                if (output == null || INPUT.equals(output)) return false;
                action.applyFunc = (owner, context, times) -> {
                    if (times != 1 || !RECIPE.equals(context.getOrNull(LycheeContextKey.RECIPE_ID))) return;
                    var items = context.getOrNull(LycheeContextKey.ITEM);
                    if (items == null) return;
                    BuiltInRegistries.ITEM.getOptional(output)
                            .ifPresent(item -> items.stacksNeedHandle.add(new ItemStack(item)));
                };
                return true;
            }));
        }
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        var horse = event.getTarget();
        var player = event.getEntity();
        if (event.isCanceled() || horse.getType() != EntityType.HORSE || !horse.isAlive()
                || player.isSpectator() || !player.isAlive()) return;
        // An empty main hand would mount the horse before vanilla ever tried the off hand.
        var hand = event.getHand();
        if (hand == InteractionHand.MAIN_HAND && event.getItemStack().isEmpty()) hand = InteractionHand.OFF_HAND;
        var held = player.getItemInHand(hand);
        if (held.isEmpty() || !INPUT.equals(BuiltInRegistries.ITEM.getKey(held.getItem()))) return;
        var holder = event.getLevel().getRecipeManager().byKey(RECIPE).orElse(null);
        if (holder == null || !(holder.value() instanceof EntityTickingRecipe recipe) || !recipe.ghost()
                || recipe.interval() != 1 || recipe.postActions().size() != 1
                || !(recipe.postActions().getFirst() instanceof CustomAction action)
                || !ACTION.equals(action.id())) return;

        if (event.getLevel() instanceof ServerLevel level) {
            if (!recipe.predicate().matches(level, horse.position(), horse)) return;
            // A fresh context keeps the result local to this click. Ghost recipes never enter the tick cache.
            var context = new LycheeContext();
            context.put(LycheeContextKey.LEVEL, level);
            var loot = context.initLootParams(recipe.getType());
            loot.set(LootContextParams.THIS_ENTITY, horse);
            loot.set(LootContextParams.ORIGIN, horse.position());
            loot.validate();
            var click = new RecipeHolder<>(RECIPE, recipe);
            if (recipe.getType().tryMatch(click, level, context).isEmpty()) return;
            var items = ItemStackHolderCollection.empty();
            context.put(LycheeContextKey.ITEM, items);
            context.put(click);
            recipe.applyPostActions(context, 1);
            if (items.stacksNeedHandle.size() != 1) return;
            var output = items.stacksNeedHandle.getFirst();
            if (output.isEmpty() || output.getCount() != 1) return;
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, output));
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
