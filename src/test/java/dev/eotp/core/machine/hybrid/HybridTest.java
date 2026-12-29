package dev.eotp.core.machine.hybrid;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.eotp.core.storage.EUKey;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.junit.jupiter.api.*;
import thaumicenergistics_ce.integration.ae2.AEssentiaKey;
import static org.junit.jupiter.api.Assertions.*;

class HybridTest {
    private static RegistryAccess access;
    private static final String FIXTURE = """
        {
          "catalyst": {"item":"minecraft:diamond"},
          "items":[{"item":"minecraft:iron_ingot"},{"item":"minecraft:gold_ingot"}],
          "fluids":[{"id":"minecraft:water","amount":250},{"id":"minecraft:water","amount":750}],
          "costs":[{"kind":"aspect","id":"thaumaturge:aer","amount":6},
                   {"kind":"si_eu","amount":100},{"kind":"mi_eu","amount":777},
                   {"kind":"fe","amount":3600},{"kind":"mana","amount":20},{"kind":"ember","amount":3},
                   {"kind":"source","id":"eotp_core:bubble_source","amount":12},
                   {"kind":"breath","id":"iceandfire:fire_dragon_breath","amount":100},
                   {"kind":"lumen","id":"astralsorcery:aevitas","amount":5}],
          "result":{"id":"minecraft:emerald","count":2},
          "fluid_result":{"id":"minecraft:lava","amount":500},
          "instability":4
        }
        """;

