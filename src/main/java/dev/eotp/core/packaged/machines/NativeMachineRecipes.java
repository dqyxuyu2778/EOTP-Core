package dev.eotp.core.packaged.machines;

import com.github.L_Ender.cataclysm.crafting.WeaponfusionRecipe;
import com.github.L_Ender.cataclysm.crafting.WeaponfusionRecipeInput;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.ShakerRecipe;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.container.SimpleInput;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModDataComponents;
import com.github.ysbbbbbb.kaleidoscopetavern.item.IHasContainer;
import com.gunmu.northeast_china_delight.crafting.*;
import com.gunmu.northeast_china_delight.item.SeasoningBottleItem;
import com.st0x0ef.stellaris.common.data.recipes.RocketStationRecipe;
import com.st0x0ef.stellaris.common.data.recipes.input.RocketStationInput;
import com.st0x0ef.stellaris.common.blocks.entities.machines.RocketStationEntity;
import divinerpg.recipe.InfusionTableRecipe;
import io.redspace.ironsspellbooks.api.registry.*;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.item.InkItem;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import thelm.packagedauto.util.MiscHelper;
import java.util.*;

/** Calls native recipes; only station-specific inventory conventions are adapted here. */
public final class NativeMachineRecipes {
    private NativeMachineRecipes() {}
    public record Resolved(Object nativeRecipe, List<ItemStack> items, ItemStack choice,
                           List<ItemStack> products, List<ItemStack> returns) {}

    public static ItemStack withoutQuality(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.remove(ModDataComponents.BREW_LEVEL.get());
        return copy;
    }

    public static MachinePackageInfo encode(MachineKind kind, List<ItemStack> raw, ItemStack choice, Level level) {
        if (kind == MachineKind.SCROLL) {
            var resolved = resolve(kind, ResourceLocation.parse("eotp_core:scroll_forge"), raw, choice, true);
            return resolved == null ? invalid(kind) : new MachinePackageInfo(kind, ResourceLocation.parse("eotp_core:scroll_forge"), resolved.items(), resolved.choice());
        }
        // Stable ordering, with JEI's chosen result used to distinguish overlapping recipes.
        var recipes = level.getRecipeManager().getRecipes().stream().filter(h -> supports(kind,h.value())).sorted(Comparator.comparing(h -> h.id().toString())).toList();
        MachinePackageInfo fallback = null;
        for (var holder : recipes) {
            var resolved = resolve(kind, holder.id(), raw, choice, true);
            if (resolved == null) continue;
            var info = new MachinePackageInfo(kind, holder.id(), resolved.items(), resolved.choice());
            if (fallback == null) fallback = info;
            if (choice.isEmpty() || resolved.products().stream().anyMatch(s -> ItemStack.isSameItemSameComponents(s, choice))) return info;
        }
        return fallback == null ? invalid(kind) : fallback;
    }

    private static boolean supports(MachineKind kind, Object recipe) {
        return switch(kind) {
            case DIVINE -> recipe instanceof InfusionTableRecipe;
            case FUSION -> recipe instanceof WeaponfusionRecipe;
            case SHAKER -> recipe instanceof ShakerRecipe;
            case POUND -> recipe instanceof PoundDataRecipe;
            case GRILL -> recipe instanceof GrillDataRecipe;
            case ROCKET -> recipe instanceof RocketStationRecipe;
            case SCROLL -> false;
        };
    }

    private static MachinePackageInfo invalid(MachineKind kind) {
        return new MachinePackageInfo(kind, ResourceLocation.parse("eotp_core:invalid"), List.of(), ItemStack.EMPTY);
    }

