package dev.eotp.core.integration.revelation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.EOTPCore;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public record AltarRecipe(int tier, ResourceLocation center, List<ResourceLocation> offerings,
        String action, ResourceLocation result, String sigil) implements Recipe<RecipeInput> {
    private static final DeferredRegister<RecipeType<?>> TYPES=DeferredRegister.create(Registries.RECIPE_TYPE,EOTPCore.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS=DeferredRegister.create(Registries.RECIPE_SERIALIZER,EOTPCore.MOD_ID);
    static final java.util.function.Supplier<RecipeType<AltarRecipe>> TYPE=TYPES.register("altar",()->new RecipeType<AltarRecipe>(){});
    private static final MapCodec<AltarRecipe> CODEC=RecordCodecBuilder.mapCodec(b->b.group(
        Codec.intRange(1,4).fieldOf("min_tier").forGetter(AltarRecipe::tier),
        ResourceLocation.CODEC.fieldOf("center").forGetter(AltarRecipe::center),
        ResourceLocation.CODEC.listOf(0,8).fieldOf("offerings").forGetter(AltarRecipe::offerings),
        Codec.STRING.fieldOf("action").forGetter(AltarRecipe::action),
        ResourceLocation.CODEC.fieldOf("result").forGetter(AltarRecipe::result),
        Codec.STRING.optionalFieldOf("sigil","crafting").forGetter(AltarRecipe::sigil)
    ).apply(b,AltarRecipe::new));
    static final java.util.function.Supplier<RecipeSerializer<AltarRecipe>> SERIALIZER=SERIALIZERS.register("altar",()->new RecipeSerializer<AltarRecipe>(){
        public MapCodec<AltarRecipe> codec(){return CODEC;}
        public StreamCodec<RegistryFriendlyByteBuf,AltarRecipe> streamCodec(){return ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());}
    });
    public AltarRecipe {
        offerings=List.copyOf(offerings);
        if(action.equals("reveal") && RitualLogic.cinematic(sigil) < 0)
            throw new IllegalArgumentException("No revelation sequence for "+sigil);
        if(!List.of("item","block","summon","reveal").contains(action) || !sigil.matches("[a-z0-9_]+"))
            throw new IllegalArgumentException("Invalid altar action or sigil: "+action+" / "+sigil);
    }
    public static void register(IEventBus bus){TYPES.register(bus);SERIALIZERS.register(bus);}
    int duration() { return RitualLogic.duration(action,sigil); }
    RitualLogic.Page page() { return RitualLogic.page(action); }
    public boolean matches(RecipeInput input,Level world){
        if (input.size()==0 || input.getItem(0).isEmpty()) return false;
        var items=net.minecraft.core.registries.BuiltInRegistries.ITEM;
        var occupied=new java.util.ArrayList<ResourceLocation>(8);
        for(int i=1;i<input.size();i++){
            var stack=input.getItem(i);
            if(!stack.isEmpty()) occupied.add(items.getKey(stack.getItem()));
        }
        return RitualLogic.matches(center,offerings,items.getKey(input.getItem(0).getItem()),occupied);
    }
    static net.minecraft.world.item.Item item(ResourceLocation id){return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);}
    public ItemStack getResultItem(HolderLookup.Provider p){return action.equals("item")||action.equals("block")?new ItemStack(item(result)):ItemStack.EMPTY;}
    public ItemStack assemble(RecipeInput input,HolderLookup.Provider p){return getResultItem(p);}
    public boolean canCraftInDimensions(int w,int h){return false;}
    public boolean isSpecial(){return true;}
    public RecipeType<?> getType(){return TYPE.get();}
    public RecipeSerializer<?> getSerializer(){return SERIALIZER.get();}
}

