package dev.eotp.core.dimension.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import java.util.ArrayList;
import java.util.List;

public record EndInfusionRecipe(List<Ingredient> ingredients, ItemStack result, int time) implements Recipe<EndInfusionRecipe.Input> {
    public EndInfusionRecipe {
        if (ingredients.size() != 9 || ingredients.getFirst().isEmpty() || time < 1) throw new IllegalArgumentException("Invalid infusion layout or duration");
        ingredients = List.copyOf(ingredients);
    }

    public record Input(List<ItemStack> slots) implements RecipeInput {
        @Override public int size() { return slots.size(); }
        @Override public ItemStack getItem(int slot) { return slots.get(slot); }
    }

    @Override public boolean matches(Input input, Level level) {
        if (input.size() != ingredients.size()) return false;
        for (int i = 0; i < ingredients.size(); i++) {
            Ingredient ingredient = ingredients.get(i);
            ItemStack stack = input.getItem(i);
            if (ingredient.isEmpty() ? !stack.isEmpty() : !ingredient.test(stack)) return false;
        }
        return true;
    }
    @Override public ItemStack assemble(Input input, HolderLookup.Provider registries) { return result.copy(); }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return result; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.addAll(ingredients);
        return list;
    }
    @Override public RecipeType<?> getType() { return EndPedestals.RECIPES.get(); }
    @Override public RecipeSerializer<?> getSerializer() { return EndPedestals.SERIALIZER.get(); }

    public static final class Serializer implements RecipeSerializer<EndInfusionRecipe> {
        private static final MapCodec<EndInfusionRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC.listOf(9,9).fieldOf("ingredients").forGetter(EndInfusionRecipe::ingredients),
                ItemStack.CODEC.fieldOf("result").forGetter(EndInfusionRecipe::result),
                Codec.intRange(1,Integer.MAX_VALUE).fieldOf("time").forGetter(EndInfusionRecipe::time)
        ).apply(i, EndInfusionRecipe::new));
        @Override public MapCodec<EndInfusionRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf,EndInfusionRecipe> streamCodec() {
            return StreamCodec.of((buf, recipe) -> {
                for (Ingredient ing : recipe.ingredients) Ingredient.CONTENTS_STREAM_CODEC.encode(buf, ing);
                ItemStack.STREAM_CODEC.encode(buf, recipe.result);
                buf.writeVarInt(recipe.time);
            }, buf -> {
                List<Ingredient> items = new ArrayList<>(9);
                for (int i=0; i<9; i++) items.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buf));
                return new EndInfusionRecipe(items, ItemStack.STREAM_CODEC.decode(buf), buf.readVarInt());
            });
        }
    }
}
