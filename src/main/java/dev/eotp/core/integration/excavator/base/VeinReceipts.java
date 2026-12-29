package dev.eotp.core.integration.excavator.base;

import dev.eotp.core.EOTPCore;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Level-local index of delivered, unpaid finite digs. Server-thread only. The level attachment
 * owns only NBT and identifiers. Do not link optional IE/MMCR classes from registration.
 */
public final class VeinReceipts {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, EOTPCore.MOD_ID);
    private static final java.util.function.Supplier<AttachmentType<VeinReceipts>> TYPE =
            ATTACHMENTS.register("vein_excavator_debts", () -> AttachmentType.builder(VeinReceipts::new)
                    .serialize(CompoundTag.CODEC.xmap(VeinReceipts::read, VeinReceipts::write), book -> !book.isEmpty())
                    .build());
    public static final String TRANSACTION = "eotpExcavatorTransaction";

    public static void register(IEventBus bus) { ATTACHMENTS.register(bus); }
    @Nullable public static VeinReceipts existing(ServerLevel level) { return level.getExistingDataOrNull(TYPE); }
    public static VeinReceipts of(ServerLevel level) { return level.getData(TYPE); }
    public void detachIfEmpty(ServerLevel level) {
        if (isEmpty() && processing.isEmpty() && existing(level) == this) level.removeData(TYPE);
    }

    public record Key(String recipe, int x, int z, int radius) {
        public static Key from(CompoundTag tag) {
            return new Key(tag.getString("recipe"), tag.getInt("x"), tag.getInt("z"), tag.getInt("radius"));
        }
    }

    public record Debt(long owner, CompoundTag ticket, int count, int completed) {
        public UUID id() { return ticket.getUUID(TRANSACTION); }
        private void eachUnpaid(Consumer<Key> consumer) {
            var rolls = ticket.getList("rolls", Tag.TAG_COMPOUND);
            for (int i = completed; i < count; i++) consumer.accept(Key.from(rolls.getCompound(i)));
        }
    }

    private final Map<UUID, Debt> debts = new HashMap<>();
    private final Map<Key, Set<UUID>> users = new HashMap<>();
    private final Map<Key, Integer> amounts = new HashMap<>();
    private final Set<UUID> processing = new HashSet<>();

    public boolean isEmpty() { return debts.isEmpty(); }
    public boolean enter(UUID id) { return processing.add(id); }
    public void leave(UUID id) { processing.remove(id); }
    @Nullable public Debt get(UUID id) { return debts.get(id); }
    public int reserved(Key key) { return amounts.getOrDefault(key, 0); }

    public void remember(long owner, CompoundTag ticket, int count, int completed) {
        var id = ticket.getUUID(TRANSACTION);
        if (completed == count) {
            forget(id);
            return;
        }
        var previous = debts.get(id);
        if (previous != null && completed <= previous.completed()) return;
        if (previous != null) forget(id);
        var debt = new Debt(owner, ticket.copy(), count, completed);
        debts.put(id, debt);
        debt.eachUnpaid(key -> {
            users.computeIfAbsent(key, unused -> new HashSet<>()).add(id);
            amounts.merge(key, 1, Integer::sum);
        });
    }

    public void forget(UUID id) {
        var debt = debts.remove(id);
        if (debt == null) return;
        debt.eachUnpaid(key -> {
            var ids = users.get(key);
            if (ids != null && ids.remove(id) && ids.isEmpty()) users.remove(key);
            if (amounts.merge(key, -1, Integer::sum) == 0) amounts.remove(key);
        });
    }

    // Removal is evidence-based. Chunk unload and elapsed time cannot forgive a paid output.
    // A synchronous IE listener may re-enter another controller while this callback is running.
    public void reconcile(Key key, Predicate<Debt> abandoned, Consumer<Debt> collect) {
        var ids = users.get(key);
        if (ids == null) return;
        for (UUID id : List.copyOf(ids)) {
            var debt = debts.get(id);
            if (debt == null || !enter(id)) continue;
            try {
                if (abandoned.test(debt) && debts.get(id) == debt) collect.accept(debt);
            } finally {
                leave(id);
            }
        }
    }

    public CompoundTag write() {
        var list = new ListTag();
        for (Debt debt : debts.values()) {
            var tag = new CompoundTag();
            tag.putLong("owner", debt.owner());
            tag.put("ticket", debt.ticket().copy());
            tag.putInt("count", debt.count());
            tag.putInt("completed", debt.completed());
            list.add(tag);
        }
        var result = new CompoundTag();
        result.put("orders", list);
        return result;
    }

    public static VeinReceipts read(CompoundTag tag) {
        var book = new VeinReceipts();
        for (var entry : tag.getList("orders", Tag.TAG_COMPOUND)) {
            var row = (CompoundTag) entry;
            var ticket = row.getCompound("ticket");
            int count = row.getInt("count"), completed = row.getInt("completed");
            if (!row.contains("owner", Tag.TAG_LONG) || !ticket.hasUUID(TRANSACTION)
                    || completed < 0 || completed >= count || count > 8
                    || ticket.getList("rolls", Tag.TAG_COMPOUND).size() < count) continue;
            book.remember(row.getLong("owner"), ticket, count, completed);
        }
        return book;
    }
}
