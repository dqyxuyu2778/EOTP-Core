package dev.eotp.core.machine.infuser;

import static dev.eotp.core.machine.infuser.InfuserEntity.*;
import static dev.eotp.core.machine.infuser.InfuserLogic.*;
import static org.junit.jupiter.api.Assertions.*;

import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Ephemeral test fixtures only. No registries, data packs or game worlds are modified. */
class InfuserBatchTest {
    @BeforeAll @SuppressWarnings("deprecation")
    static void setup() {
        SharedConstants.tryDetectVersion();
        if (LoadingModList.get() == null) LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        if (ModList.get() == null) ModList.of(List.of(), List.of());
        Bootstrap.bootStrap();
        dev.eotp.core.machine.processing.WorkTestBootstrap.initialize();
    }

    private static InfusionRecipes.Index fixture() {
        var input = SizedIngredient.of(Items.BRICK, 2);
        var fluid = SizedFluidIngredient.of(Fluids.WATER, 250);
        var infuse = new InfusionRecipes.Infusing(input, fluid, new ItemStack(Items.PAPER, 2), 4, 15);
        var convert = new InfusionRecipes.Conversion(SizedIngredient.of(Items.STICK, 2), new FluidStack(Fluids.WATER, 250));
        return new InfusionRecipes.Index(new WeakReference<>(null),
                List.of(new RecipeHolder<>(ResourceLocation.parse("unit:batch"), infuse)),
                List.of(new RecipeHolder<>(ResourceLocation.parse("unit:feed"), convert)));
    }
    private final ItemStackHandler items = new ItemStackHandler(3);
    private final FluidTank tank = new FluidTank(TANK_MB);
    private final InfuserBatch batch = new InfuserBatch(() -> {});

