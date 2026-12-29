package dev.eotp.core.integration.wood;

import dev.eotp.core.EOTPCore;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.dispenser.BoatDispenseItemBehavior;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;

/** Vanilla wood components shared by the decorative orchard trees and soda forests. */
public final class RealmWoods {
    private static final List<Family> FAMILIES = new ArrayList<>();
    private static final TagKey<Block> SODA_SOIL = BlockTags.create(EOTPCore.id("soda/sapling_soil"));
    private RealmWoods() {}

    public static void add(String key, MapColor color, Supplier<? extends Block> log, Supplier<? extends Block> leaves) {
        FAMILIES.add(new Family(key, color, log, leaves));
    }

    public static void register(IEventBus bus) {
        bus.addListener(RealmWoods::addSigns);
        bus.addListener(RealmWoods::setup);
        if (FMLEnvironment.dist == Dist.CLIENT) Client.listen(bus);
    }

    public static void display(CreativeModeTab.Output output) {
        for (var family : FAMILIES) family.inventory.forEach(item -> output.accept(item.get()));
    }

    private static void addSigns(BlockEntityTypeAddBlocksEvent e) {
        for (var f : FAMILIES) {
            e.modify(BlockEntityType.SIGN, f.sign.get(), f.wall.get());
            e.modify(BlockEntityType.HANGING_SIGN, f.hanging.get(), f.wallHanging.get());
        }
    }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            var fire = (FireBlock) Blocks.FIRE;
            var pot = (FlowerPotBlock) Blocks.FLOWER_POT;
            for (var f : FAMILIES) {
                pot.addPlant(EOTPCore.id(f.key + "_sapling"), f.potted);
                fire.setFlammable(f.log.get(), 5, 5);
                fire.setFlammable(f.leaves.get(), 30, 60);
                for (var wood : f.logs) fire.setFlammable(wood.get(), 5, 5);
                for (var wood : f.boards) fire.setFlammable(wood.get(), 5, 20);
                DispenserBlock.registerBehavior(f.boat.get(), new BoatDispenseItemBehavior(f.boatType()));
                DispenserBlock.registerBehavior(f.chestBoat.get(), new BoatDispenseItemBehavior(f.boatType(), true));
            }
        });
    }

    private static final class Client {
        static void listen(IEventBus bus) { bus.addListener(Client::init); }
        static void init(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                for (var f : FAMILIES) net.minecraft.client.renderer.Sheets.addWoodType(f.type);
            });
        }
    }

    private static final class Family {
        final String key;
        final WoodType type;
        final MapColor color;
        final Supplier<? extends Block> log, leaves;
        final Supplier<? extends Block> sign, wall, hanging, wallHanging;
        final Supplier<FlowerPotBlock> potted;
        final Supplier<BoatItem> boat, chestBoat;
        final List<Supplier<? extends Item>> inventory = new ArrayList<>();
        final List<Supplier<? extends Block>> boards = new ArrayList<>(), logs = new ArrayList<>();

        Family(String key, MapColor color, Supplier<? extends Block> log, Supplier<? extends Block> leaves) {
            this.key = key;
            this.color = color;
            this.log = log;
            this.leaves = leaves;
            this.type = WoodType.register(new WoodType(EOTPCore.id(key).toString(), BlockSetType.OAK));

            var sapling = itemBlock(key + "_sapling", () -> new RealmSapling(key, key.startsWith("soda_")));
            potted = EOTPCore.BLOCKS.register("potted_" + key + "_sapling", () -> new FlowerPotBlock(
                    () -> (FlowerPotBlock) Blocks.FLOWER_POT, sapling, BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_OAK_SAPLING)));
            logs.add(itemBlock(key + "_wood", () -> new RotatedPillarBlock(props(Blocks.OAK_WOOD))));
            logs.add(itemBlock("stripped_" + key + "_log", () -> new RotatedPillarBlock(props(Blocks.STRIPPED_OAK_LOG))));
            logs.add(itemBlock("stripped_" + key + "_wood", () -> new RotatedPillarBlock(props(Blocks.STRIPPED_OAK_WOOD))));
            var planks = itemBlock(key + "_planks", () -> new Block(props(Blocks.OAK_PLANKS)));
            boards.add(planks);
            boards.add(itemBlock(key + "_stairs", () -> new StairBlock(planks.get().defaultBlockState(), props(Blocks.OAK_STAIRS))));
            boards.add(itemBlock(key + "_slab", () -> new SlabBlock(props(Blocks.OAK_SLAB))));
            boards.add(itemBlock(key + "_fence", () -> new FenceBlock(props(Blocks.OAK_FENCE))));
            boards.add(itemBlock(key + "_fence_gate", () -> new FenceGateBlock(type, props(Blocks.OAK_FENCE_GATE))));
            itemBlock(key + "_button", () -> new ButtonBlock(type.setType(), 30, props(Blocks.OAK_BUTTON)));
            itemBlock(key + "_pressure_plate", () -> new PressurePlateBlock(type.setType(), props(Blocks.OAK_PRESSURE_PLATE)));
            itemBlock(key + "_door", () -> new DoorBlock(type.setType(), props(Blocks.OAK_DOOR)));
            itemBlock(key + "_trapdoor", () -> new TrapDoorBlock(type.setType(), props(Blocks.OAK_TRAPDOOR)));

            sign = EOTPCore.BLOCKS.register(key + "_sign", () -> new StandingSignBlock(type, props(Blocks.OAK_SIGN)));
            wall = EOTPCore.BLOCKS.register(key + "_wall_sign", () -> new WallSignBlock(type, props(Blocks.OAK_WALL_SIGN).lootFrom(sign)));
            hanging = EOTPCore.BLOCKS.register(key + "_hanging_sign", () -> new CeilingHangingSignBlock(type, props(Blocks.OAK_HANGING_SIGN)));
            wallHanging = EOTPCore.BLOCKS.register(key + "_wall_hanging_sign",
                    () -> new WallHangingSignBlock(type, props(Blocks.OAK_WALL_HANGING_SIGN).lootFrom(hanging)));
            inventory.add(EOTPCore.ITEMS.register(key + "_sign", () -> new SignItem(new Item.Properties().stacksTo(16), sign.get(), wall.get())));
            inventory.add(EOTPCore.ITEMS.register(key + "_hanging_sign", () -> new HangingSignItem(hanging.get(), wallHanging.get(), new Item.Properties().stacksTo(16))));
            boat = EOTPCore.ITEMS.register(key + "_boat", () -> new BoatItem(false, boatType(), new Item.Properties().stacksTo(1)));
            chestBoat = EOTPCore.ITEMS.register(key + "_chest_boat", () -> new BoatItem(true, boatType(), new Item.Properties().stacksTo(1)));
            inventory.add(boat);
            inventory.add(chestBoat);
        }

        private BlockBehaviour.Properties props(Block b) { return BlockBehaviour.Properties.ofFullCopy(b).mapColor(color); }
        private Boat.Type boatType() { return Boat.Type.valueOf("EOTP_CORE_" + key.toUpperCase(Locale.ROOT)); }
        private <T extends Block> Supplier<T> itemBlock(String id, Supplier<T> factory) {
            var block = EOTPCore.BLOCKS.register(id, factory);
            inventory.add(EOTPCore.ITEMS.registerSimpleBlockItem(block));
            return block;
        }
    }

    private static final class RealmSapling extends SaplingBlock {
        private final boolean soda;
        RealmSapling(String id, boolean soda) {
            super(new TreeGrower(EOTPCore.id(id).toString(), Optional.empty(), Optional.of(
                    ResourceKey.create(Registries.CONFIGURED_FEATURE, EOTPCore.id("saplings/" + id))), Optional.empty()),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));
            this.soda = soda;
        }

        @Override protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return super.mayPlaceOn(state, level, pos) || (soda && state.is(SODA_SOIL));
        }
    }
}
