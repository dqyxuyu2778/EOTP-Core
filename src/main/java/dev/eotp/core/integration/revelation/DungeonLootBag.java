package dev.eotp.core.integration.revelation;

import dev.eotp.core.EOTPCore;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.registries.DeferredItem;

@EventBusSubscriber(modid = EOTPCore.MOD_ID)
public final class DungeonLootBag extends Item {
    private static final String ALTAR_BOSS = "eotp_core:altar_boss";
    private static final Map<ResourceLocation, DeferredItem<DungeonLootBag>> BAGS = new LinkedHashMap<>();
    private static final Map<ResourceLocation, ResourceKey<LootTable>> SCROLLS = new LinkedHashMap<>();
    private final ResourceKey<LootTable> reward;

    private final ResourceKey<LootTable> bagBonus;

    private DungeonLootBag(ResourceKey<LootTable> reward, ResourceKey<LootTable> bagBonus) {
        super(new Properties().stacksTo(1));
        this.reward = reward;
        this.bagBonus = bagBonus;
    }

    public static void register() {
        define("aether:slider", "bronze", "neptune");
        define("aether:valkyrie_queen", "silver", "valkyrie");
        define("aether:sun_spirit", "gold", "phoenix");
        define("deep_aether:eots_controller", "brass", null);
    }

    public static void display(CreativeModeTab.Output out) {
        BAGS.values().forEach(bag -> out.accept(bag.get()));
    }

    private static void define(String entity, String tier, String art) {
        var boss = ResourceLocation.parse(entity);
        var table = ResourceLocation.fromNamespaceAndPath(boss.getNamespace(),
                "chests/dungeon/" + tier + "/" + tier + "_dungeon_reward");
        var reward = ResourceKey.create(Registries.LOOT_TABLE, table);
        var bonus = ResourceKey.create(Registries.LOOT_TABLE, EOTPCore.id("loot_bag/" + tier));
        BAGS.put(boss, EOTPCore.ITEMS.register(tier + "_loot_bag", () -> new DungeonLootBag(reward, bonus)));
        if (art != null) SCROLLS.put(table, ResourceKey.create(Registries.LOOT_TABLE, EOTPCore.id("scroll/" + art)));
    }

    static void markSummoned(Mob mob) {
        if (BAGS.containsKey(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType())))
            mob.getPersistentData().putBoolean(ALTAR_BOSS, true);
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent event) {
        var mob = event.getEntity();
        if (!mob.getPersistentData().getBoolean(ALTAR_BOSS)) return;
        var bag = BAGS.get(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()));
        if (bag != null) event.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), bag.toStack()));
    }

    @SubscribeEvent
    public static void chestLoot(LootTableLoadEvent event) {
        var scroll = SCROLLS.get(event.getName());
        if (scroll != null) event.getTable().addPool(LootPool.lootPool().name("eotp_core_aether_art")
                .add(NestedLootTable.lootTableReference(scroll)).build());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var bag = player.getItemInHand(hand);
        if (player instanceof ServerPlayer owner && level instanceof ServerLevel server) {
            var contents = new SimpleContainer(27);
            if (bag.has(DataComponents.CONTAINER)) {
                bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(contents.getItems());
            } else {
                var params = new LootParams.Builder(server).withParameter(LootContextParams.ORIGIN, player.position())
                        .withOptionalParameter(LootContextParams.THIS_ENTITY, owner).withLuck(owner.getLuck())
                        .create(LootContextParamSets.CHEST);
                var tables = server.getServer().reloadableRegistries();
                // Reserve room for the guaranteed trophy before the chest roll distributes its stacks.
                tables.getLootTable(bagBonus).getRandomItems(params, stack -> contents.addItem(stack));
                tables.getLootTable(reward).fill(contents, params, 0);
                bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents.getItems()));
            }
            if (contents.isEmpty()) bag.shrink(1);
            else {
                contents.addListener(changed -> {
                    if (contents.isEmpty()) bag.setCount(0);
                    else bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents.getItems()));
                    owner.getInventory().setChanged();
                });
                owner.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                        new BagMenu(id, inventory, contents, hand, bag), bag.getHoverName()));
            }
        }
        return InteractionResultHolder.sidedSuccess(bag, level.isClientSide);
    }

    private static final class BagMenu extends ChestMenu {
        private final ItemStack bag;
        private final InteractionHand hand;
        private final int lockedIndex;
        BagMenu(int id, Inventory inventory, SimpleContainer contents, InteractionHand hand, ItemStack bag) {
            super(MenuType.GENERIC_9x3, id, inventory, contents, 3);
            this.bag = bag;
            this.hand = hand;
            lockedIndex = hand == InteractionHand.MAIN_HAND ? inventory.selected : Inventory.SLOT_OFFHAND;
        }
        @Override protected Slot addSlot(Slot slot) {
            if (slot.container instanceof SimpleContainer)
                return super.addSlot(new Slot(slot.container, slot.getContainerSlot(), slot.x, slot.y) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            return super.addSlot(slot);
        }
        @Override public boolean stillValid(Player player) {
            return !bag.isEmpty() && player.getItemInHand(hand) == bag;
        }
        @Override public ItemStack quickMoveStack(Player player, int index) {
            return index >= 0 && index < 27 ? super.quickMoveStack(player, index) : ItemStack.EMPTY;
        }
        @Override public void clicked(int slot, int button, ClickType type, Player player) {
            if (!stillValid(player) || (type == ClickType.SWAP && button == lockedIndex)) return;
            if (slot >= 27 && slot < slots.size() && slots.get(slot).getContainerSlot() == lockedIndex) return;
            if (slot >= 0 && slot < 27 && (type == ClickType.CLONE || type == ClickType.SWAP
                    && !player.getInventory().getItem(button).isEmpty())) return;
            super.clicked(slot, button, type, player);
        }
    }
}
