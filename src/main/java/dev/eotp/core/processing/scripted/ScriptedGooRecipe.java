package dev.eotp.core.processing.scripted;
import com.direwolf20.justdirethings.datagen.recipes.GooSpreadRecipeTag;
import com.direwolf20.justdirethings.common.blockentities.basebe.GooBlockBE_Base;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.crafting.BlockTagIngredient;
public final class ScriptedGooRecipe extends GooSpreadRecipeTag {
    public final GooDefinition definition;
    public ScriptedGooRecipe(GooDefinition d, BlockTagIngredient input, BlockState output, int duration) { super(d.id, input, output, d.tier, duration); definition = d; }
    @Override public boolean matches(GooBlockBE_Base goo, BlockState state) { return goo instanceof ScriptedGooEntity scripted && scripted.definition == definition && super.matches(goo, state); }
    @Override public RecipeType<?> getType() { return definition.recipeType; }
    @Override public RecipeSerializer<?> getSerializer() { return definition.serializer; }
    public static final class Serializer implements RecipeSerializer<ScriptedGooRecipe> {
        private final MapCodec<ScriptedGooRecipe> codec;
        private final StreamCodec<RegistryFriendlyByteBuf, ScriptedGooRecipe> stream;
        public Serializer(GooDefinition d) {
            codec = RecordCodecBuilder.mapCodec(i -> i.group(BlockTagIngredient.CODEC.fieldOf("input").forGetter(ScriptedGooRecipe::getInput), BlockState.CODEC.fieldOf("output").forGetter(ScriptedGooRecipe::getOutput), Codec.intRange(1, Integer.MAX_VALUE).fieldOf("craftingDuration").forGetter(ScriptedGooRecipe::getCraftingDuration)).apply(i, (input, output, duration) -> new ScriptedGooRecipe(d, input, output, duration)));
            stream = GooSpreadRecipeTag.Serializer.STREAM_CODEC.map(r -> new ScriptedGooRecipe(d, r.getInput(), r.getOutput(), r.getCraftingDuration()), r -> r);
        }
        @Override public MapCodec<ScriptedGooRecipe> codec() { return codec; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, ScriptedGooRecipe> streamCodec() { return stream; }
    }
}