    @BeforeAll static void bootstrap() {
        if (net.neoforged.fml.loading.LoadingModList.get()==null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(),List.of(),List.of(),List.of(),Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        access = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static HybridRecipe parse(String text) {
        return HybridRecipe.CODEC.codec().parse(access.createSerializationContext(JsonOps.INSTANCE),
                JsonParser.parseString(text)).getOrThrow();
    }
    private static HybridRecipe.Input valid() {
        return new HybridRecipe.Input(new ItemStack(Items.DIAMOND),
                List.of(new ItemStack(Items.GOLD_INGOT),new ItemStack(Items.IRON_INGOT)),
                List.of(new FluidStack(Fluids.WATER,900),new FluidStack(Fluids.WATER,300)));
    }

    @Test void physicalInputsBothOutputsAndReorderedTanks() {
        var recipe = parse(FIXTURE);
        assertArrayEquals(new int[]{750,250},recipe.plan(valid()));
        assertEquals(2,recipe.output().orElseThrow().getCount());
        assertTrue(recipe.fluidOutput().orElseThrow().is(Fluids.LAVA));
        assertEquals(500,recipe.fluidOutput().orElseThrow().getAmount());
        assertEquals(9,recipe.costs().size());
        assertEquals(3000,recipe.costs().get(5).units(3));
        var in = valid();
        assertNull(recipe.plan(new HybridRecipe.Input(ItemStack.EMPTY,in.items(),in.fluids())));
        assertNull(recipe.plan(new HybridRecipe.Input(in.catalyst(),List.of(),in.fluids())));
        assertNull(recipe.plan(new HybridRecipe.Input(in.catalyst(),in.items(),List.of())));
        assertNull(recipe.plan(new HybridRecipe.Input(in.catalyst(),in.items(),List.of(new FluidStack(Fluids.WATER,2000)))));
        in.fluids().getFirst().setAmount(749);
        assertNull(recipe.plan(in));
    }

    @Test void overlappingIngredientsAndInvalidRecipes() {
        var one = Ingredient.of(Items.IRON_INGOT);
        var both = Ingredient.of(Items.IRON_INGOT,Items.GOLD_INGOT);
        var inputs = List.of(new ItemStack(Items.IRON_INGOT),new ItemStack(Items.GOLD_INGOT));
        assertArrayEquals(new int[]{1,0}, HybridRecipe.assign(List.of(both,one),inputs,Ingredient::test));
        assertNull(HybridRecipe.assign(List.of(one,one),inputs,Ingredient::test));
        for (String bad : List.of(FIXTURE.replace("mi_eu","si_eu"), FIXTURE.replace("mi_eu","fluid"),
                FIXTURE.replace("mi_eu","source"),FIXTURE.replace("mi_eu","item"),FIXTURE.replace("777","0"),
                FIXTURE.replace("777","-1"),FIXTURE.replace("750","16001"),FIXTURE.replace("500","16001"),
                FIXTURE.replace("aspect","mana"),"{\"catalyst\":{\"item\":\"minecraft:stick\"}}")) {
            assertThrows(RuntimeException.class,()->parse(bad),bad);
        }
    }

    @Test void restartNeverRebillsAndReloadCannotChangeResult() {
        var recipe = parse(FIXTURE);
        var origin = new BlockPos(32,70,45);
        var positions = List.of(origin.offset(-2,-2,0),origin.offset(1,-2,4),origin.offset(-4,0,0),origin.offset(-8,-7,-8));
        var job = HybridJob.start(ResourceLocation.parse("test:fixture"),recipe,positions,.75f,access);
        assertEquals(4,job.due(0));
        job.paid(0,1);
        job.paid(0,1);
        assertEquals(2,job.due(0));
        var resumed = HybridJob.load(job.save(access),origin,access);
        assertNotNull(resumed);
        assertTrue(resumed.matches(parse(FIXTURE),access));
        assertEquals(2,resumed.due(0));
        resumed.paid(0,1);
        resumed.paid(0,1);
        assertEquals(1,resumed.next());
        assertEquals(100,resumed.due(1));
        resumed.paid(1,100);
        assertThrows(IllegalStateException.class,()->resumed.paid(1,100));
        var reload = HybridJob.load(resumed.save(access),origin,access);
        assertFalse(reload.matches(parse(FIXTURE.replace("emerald","gold_ingot")),access));
        assertFalse(reload.matches(parse(FIXTURE.replace("777","500")),access));
        assertTrue(reload.matches(parse(FIXTURE),access));
        assertEquals(2,reload.next());
        assertEquals(777,reload.due(2));
        while (reload.next()>=0) reload.paid(reload.next(),reload.due(reload.next()));
        assertEquals(-1,HybridJob.load(reload.save(access),origin,access).next());
        var broken = reload.save(access);
        broken.putLongArray("Stations",new long[]{positions.getFirst().asLong(),positions.getFirst().asLong()});
        assertNull(HybridJob.load(broken,origin,access));
    }

    @Test void nativeAreaAndStability() {
        assertTrue(HybridJob.inRange(BlockPos.ZERO,new BlockPos(8,3,8)));
        assertTrue(HybridJob.inRange(BlockPos.ZERO,new BlockPos(-8,-7,-8)));
        for (var outside : List.of(BlockPos.ZERO,new BlockPos(0,-2,0),new BlockPos(8,-8,-8),
                new BlockPos(1,4,2),new BlockPos(-9,0,0))) assertFalse(HybridJob.inRange(BlockPos.ZERO,outside));
        assertEquals(1f,HybridMatrix.loss(25,5));
        assertEquals(1f,HybridMatrix.loss(0,6));
        assertEquals(1f,HybridMatrix.loss(-1,7));
        assertEquals(1f,HybridMatrix.loss(-25,8));
    }

    private static final class Network implements MEStorage {
        final Map<AEKey,Long> inventory = new HashMap<>();
        int probes;
        boolean contention;
        boolean extractOnly;
        public Component getDescription() { return Component.literal("Test ME"); }
        public long extract(AEKey key,long max,Actionable mode,IActionSource source) {
            probes++;
            long n = Math.min(max,inventory.getOrDefault(key,0L));
            if (mode==Actionable.MODULATE) {
                if (contention) n/=2;
                inventory.merge(key,-n,Long::sum);
            }
            return n;
        }
        public long insert(AEKey key,long amount,Actionable mode,IActionSource source) {
            if (extractOnly) return 0;
            if (mode==Actionable.MODULATE) inventory.merge(key,amount,Long::sum);
            return amount;
        }
    }

    @Test void noMaterialKeysNoOfflineOrCrossCurrencyDebit() {
        var me = new Network();
        var actor = IActionSource.empty();
        var recipe = parse(FIXTURE);
        AEKey si = recipe.costs().get(1).key(), mi = recipe.costs().get(2).key();
        assertSame(EUKey.SI,si);
        assertSame(EUKey.MI,mi);
        me.inventory.put(si,20_000L);
        me.inventory.put(mi,5L);
        assertEquals(0,HybridProvider.debit(null,actor,si,1));
        assertEquals(0,HybridProvider.debit(me,actor,AEItemKey.of(Items.IRON_INGOT),1));
        assertEquals(0,HybridProvider.debit(me,actor,AEFluidKey.of(Fluids.WATER),1));
        assertEquals(0,HybridProvider.debit(me,actor,null,1));
        assertEquals(0,me.probes);
        assertEquals(0,HybridProvider.debit(me,actor,mi,10));
        assertEquals(1,me.probes);
        assertEquals(Map.of(si,20_000L,mi,5L),me.inventory);
        me.contention = true;
        assertEquals(0,HybridProvider.debit(me,actor,si,200));
        assertEquals(20_000L,me.inventory.get(si));
        me.contention = false;
        assertEquals(60,HybridProvider.debit(me,actor,si,60));
        assertEquals(5,HybridProvider.debit(me,actor,mi,5));
        assertEquals(Map.of(si,19_940L,mi,0L),me.inventory);
    }

    @Test void newProviderAlsoSuppliesEssentia() {
        var me = new Network();
        var aspect = AEssentiaKey.of(ResourceLocation.parse("thaumaturge:aer"));
        me.inventory.put(aspect,4L);
        var registry = new MappedRegistry<>(com.leclowndu93150.thaumaturge.api.aspect.IAspect.REGISTRY_KEY,
                com.mojang.serialization.Lifecycle.stable());
        var holder = Holder.Reference.createStandAlone(registry.asLookup(), ResourceKey.create(
                com.leclowndu93150.thaumaturge.api.aspect.IAspect.REGISTRY_KEY, ResourceLocation.parse("thaumaturge:aer")));
        assertTrue(HybridProvider.drain(me,IActionSource.empty(),holder,1));
        assertEquals(3L,me.inventory.get(aspect));
        assertFalse(HybridProvider.drain(me,IActionSource.empty(),holder,4));
        assertEquals(3L,me.inventory.get(aspect));
        assertTrue(com.leclowndu93150.thaumaturge.api.aspect.IAspectSource.class.isAssignableFrom(HybridProvider.class));
    }

    @Test void extractOnlyNetworkRaceChargesExactlyOnceIncludingFractions() {
        var me = new Network();
        var actor=IActionSource.empty();
        me.extractOnly=true;
        me.contention=true;
        var ember=dev.eotp.core.compat.emberae.EmberKey.INSTANCE;
        me.inventory.put(ember,3000L);
        var recipe=parse(FIXTURE);
        var job=HybridJob.start(ResourceLocation.parse("test:fixture"),recipe,List.of(),1,access);
        assertEquals(3000,job.due(5));
        long paid=HybridProvider.debit(me,actor,ember,job.due(5));
        assertEquals(1500,paid);
        job.paid(5,paid);
        var resumed=HybridJob.load(job.save(access),BlockPos.ZERO,access);
        assertTrue(resumed.matches(recipe,access));
        assertEquals("1.5",recipe.costs().get(5).displayDue(resumed.due(5)));
        me.contention=false;
        resumed.paid(5,HybridProvider.debit(me,actor,ember,resumed.due(5)));
        assertEquals(0,resumed.due(5));
        assertEquals(0L,me.inventory.get(ember));
        assertThrows(IllegalStateException.class,()->resumed.paid(5,1));
    }

    @Test void realFeKeyIsIsolatedFromBothNativeEUs() {
        var flux = com.glodblock.github.appflux.common.me.key.FluxKey.of(
                com.glodblock.github.appflux.common.me.key.type.EnergyType.FE);
        var me = new Network();
        var actor = IActionSource.empty();
        me.inventory.put(flux,1_000_000L);
        assertEquals(0,HybridProvider.debit(me,actor,EUKey.MI,1));
        assertEquals(0,HybridProvider.debit(me,actor,EUKey.SI,1));
        assertEquals(1_000_000L,me.inventory.get(flux));
        assertEquals(1_000_000,HybridProvider.debit(me,actor,flux,1_000_000));
        me.inventory.put(EUKey.MI,100_000L);
        me.inventory.put(EUKey.SI,100_000L);
        assertEquals(0,HybridProvider.debit(me,actor,flux,1));
        assertEquals(100_000L,me.inventory.get(EUKey.SI));
        assertEquals(100_000L,me.inventory.get(EUKey.MI));
    }

    @Test void realPedestalsArePhysicalLockedAndKeepBothOutputsAfterSave() {
        var registry = (MappedRegistry<net.minecraft.world.level.block.Block>)BuiltInRegistries.BLOCK;
        var types = (MappedRegistry<net.minecraft.world.level.block.entity.BlockEntityType<?>>)BuiltInRegistries.BLOCK_ENTITY_TYPE;
        registry.unfreeze();
        types.unfreeze();
        try {
            var center = new HybridStationBlock(HybridStationBlock.Role.CORE);
            var stand = new HybridStationBlock(HybridStationBlock.Role.ITEM);
            var basin = new HybridStationBlock(HybridStationBlock.Role.FLUID);
            Registry.register(registry,ResourceLocation.parse("hybrid_test:core"),center);
            Registry.register(registry,ResourceLocation.parse("hybrid_test:stand"),stand);
            Registry.register(registry,ResourceLocation.parse("hybrid_test:basin"),basin);
            var type = net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(
                    HybridPedestal::new,center,stand,basin).build(null);
            Registry.register(types,ResourceLocation.parse("hybrid_test:pedestal"),type);
            var core = new HybridPedestal(type,BlockPos.ZERO,center.defaultBlockState());
            var item = new HybridPedestal(type,BlockPos.ZERO.east(2),stand.defaultBlockState());
            var fluid = new HybridPedestal(type,BlockPos.ZERO.west(2),basin.defaultBlockState());
            var exec=net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
            var sim=net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;
            assertNull(item.fluids());
            assertNull(fluid.items());
            var water=new FluidStack(Fluids.WATER,1000);
            assertEquals(0,core.fluids().fill(water,exec));
            assertEquals(1000,fluid.fluids().fill(water,sim));
            assertTrue(fluid.liquid().isEmpty());
            assertEquals(1000,fluid.fluids().fill(water,exec));
            var diamonds=new ItemStack(Items.DIAMOND,2);
            assertEquals(1,core.items().insertItem(0,diamonds,true).getCount());
            assertTrue(core.getItem().isEmpty());
            assertEquals(1,core.items().insertItem(0,diamonds,false).getCount());
            assertTrue(item.items().insertItem(0,new ItemStack(Items.EMERALD),false).isEmpty());
            var owner=BlockPos.ZERO.above(2);
            core.claim(owner);
            item.claim(owner);
            fluid.claim(owner);
            assertTrue(item.items().extractItem(0,1,false).isEmpty());
            assertTrue(core.items().extractItem(0,1,false).isEmpty());
            assertTrue(fluid.fluids().drain(water,exec).isEmpty());
            assertTrue(fluid.fluids().drain(500,exec).isEmpty());
            assertEquals(0,fluid.fluids().fill(water,exec));
            assertEquals(1000,fluid.liquid().getAmount());
            item.consume(0);
            fluid.consume(250);
            core.finish(parse(FIXTURE));
            assertEquals(750,fluid.liquid().getAmount());
            assertTrue(item.getItem().isEmpty());
            assertTrue(core.hasOutput());
            assertEquals(2,core.getItem().getCount());
            var previous = new net.minecraft.nbt.CompoundTag();
            core.saveAdditional(previous,access);
            var copy=new HybridPedestal(type,BlockPos.ZERO,center.defaultBlockState());
            copy.loadAdditional(previous,access);
            assertTrue(copy.heldBy(owner));
            copy.release(owner);
            assertEquals(2,copy.items().extractItem(0,64,false).getCount());
            assertEquals(2,copy.items().insertItem(0,diamonds,false).getCount());
            assertEquals(500,copy.fluids().drain(1000,sim).getAmount());
            assertEquals(500,copy.fluids().drain(1000,exec).getAmount());
            assertFalse(copy.hasOutput());
            assertEquals(1,copy.items().insertItem(0,diamonds,false).getCount());
            core.release(owner);
            assertEquals(500,core.fluids().drain(1000,exec).getAmount());
            assertTrue(core.hasOutput());
            assertEquals(2,core.items().extractItem(0,4,false).getCount());
            assertFalse(core.hasOutput());
        } finally {
            types.freeze();
            registry.freeze();
        }
    }
}
