package dev.eotp.core.integration.revelation;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.LoadingModList;

class RitualOutputTest {
    @BeforeAll @SuppressWarnings("deprecation")
    static void setup() {
        SharedConstants.tryDetectVersion();
        if (LoadingModList.get() == null) LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        if (ModList.get() == null) ModList.of(List.of(), List.of());
        Bootstrap.bootStrap();
    }

    private final ItemStackHandler center = new ItemStackHandler(1);
    private final RegistryAccess registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private final AtomicInteger taken = new AtomicInteger();
    private CompoundTag job = new CompoundTag();
    private final RitualOutput output = new RitualOutput(() -> job, () -> center, registries, taken::incrementAndGet);
    private final SlotItemHandler slot = new SlotItemHandler(output, 0, 0, 0);

    RitualOutputTest() {
        job.putString("action", "item");
        job.putString("result", "minecraft:diamond");
    }

    @Test void recipeIdAndMatchingIngredientAreNotAnOutput() {
        center.setStackInSlot(0, new ItemStack(Items.DIAMOND));
        assertFalse(slot.hasItem());
        assertFalse(slot.mayPickup(null));
        assertFalse(slot.mayPlace(new ItemStack(Items.APPLE)));
        assertTrue(slot.remove(1).isEmpty());
        slot.set(ItemStack.EMPTY);
        assertEquals(1, center.getStackInSlot(0).getCount());
        assertEquals(0, taken.get());
    }

    @Test void normalPickupConsumesExactlyOneFromTheRealCenter() {
        RitualOutput.store(job, center, new ItemStack(Items.DIAMOND), registries);
        assertTrue(RitualOutput.inCenter(job, center));
        assertTrue(slot.mayPickup(null));
        assertTrue(output.extractItem(0, 1, true).is(Items.DIAMOND));
        assertEquals(0,taken.get());
        assertEquals(1, slot.remove(64).getCount());
        assertTrue(center.getStackInSlot(0).isEmpty());
        assertTrue(slot.remove(1).isEmpty());
        assertEquals(1,taken.get());
    }

    @Test void quickMoveWritesBackOnlyTheRemainder() {
        RitualOutput.store(job,center,new ItemStack(Items.DIAMOND), registries);
        var moving=slot.getItem();
        slot.setByPlayer(moving);
        assertTrue(slot.hasItem());
        moving.shrink(1);
        assertTrue(center.getStackInSlot(0).is(Items.DIAMOND));
        slot.setByPlayer(ItemStack.EMPTY);
        assertTrue(center.getStackInSlot(0).isEmpty());
        assertTrue(slot.getItem().isEmpty());
        assertEquals(1,taken.get());
    }

    @Test void hopperRemovalDoesNotDuplicateOrExposeTheNextInput() {
        RitualOutput.store(job,center,new ItemStack(Items.DIAMOND),registries);
        assertTrue(center.extractItem(0,1,false).is(Items.DIAMOND));
        center.insertItem(0,new ItemStack(Items.APPLE),false);
        assertFalse(slot.mayPickup(null));
        assertTrue(slot.remove(1).isEmpty());
        assertTrue(center.getStackInSlot(0).is(Items.APPLE));
    }

    @Test void occupiedCenterResultSurvivesReopenAndDoesNotConsumeTheInput() {
        center.setStackInSlot(0,new ItemStack(Items.BLAZE_ROD,5));
        RitualOutput.store(job,center,new ItemStack(Items.DIAMOND),registries);
        job=job.copy();
        assertTrue(RitualOutput.buffered(job));
        assertFalse(RitualOutput.inCenter(job,center));
        assertTrue(slot.getItem().is(Items.DIAMOND));
        assertTrue(slot.remove(1).is(Items.DIAMOND));
        assertFalse(RitualOutput.buffered(job));
        assertTrue(RitualOutput.takeRemainder(job,registries,false).isEmpty());
        assertEquals(5,center.getStackInSlot(0).getCount());
        assertEquals(1,taken.get());
    }

    @Test void onBreakReturnsOnlyTheActualOverflowOnce() {
        center.setStackInSlot(0,new ItemStack(Items.PAPER));
        RitualOutput.store(job,center,new ItemStack(Items.DIAMOND),registries);
        assertTrue(RitualOutput.takeRemainder(job,registries,false).is(Items.DIAMOND));
        assertTrue(RitualOutput.takeRemainder(job,registries,false).isEmpty());
        assertTrue(slot.remove(1).isEmpty());
        assertTrue(center.getStackInSlot(0).is(Items.PAPER));
    }
}
