package dev.eotp.core.progression;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.api.research.scan.ScanKeys;
import com.leclowndu93150.thaumaturge.content.research.PlayerKnowledge;
import com.leclowndu93150.thaumaturge.content.research.ResearchManager;
import com.leclowndu93150.thaumaturge.content.research.ResearchGrants;
import com.leclowndu93150.thaumaturge.content.research.pool.AspectPools;
import com.mojang.logging.LogUtils;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.progression.mixin.InitialProgressAccess;
import java.io.IOException;
import java.util.*;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(modid = EOTPCore.MOD_ID)
public final class InitialProgress {
    private static final String DONE = "eotp_core:initial_thaumaturge_spectrum_v1";
    private static OriginalContent catalog;
    private InitialProgress() {}

    @SubscribeEvent
    public static void serverStarted(ServerStartedEvent event) {
        try {
            catalog = OriginalContent.installed();
        } catch (IOException | RuntimeException error) {
            catalog = null;
            LogUtils.getLogger().error("Unable to read original research and advancements, skipping initial progress",error);
        }
    }

    @SubscribeEvent
    public static void serverStopped(ServerStoppedEvent event) { catalog = null; }

    static boolean initialized(CompoundTag playerData) {
        return playerData.getCompound(Player.PERSISTED_NBT_TAG).getBoolean(DONE);
    }

    static void markInitialized(CompoundTag playerData) {
        var persisted = playerData.getCompound(Player.PERSISTED_NBT_TAG);
        persisted.putBoolean(DONE,true);
        playerData.put(Player.PERSISTED_NBT_TAG,persisted);
    }

    // Login precedes the first advancement packet. The client handles that packet as loaded progress.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || catalog == null) return;
        var data = player.getPersistentData();
        if (initialized(data)) return;
        var server = player.server;
        var originals = catalog;
        var research = player.registryAccess().lookupOrThrow(IResearchEntry.REGISTRY_KEY);
        var aspects = player.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY);
        var knowledge = (PlayerKnowledge) ResearchManager.of(player);
        for (var id : originals.flags()) complete(knowledge,id,0);
        research.listElements().forEach(entry -> {
            var id = entry.key().location();
            Integer originalStages = originals.research().get(id);
            if (originalStages != null) complete(knowledge,id,Math.min(originalStages,entry.value().stages().size()));
        });
        aspects.listElements().filter(h -> originals.aspects().contains(h.key().location()))
                .forEach(h -> knowledge.learn(ScanKeys.aspect(h.key())));
        knowledge.queueSync(player);

        var tracker = player.getAdvancements();
        var access = (InitialProgressAccess)(Object)tracker;
        for (var id : originals.advancements()) {
            var holder = server.getAdvancements().get(id);
            if (holder==null || !finish(tracker.getOrStartProgress(holder))) continue;
            access.eotp$stopListening(holder);
            access.eotp$changedProgress().add(holder);
            access.eotp$updateRoot(holder);
        }

        // Grant only the original recipe book unlocks. No XP, loot, group sharing, commands or chat flood.
        var book = player.getRecipeBook();
        boolean changed = false;
        for (var id : originals.bookRecipes()) {
            var holder = server.getRecipeManager().byKey(id).orElse(null);
            if (holder==null || book.contains(holder) || holder.value().isSpecial()) continue;
            book.add(holder);
            changed = true;
        }
        if (changed) book.sendInitialRecipeBook(player);
        markInitialized(data);
    }

    // TT 1.0.7 records scanned research keys and the discovered aspect pool
    // independently. Repair old characters even when their v1 advances were
    // already granted, without awarding points or replaying advancement rewards.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void repairAspectDiscovery(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        AspectPools.seedIfNew(player);
        var knowledge = ResearchManager.of(player);
        var missing = player.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY).listElements()
                .filter(h -> !AspectPools.isDiscovered(player, h) || !knowledge.knows(ScanKeys.aspect(h.key())))
                .toList();
        if (!missing.isEmpty()) ResearchGrants.discoverAspects(player, missing);
    }

    static boolean finish(AdvancementProgress progress) {
        if (progress.isDone()) return false;
        boolean changed = false;
        for (String key : progress.getRemainingCriteria()) changed |= progress.grantProgress(key);
        return changed;
    }

    static void complete(PlayerKnowledge knowledge, ResourceLocation id, int stage) {
        knowledge.learn(id);
        if (stage>knowledge.stageOf(id)) knowledge.setStage(id,stage);
        knowledge.markComplete(id);
    }
}