    @Test void noRegisteredRecipeAcceptsNothing() {
        var empty = new InfusionRecipes.Index(new WeakReference<>(null), List.of(), List.of());
        items.setStackInSlot(WORK, new ItemStack(Items.BRICK, 2));
        items.setStackInSlot(SUPPLY, new ItemStack(Items.STICK, 2));
        tank.setFluid(new FluidStack(Fluids.WATER, 750));
        assertFalse(empty.acceptsFluid(tank.getFluid()));
        assertFalse(empty.acceptsItem(items.getStackInSlot(WORK)));
        assertFalse(empty.acceptsMaterial(items.getStackInSlot(SUPPLY)));
        InfuserBatch.convert(items, tank, empty);
        assertEquals(0, batch.step(items, tank, empty, Rates.BASE, true, CAPACITY_FE));
        assertEquals(750, tank.getFluidAmount());
        assertEquals(2, items.getStackInSlot(WORK).getCount());
        assertEquals(2, items.getStackInSlot(SUPPLY).getCount());
        assertTrue(items.getStackInSlot(RESULT).isEmpty());
    }
    @Test void conversionRequiresBothFeedCountAndSpaceForTheEntireFluid() {
        var index = fixture();
        var one = new ItemStack(Items.STICK);
        assertTrue(index.acceptsMaterial(one));
        assertFalse(index.acceptsItem(one));
        assertTrue(index.acceptsItem(new ItemStack(Items.BRICK)));
        assertTrue(index.acceptsFluid(new FluidStack(Fluids.WATER, 1)));
        assertFalse(index.acceptsFluid(new FluidStack(Fluids.LAVA, 500)));
        items.setStackInSlot(SUPPLY, one);
        InfuserBatch.convert(items, tank, index);
        assertTrue(tank.isEmpty());
        items.setStackInSlot(SUPPLY, new ItemStack(Items.STICK, 5));
        tank.setFluid(new FluidStack(Fluids.WATER, 751));
        InfuserBatch.convert(items, tank, index);
        assertEquals(751, tank.getFluidAmount());
        assertEquals(5, items.getStackInSlot(SUPPLY).getCount());
        tank.setFluid(new FluidStack(Fluids.LAVA, 300));
        InfuserBatch.convert(items, tank, index);
        assertEquals(300, tank.getFluidAmount());
        assertEquals(5, items.getStackInSlot(SUPPLY).getCount());
        tank.setFluid(new FluidStack(Fluids.WATER, 750));
        InfuserBatch.convert(items, tank, index);
        assertEquals(1000, tank.getFluidAmount());
        assertEquals(3, items.getStackInSlot(SUPPLY).getCount());
    }
    @Test void powerLossJamSignalAndSaveReloadDoNotConsumeAnUnfinishedBatch() {
        var index = fixture();
        items.setStackInSlot(WORK, new ItemStack(Items.BRICK, 5));
        tank.setFluid(new FluidStack(Fluids.WATER, 750));
        assertEquals(15, batch.step(items, tank, index, Rates.BASE, true, 15));
        assertEquals(250, batch.progressPermille());
        assertEquals(0, batch.step(items, tank, index, Rates.BASE, false, 15));
        assertEquals(0, batch.step(items, tank, index, Rates.BASE, true, 14));
        items.setStackInSlot(RESULT, new ItemStack(Items.PAPER, 63));
        assertEquals(0, batch.step(items, tank, index, Rates.BASE, true, 15));
        items.setStackInSlot(RESULT, new ItemStack(Items.BRICK));
        assertEquals(0, batch.step(items, tank, index, Rates.BASE, true, 15));
        assertEquals(250, batch.progressPermille());
        var saved = new CompoundTag();
        batch.save(saved, net.minecraft.core.RegistryAccess.EMPTY);
        var loaded = new InfuserBatch(() -> {});
        loaded.load(saved, net.minecraft.core.RegistryAccess.EMPTY);
        items.setStackInSlot(RESULT, new ItemStack(Items.PAPER, 62));
        assertEquals(30, loaded.step(items, tank, index, new Rates(2, 2), true, 30));
        assertEquals(750, loaded.progressPermille());
        assertEquals(750, tank.getFluidAmount());
        assertEquals(5, items.getStackInSlot(WORK).getCount());
        assertEquals(62, items.getStackInSlot(RESULT).getCount());
        assertEquals(15, loaded.step(items, tank, index, Rates.BASE, true, 15));
        assertEquals(0, loaded.progressPermille());
        assertEquals(500, tank.getFluidAmount());
        assertEquals(3, items.getStackInSlot(WORK).getCount());
        assertEquals(64, items.getStackInSlot(RESULT).getCount());
        assertEquals(0, loaded.step(items, tank, index, Rates.BASE, true, 8000));
        assertEquals(2, index.infusions().getFirst().value().output().getCount());
    }
    @Test void cannotTransferProgressAcrossRecipesOrTankContents() {
        var index = fixture();
        items.setStackInSlot(WORK, new ItemStack(Items.BRICK, 2));
        tank.setFluid(new FluidStack(Fluids.WATER, 250));
        assertEquals(15, batch.step(items, tank, index, new Rates(3, 1), true, 15));
        assertEquals(750, batch.progressPermille());
        var replacement = fixture();
        assertEquals(15, batch.step(items, tank, replacement, Rates.BASE, true, 15));
        assertEquals(250, batch.progressPermille());
        tank.setFluid(new FluidStack(Fluids.LAVA, 250));
        assertEquals(0, batch.step(items, tank, replacement, Rates.BASE, true, 15));
        assertEquals(0, batch.progressPermille());
        assertTrue(items.getStackInSlot(RESULT).isEmpty());
        assertEquals(2, items.getStackInSlot(WORK).getCount());
    }
    @Test void nativeRecipeCodecsRoundTripIncludingFluidAndStackCounts() {
        var access = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var ops = access.createSerializationContext(JsonOps.INSTANCE);
        var index = fixture();
        var serializer = InfusionRecipes.codecSerializer(InfusionRecipes.INFUSING_CODEC);
        var conversion = InfusionRecipes.codecSerializer(InfusionRecipes.CONVERSION_CODEC);
        var json = serializer.codec().codec().encodeStart(ops, index.infusions().getFirst().value()).getOrThrow();
        var fromJson = serializer.codec().codec().parse(ops, json).getOrThrow();
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
        try {
            serializer.streamCodec().encode(buf, fromJson);
            conversion.streamCodec().encode(buf, index.conversions().getFirst().value());
            var copy = serializer.streamCodec().decode(buf);
            var feed = conversion.streamCodec().decode(buf);
            assertEquals(4, copy.duration());
            assertEquals(15, copy.power());
            assertEquals(2, copy.input().count());
            assertEquals(2, copy.output().getCount());
            assertEquals(250, copy.fluid().amount());
            assertEquals(2, feed.input().count());
            assertEquals(250, feed.output().getAmount());
            assertTrue(copy.fluid().test(feed.output()));
            assertTrue(copy.matches(new InfusionRecipes.Input(new ItemStack(Items.BRICK, 2), feed.output()), null));
            assertFalse(copy.matches(new InfusionRecipes.Input(new ItemStack(Items.BRICK), feed.output()), null));
            assertEquals(0, buf.readableBytes());
        } finally { buf.release(); }
    }
}