    public static Resolved resolve(MachineKind kind, ResourceLocation id, List<ItemStack> raw, ItemStack choice, boolean normalize) {
        var manager = MiscHelper.INSTANCE.getRecipeManager();
        var registries = MiscHelper.INSTANCE.getRegistryAccess();
        Object nativeRecipe = manager.byKey(id).map(RecipeHolder::value).orElse(null);
        var items = new ArrayList<ItemStack>();
        for (ItemStack stack : raw) items.add(stack.copy());
        while (!items.isEmpty() && items.getLast().isEmpty()) items.removeLast();
        if (items.size() > 16) return null;
        List<ItemStack> products = new ArrayList<>(), returns = new ArrayList<>();
        switch (kind) {
            case DIVINE -> {
                if (!(nativeRecipe instanceof InfusionTableRecipe r) || items.size() != 2) return null;
                if (!amount(items, 0, r.input().getCount(), false) || !amount(items, 1, 1, normalize)) return null;
                var input = CraftingInput.of(1, 2, items);
                if (!r.matches(input, null)) return null;
                products.add(r.assemble(input, registries));
                returns.add(items.get(1).copy()); // The original result slot only shrinks the lump.
            }
            case FUSION -> {
                if (!(nativeRecipe instanceof WeaponfusionRecipe r) || items.size() != 2 || !ones(items, normalize)) return null;
                var input = new WeaponfusionRecipeInput(items.get(0), items.get(1));
                if (!r.matches(input, null)) return null;
                products.add(r.assemble(input, registries)); // Native transmuteCopy preserves equipment data.
            }
            case SHAKER -> {
                if (!(nativeRecipe instanceof ShakerRecipe r) || items.size() != r.getIngredients().size() || !ones(items, normalize)) return null;
                // Do not call BottleBlockItem.isValidForShaker: the user explicitly waived its quality floor.
                var input = new SimpleInput(items.stream().map(NativeMachineRecipes::withoutQuality).toList());
                if (!r.matches(input, null)) return null;
                products.add(r.assemble(input, registries));
                for (ItemStack item : items) {
                    if (item.getItem() instanceof IHasContainer container) returns.add(container.getContainerItem().getDefaultInstance());
                    else if (item.getItem() instanceof PotionItem) returns.add(new ItemStack(Items.GLASS_BOTTLE));
                    else returns.add(item.getCraftingRemainingItem());
                }
            }
            case ROCKET -> {
                if (!(nativeRecipe instanceof RocketStationRecipe r) || items.size() != r.getIngredients().size() || items.size() != 14 || !ones(items, normalize)) return null;
                // The native matcher asks its own station for its inventory size, so supply that station.
                var station = new RocketStationEntity(BlockPos.ZERO, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("stellaris:rocket_station")).defaultBlockState());
                var stacks = NonNullList.withSize(15, ItemStack.EMPTY);
                for (int i = 0; i < items.size(); i++) stacks.set(i, items.get(i));
                var input = new RocketStationInput(station, stacks);
                if (!r.matches(input, null)) return null;
                products.add(r.assemble(input, registries).copy());
            }
            case SCROLL -> {
                if (items.size() != 3 || !ones(items, normalize) || !(items.get(0).getItem() instanceof InkItem ink)
                        || !items.get(1).is(Items.PAPER) || !choice.is(ItemRegistry.SCROLL.get())) return null;
                var container = ISpellContainer.get(choice);
                if (container == null || container.getActiveSpells().size() != 1) return null;
                var data = container.getActiveSpells().getFirst();
                // Stored components can retain an older spell/school instance after a registry reload.
                var spell = SpellRegistry.getSpell(data.getSpell().getSpellResource());
                int spellLevel = spell.getMinLevelForRarity(ink.getRarity());
                if (spell == SpellRegistry.none() || !spell.isEnabled() || !spell.allowCrafting() || spellLevel <= 0
                        || !SchoolRegistry.getSchoolsFromFocus(items.get(2)).contains(spell.getSchoolType())) return null;
                var output = new ItemStack(ItemRegistry.SCROLL.get());
                ISpellContainer.createScrollContainer(spell, spellLevel, output);
                if (!ItemStack.isSameItemSameComponents(output, choice)) return null;
                products.add(output);
                nativeRecipe = spell;
            }
            case POUND -> {
                if (!(nativeRecipe instanceof PoundDataRecipe data)) return null;
                var r = data.rule(id);
                if (r == null || items.size() != r.inputs().size() + 1 + (r.resultContainer() == null ? 0 : 1)) return null;
                for (int i = 0; i < r.inputs().size(); i++) {
                    var input = r.inputs().get(i);
                    if (!amount(items, i, input.count(), false) || !input.ingredient().test(items.get(i))) return null;
                    if (input.returnContainer() != null) for (int n = 0; n < input.count(); n++) returns.add(input.returnContainer().copy());
                }
                int toolIndex = r.inputs().size();
                if (!amount(items, toolIndex, 1, normalize) || !r.tool().test(items.get(toolIndex))) return null;
                var tool = items.get(toolIndex);
                // An automation tool must survive all strokes; never complete a recipe with insufficient durability.
                if (tool.isDamageableItem() && tool.getMaxDamage() - tool.getDamageValue() < r.poundTimes()) return null;
                if (r.resultContainer() != null && (!amount(items, toolIndex + 1, 1, normalize) || !items.get(toolIndex + 1).is(r.resultContainer().getItem()))) return null;
                if (r.resultMb() > 0) {
                    var output = r.liquidProduct().copyWithCount(1);
                    output.setDamageValue(SeasoningBottleItem.CAPACITY_MB - r.resultMb());
                    products.add(output);
                } else {
                    // AE may promise only guaranteed minimum outputs; random bonuses are rolled at completion.
                    for (var result : r.results()) if (!result.pooled() && result.chance() >= 1 && result.minCount() > 0) {
                        products.add(result.stack().copyWithCount(result.minCount()));
                    }
                }
                nativeRecipe = r;
            }
            case GRILL -> {
                if (!(nativeRecipe instanceof GrillDataRecipe data)) return null;
                var r = data.rule(id);
                if (r == null || items.size() != 1 + r.seasonings().size() || !ones(items, normalize) || !r.input().test(items.getFirst())) return null;
                if (!r.seasoningsReady(items.subList(1, items.size()).stream().map(ItemStack::getItem).toList())) return null;
                returns.add(items.getFirst().getCraftingRemainingItem());
                for (int i = 1; i < items.size(); i++) {
                    var item = items.get(i);
                    if (SeasoningBottleItem.isBottle(item)) {
                        if (SeasoningBottleItem.remainingMb(item) < SeasoningBottleItem.GRILL_DOSE_MB) return null;
                        returns.add(SeasoningBottleItem.use(item.copy(), SeasoningBottleItem.GRILL_DOSE_MB));
                    } else returns.add(item.getCraftingRemainingItem());
                }
                products.add(r.result().copy());
                nativeRecipe = r;
            }
        }
        return new Resolved(nativeRecipe, List.copyOf(items), choice.copy(), copies(products), copies(returns));
    }

    public static List<ItemStack> finish(Resolved recipe, ServerLevel level) {
        var output = new ArrayList<ItemStack>();
        if (recipe.nativeRecipe() instanceof PoundingRecipes.Recipe pound) {
            output.addAll(pound.resultMb() > 0 ? copies(recipe.products()) : copies(pound.rollResults(level.random)));
            var tool = recipe.items().get(pound.inputs().size()).copy();
            if (tool.isDamageableItem()) tool.hurtAndBreak(pound.poundTimes(), level, null, item -> {});
            if (!tool.isEmpty()) output.add(tool);
        } else output.addAll(copies(recipe.products()));
        output.addAll(copies(recipe.returns()));
        return output;
    }

    private static boolean amount(List<ItemStack> items, int index, int count, boolean normalize) {
        var stack = items.get(index);
        if (stack.isEmpty() || count <= 0 || count > stack.getMaxStackSize()) return false;
        if (normalize) items.set(index, stack.copyWithCount(count));
        return items.get(index).getCount() == count;
    }
    private static boolean ones(List<ItemStack> items, boolean normalize) {
        for (int i = 0; i < items.size(); i++) if (!amount(items, i, 1, normalize)) return false;
        return true;
    }
    public static List<ItemStack> copies(List<ItemStack> stacks) {
        return stacks.stream().filter(s -> !s.isEmpty()).map(ItemStack::copy).toList();
    }
}
