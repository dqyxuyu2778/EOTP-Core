package dev.eotp.core.dimension.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

public record HammerRecipe(Ingredient ingredient,int count,TagKey<Item> allowedTools,int requiredLevel,int wear,ItemStack result) implements Recipe<HammerRecipe.Input> {
    public record Input(ItemStack first,ItemStack second) implements RecipeInput {
        public ItemStack getItem(int slot){return slot==0?first:second;}
        public int size(){return 2;}
    }
    public boolean matches(Input input,Level level){
        return hammerSlot(input)>=0;
    }
    int hammerSlot(Input input){
        for(int i=0;i<2;i++){
            ItemStack metal=input.getItem(1-i);
            if(input.getItem(i).is(allowedTools)&&ingredient.test(metal)&&metal.getCount()>=count)return i;
        }
        return -1;
    }
    public ItemStack assemble(Input input,HolderLookup.Provider provider){return result.copy();}
    public ItemStack getResultItem(HolderLookup.Provider provider){return result;}
    public boolean canCraftInDimensions(int width,int height){return width*height>=2;}
    public RecipeType<?> getType(){return EndAnvils.TYPE.get();}
    public RecipeSerializer<?> getSerializer(){return EndAnvils.SERIALIZER.get();}
    public boolean isSpecial(){return true;}
    static final MapCodec<HammerRecipe> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        Ingredient.CODEC_NONEMPTY.fieldOf("input").forGetter(HammerRecipe::ingredient),
        Codec.intRange(1,64).optionalFieldOf("inputCount",1).forGetter(HammerRecipe::count),
        TagKey.hashedCodec(Registries.ITEM).fieldOf("allowedTools").forGetter(HammerRecipe::allowedTools),
        Codec.intRange(0,10).fieldOf("anvilLevel").forGetter(HammerRecipe::requiredLevel),
        Codec.intRange(0,32767).fieldOf("damage").forGetter(HammerRecipe::wear),
        ItemStack.STRICT_CODEC.fieldOf("result").forGetter(HammerRecipe::result)
    ).apply(i,HammerRecipe::new));
    static final class Serializer implements RecipeSerializer<HammerRecipe>{
        public MapCodec<HammerRecipe> codec(){return CODEC;}
        public StreamCodec<RegistryFriendlyByteBuf,HammerRecipe> streamCodec(){return ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());}
    }
}
