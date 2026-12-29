package dev.eotp.core.botanical;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** One loose item becomes one jelly at the same position. The flower supplies the mana rule. */
public record JellyRecipe(Ingredient input, ItemStack output) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<JellyRecipe> CODEC = RecordCodecBuilder.mapCodec(b -> b.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(JellyRecipe::input),
            ItemStack.SINGLE_ITEM_CODEC.fieldOf("result").forGetter(JellyRecipe::output)
    ).apply(b, JellyRecipe::new));

    static final class Serializer implements RecipeSerializer<JellyRecipe> {
        private static final StreamCodec<RegistryFriendlyByteBuf, JellyRecipe> NETWORK =
                StreamCodec.composite(Ingredient.CONTENTS_STREAM_CODEC, JellyRecipe::input,
                        ItemStack.STREAM_CODEC, JellyRecipe::output, JellyRecipe::new);
        public MapCodec<JellyRecipe> codec() { return CODEC; }
        public StreamCodec<RegistryFriendlyByteBuf, JellyRecipe> streamCodec() { return NETWORK; }
    }

    @Override public boolean matches(SingleRecipeInput recipe, Level level) { return input.test(recipe.item()); }
    @Override public ItemStack assemble(SingleRecipeInput recipe, HolderLookup.Provider access) { return output.copy(); }
    @Override public ItemStack getResultItem(HolderLookup.Provider access) { return output.copy(); }
    @Override public boolean canCraftInDimensions(int w, int h) { return false; }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeType<?> getType() { return BotanicalContent.JELLY_TYPE.get(); }
    @Override public RecipeSerializer<?> getSerializer() { return BotanicalContent.JELLY_SERIALIZER.get(); }
}

