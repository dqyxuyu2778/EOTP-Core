package dev.eotp.core.machine.laser;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.EOTPCore;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import java.util.function.Supplier;

public record LaserDrillRecipe(EntityType<?> entity,List<Fluid> fluids,int amount,int ticks,boolean living,boolean jar,Optional<HolderSet<Block>> lens) implements Recipe<SingleRecipeInput> {
    private static final DeferredRegister<RecipeType<?>> TYPES=DeferredRegister.create(Registries.RECIPE_TYPE,EOTPCore.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS=DeferredRegister.create(Registries.RECIPE_SERIALIZER,EOTPCore.MOD_ID);
    static final Supplier<RecipeType<LaserDrillRecipe>> TYPE=TYPES.register("fluid_laser_drill",()->new RecipeType<>() {});
    private static final MapCodec<LaserDrillRecipe> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("entity").forGetter(LaserDrillRecipe::entity),
        BuiltInRegistries.FLUID.byNameCodec().listOf(1,256).fieldOf("fluids").forGetter(LaserDrillRecipe::fluids),
        Codec.intRange(1,DrillEntity.CAPACITY).fieldOf("amount").forGetter(LaserDrillRecipe::amount),
        Codec.intRange(1,Integer.MAX_VALUE).fieldOf("ticks").forGetter(LaserDrillRecipe::ticks),
        Codec.BOOL.optionalFieldOf("living",true).forGetter(LaserDrillRecipe::living),
        Codec.BOOL.optionalFieldOf("jar",true).forGetter(LaserDrillRecipe::jar),
        RegistryCodecs.homogeneousList(Registries.BLOCK).optionalFieldOf("lens").forGetter(LaserDrillRecipe::lens)
    ).apply(i,LaserDrillRecipe::new));
    private static final Supplier<RecipeSerializer<LaserDrillRecipe>> SERIALIZER=SERIALIZERS.register("fluid_laser_drill",()->new RecipeSerializer<LaserDrillRecipe>(){
        public MapCodec<LaserDrillRecipe> codec(){return CODEC;}
        public StreamCodec<RegistryFriendlyByteBuf,LaserDrillRecipe> streamCodec(){return ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());}
    });
    static void register(IEventBus bus){TYPES.register(bus);SERIALIZERS.register(bus);}
    boolean acceptsLens(BlockState installed) {
        return !installed.isAir() && (lens.isEmpty() || installed.is(lens.get()));
    }
    boolean accepts(LaserDrillStructure.Target target) {
        return target.entity().getType()==entity && (target.jar()?jar:living);
    }
    public boolean matches(SingleRecipeInput input,Level level){return false;}
    public boolean canCraftInDimensions(int w,int h){return false;}
    public ItemStack assemble(SingleRecipeInput in,HolderLookup.Provider provider){return ItemStack.EMPTY;}
    public ItemStack getResultItem(HolderLookup.Provider provider){return ItemStack.EMPTY;}
    public boolean isSpecial(){return true;}
    public RecipeType<?> getType(){return TYPE.get();}
    public RecipeSerializer<?> getSerializer(){return SERIALIZER.get();}
}
