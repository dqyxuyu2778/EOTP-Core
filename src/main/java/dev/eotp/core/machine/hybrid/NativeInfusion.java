package dev.eotp.core.machine.hybrid;

import com.leclowndu93150.thaumaturge.api.infusion.InfusionCraftedEvent;
import com.leclowndu93150.thaumaturge.content.infusion.*;
import com.leclowndu93150.thaumaturge.content.research.ResearchProgressionEvents;
import com.mojang.serialization.JsonOps;
import dev.eotp.core.progression.mixin.OriginalMatrixAccess;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.common.NeoForge;

/** Adapts a live Thaumaturge job without cloning or registering a second recipe. */
final class NativeInfusion {
    final InfusionCraftJob work;
    private final List<ItemStack> physical;
    private final String definition;
    private InfusionJobRecipe checked;

    NativeInfusion(InfusionCraftJob work, List<ItemStack> physical, String definition) {
        this.work = work;
        this.physical = physical.stream().map(ItemStack::copy).toList();
        this.definition = definition;
    }

    static InfusionInput input(HybridRecipe.Input setup) {
        if (!setup.fluids().isEmpty() || setup.items().isEmpty() || setup.catalyst().getCount()!=1
                || setup.items().stream().anyMatch(s -> s.getCount()!=1)) return null;
        return new InfusionInput(setup.catalyst().copy(),setup.items().stream().map(ItemStack::copy).toList());
    }

    static Component locked(ServerLevel level, InfusionRecipeMatcher.Match match) {
        Component research = match.recipe().researchGate().map(g ->
                OriginalMatrixAccess.eotp$researchName(level,g.entry())).orElseGet(() -> Component.literal(match.holder().id().toString()));
        return Component.translatable("message.thaumaturge.infusion.research_locked",research);
    }

    private static String definition(InfusionJobRecipe recipe, HolderLookup.Provider regs) {
        var json = Recipe.CODEC.encodeStart(regs.createSerializationContext(JsonOps.INSTANCE),recipe).getOrThrow();
        return GsonHelper.toStableString(json);
    }

    static NativeInfusion start(InfusionJobRecipe recipe, InfusionCraftJob work, InfusionInput input, HolderLookup.Provider regs) {
        if (work==null || work.result().isEmpty() || work.ingredients().size()!=input.components().size()) return null;
        NativeInfusion job = new NativeInfusion(work,input.components(),definition(recipe,regs));
        job.checked = recipe;
        return job;
    }

    boolean sameInputs(HybridRecipe.Input staged) {
        if (!staged.fluids().isEmpty() || staged.items().size()!=physical.size()
                || !ItemStack.matches(staged.catalyst(),work.catalyst())) return false;
        for (int i=0;i<physical.size();i++) if (!ItemStack.matches(physical.get(i),staged.items().get(i))) return false;
        return true;
    }

    boolean matches(Recipe<?> current, HybridRecipe.Input staged, ServerLevel level) {
        if (!(current instanceof InfusionJobRecipe recipe) || !sameInputs(staged)) return false;
        if (recipe==checked) return true;
        return verifyDefinition(recipe,staged,level.registryAccess(),level);
    }

    // A data reload may rebind tags even if the recipe's JSON is unchanged.
    boolean verifyDefinition(InfusionJobRecipe recipe, HybridRecipe.Input staged, HolderLookup.Provider regs, ServerLevel level) {
        var input = input(staged);
        if (input==null || !definition.equals(definition(recipe,regs)) || !recipe.matches(input,level)) return false;
        checked = recipe;
        return true;
    }

    CompoundTag save(HolderLookup.Provider regs) {
        var ops = regs.createSerializationContext(NbtOps.INSTANCE);
        CompoundTag tag = new CompoundTag();
        tag.putString("Definition",definition);
        tag.put("Work",InfusionCraftJob.CODEC.encodeStart(ops,work).getOrThrow());
        tag.put("Inputs",ItemStack.CODEC.listOf().encodeStart(ops,physical).getOrThrow());
        return tag;
    }

    static NativeInfusion load(CompoundTag tag, int count, HolderLookup.Provider regs) {
        String definition = tag.getString("Definition");
        if (count<1 || definition.isEmpty() || !tag.contains("Work") || !tag.contains("Inputs")) return null;
        var ops = regs.createSerializationContext(NbtOps.INSTANCE);
        var work = InfusionCraftJob.CODEC.parse(ops,tag.get("Work")).result().orElse(null);
        var inputs = ItemStack.CODEC.listOf().parse(ops,tag.get("Inputs")).result().orElse(null);
        if (work==null || work.ingredients().size()!=count || work.result().isEmpty() || work.catalyst().getCount()!=1
                || inputs==null || inputs.size()!=count || inputs.stream().anyMatch(s -> s.getCount()!=1)) return null;
        return new NativeInfusion(work,inputs,definition);
    }

    static ItemStack remainder(ItemStack item) {
        return item.getItem().hasCraftingRemainingItem(item)
                ? item.getItem().getCraftingRemainingItem(item) : ItemStack.EMPTY;
    }

    void finish(ServerLevel level, BlockPos pos, HybridPedestal core, List<HybridPedestal> stands) {
        var player = work.player().map(level.getServer().getPlayerList()::getPlayer).orElse(null);
        var output = OriginalMatrixAccess.eotp$keepWear(work.result(),work.catalyst());
        for (var stand : stands) stand.setItem(remainder(stand.getItem()));
        var event = NeoForge.EVENT_BUS.post(new InfusionCraftedEvent(level,pos,player,work.catalyst().copy(),output));
        var result = event.getResult();
        core.finishOrdinary(result);
        if (player!=null && !result.isEmpty()) {
            player.awardStat(Stats.ITEM_CRAFTED.get(result.getItem()),result.getCount());
            ResearchProgressionEvents.recordCrafted(player,result);
        }
    }
}
