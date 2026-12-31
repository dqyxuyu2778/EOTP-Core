package dev.eotp.core.compat.lychee;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.neoforge.fluids.FluidStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static mezz.jei.api.recipe.RecipeIngredientRole.*;
import static org.junit.jupiter.api.Assertions.*;

class ConversionSlotsTest {
    @BeforeAll static void bootstrap() {
        if (LoadingModList.get() == null) LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final class Slot {
        final RecipeIngredientRole role;
        final int x, y;
        ItemStack item;
        Fluid fluid;
        long amount;
        boolean padding, frame, rendered;
        IIngredientRenderer<FluidStack> bucket;

        Slot(RecipeIngredientRole role, int x, int y) { this.role = role; this.x = x; this.y = y; }

        @SuppressWarnings("unchecked")
        IRecipeSlotBuilder builder() {
            return (IRecipeSlotBuilder) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{IRecipeSlotBuilder.class}, (self, method, args) -> {
                        switch (method.getName()) {
                            case "setBackground" -> frame = args[1].equals(-1) && args[2].equals(-1);
                            case "setHoverPadding" -> padding = List.of(args).equals(List.of(1, 1, 1, 1));
                            case "addItemStack" -> item = (ItemStack) args[0];
                            case "addFluidStack" -> { fluid = (Fluid) args[0]; amount = (long) args[1]; }
                            case "setFluidRenderer" -> rendered = List.of(args).equals(List.of(1000L, false, 16, 16));
                            case "setCustomRenderer" -> {
                                assertSame(NeoForgeTypes.FLUID_STACK, args[0]);
                                bucket = (IIngredientRenderer<FluidStack>) args[1];
                            }
                            default -> fail(method.toString());
                        }
                        return self;
                    });
        }
    }

    private final List<Slot> slots = new ArrayList<>();
    private final ConversionSlots page = new ConversionSlots((IRecipeLayoutBuilder) Proxy.newProxyInstance(
            getClass().getClassLoader(), new Class<?>[]{IRecipeLayoutBuilder.class}, (self, method, args) -> {
                assertEquals("addSlot", method.getName());
                var slot = new Slot((RecipeIngredientRole) args[0], (int) args[1], (int) args[2]);
                slots.add(slot);
                return slot.builder();
            }), null);

    private Slot at(int i, RecipeIngredientRole role, int x, int y) {
        Slot s = slots.get(i);
        assertEquals(role, s.role);
        assertEquals(x, s.x);
        assertEquals(y, s.y);
        assertTrue(s.padding && s.frame);
        return s;
    }

    @Test void bucketArtQueriesTheSourceFluidAndKeepsStateText() {
        var water = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 2);
        List<Component> lines = List.of(Component.literal("level=0"));
        assertTrue(ConversionSlots.displayable(water));
        page.target(water, false, () -> lines);
        page.results(Blocks.LAVA.defaultBlockState(), ItemStack.EMPTY, ItemStack.EMPTY);
        assertEquals(2, slots.size());
        Slot left = at(0, RENDER_ONLY, 12, 42);
        assertSame(Fluids.WATER, left.fluid);
        assertNull(left.item);
        assertEquals(1000L, left.amount);
        assertSame(lines, left.bucket.getTooltip(new FluidStack(left.fluid, 1000), TooltipFlag.NORMAL));
        Slot right = at(1, RENDER_ONLY, 143, 30);
        assertSame(Fluids.LAVA, right.fluid);
        assertTrue(right.rendered);
        assertEquals(1000L, right.amount);
    }

    @Test void multipleIngredientTargetAndFilledJarPreserveComponents() {
        page.target(Blocks.WATER.defaultBlockState(), true, List::of);
        var jar = new ItemStack(Items.GLASS_BOTTLE, 2);
        jar.set(DataComponents.CUSTOM_NAME, Component.literal("stored entity"));
        page.results(null, jar, ItemStack.EMPTY);
        assertEquals(2, slots.size());
        at(0, RENDER_ONLY, 12, 50);
        var placed = at(1, OUTPUT, 143, 30).item;
        assertNotSame(jar, placed);
        assertTrue(ItemStack.matches(jar, placed));
    }

    @Test void replacementAndReturnedContainerHaveDistinctSlots() {
        page.results(Blocks.BUDDING_AMETHYST.defaultBlockState(), ItemStack.EMPTY, new ItemStack(Items.BUCKET));
        assertEquals(2, slots.size());
        assertTrue(at(0, RENDER_ONLY, 132, 30).item.is(Items.BUDDING_AMETHYST));
        assertTrue(at(1, OUTPUT, 151, 30).item.is(Items.BUCKET));
    }

    @Test void twoTriggersUseCatalystsAndAirDoesNotBecomeAnOutput() {
        page.trigger(Items.TNT.getDefaultInstance(), 10);
        page.trigger(Items.TNT.getDefaultInstance(), 29);
        page.target(Blocks.STONE.defaultBlockState(), false, List::of);
        page.results(Blocks.AIR.defaultBlockState(), new ItemStack(Items.EMERALD), ItemStack.EMPTY);
        assertEquals(4, slots.size());
        at(0, CATALYST, 2, 18);
        at(1, CATALYST, 21, 18);
        assertTrue(at(2, RENDER_ONLY, 12, 42).item.is(Items.STONE));
        assertFalse(ConversionSlots.displayable(Blocks.AIR.defaultBlockState()));
        assertTrue(at(3, OUTPUT, 143, 30).item.is(Items.EMERALD));
    }
}
