package dev.eotp.core.packaged;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.*;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.tslat.aoa3.common.menu.generic.GenericRecipeInput;
import net.tslat.aoa3.common.registration.AoARecipes;
import net.tslat.aoa3.content.recipe.InfusionRecipe;
import thelm.packagedauto.api.*;
import thelm.packagedauto.util.*;
import java.util.*;

public final class InfusionPackageInfo implements IPackageRecipeInfo {
    public static final MapCodec<InfusionPackageInfo> MAP_CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        ResourceLocation.CODEC.fieldOf("id").forGetter(InfusionPackageInfo::id),
        ItemStack.OPTIONAL_CODEC.sizeLimitedListOf(10).fieldOf("input").forGetter(InfusionPackageInfo::matrixItems)
    ).apply(i,InfusionPackageInfo::new));
    public static final Codec<InfusionPackageInfo> CODEC=MAP_CODEC.codec();
    public static final StreamCodec<RegistryFriendlyByteBuf,InfusionPackageInfo> STREAM_CODEC=StreamCodec.composite(
        ResourceLocation.STREAM_CODEC,InfusionPackageInfo::id,
        ItemStack.OPTIONAL_LIST_STREAM_CODEC,InfusionPackageInfo::matrixItems,InfusionPackageInfo::new);
    private final ResourceLocation id;
    private final GenericRecipeInput matrix;
    private final InfusionRecipe recipe;
    private final List<ItemStack> inputs;
    private final List<IPackagePattern> patterns;
    public InfusionPackageInfo(ResourceLocation id,List<ItemStack> items){
        this.id=id;
        var copy=NonNullList.withSize(10,ItemStack.EMPTY);
        for(int i=0;i<Math.min(items.size(),10);i++)copy.set(i,items.get(i).copyWithCount(items.get(i).isEmpty()?0:1));
        matrix=new GenericRecipeInput(copy);
        var candidate=MiscHelper.INSTANCE.getRecipeManager().byKey(id).map(RecipeHolder::value).orElse(null);
        recipe=candidate instanceof InfusionRecipe infusion && items.size()==10 && infusion.matches(matrix,null)?infusion:null;
        inputs=List.copyOf(MiscHelper.INSTANCE.condenseStacks(copy));
        var list=new ArrayList<IPackagePattern>();
        for(int i=0;i*9<inputs.size();i++)list.add(new PackagePattern(this,i));
        patterns=List.copyOf(list);
    }
    public static InfusionPackageInfo encode(List<ItemStack> slots,Level level){
        var items=new ArrayList<ItemStack>();
        for(int slot:InfusionPackageType.SLOT_ORDER)items.add(slot<slots.size()?slots.get(slot).copyWithCount(1):ItemStack.EMPTY);
        var matrix=new GenericRecipeInput(items);
        var recipe=level.getRecipeManager().getRecipeFor(AoARecipes.INFUSION.type().get(),matrix,level);
        return new InfusionPackageInfo(recipe.map(RecipeHolder::id).orElse(ResourceLocation.fromNamespaceAndPath("eotp_core","invalid_infusion")),items);
    }
    public ResourceLocation id(){return id;}
    public List<ItemStack> matrixItems(){return matrix.inputs().stream().map(ItemStack::copy).toList();}
    public GenericRecipeInput matrix(){return new GenericRecipeInput(matrixItems());}
    public InfusionRecipe recipe(){return recipe;}
    public IPackageRecipeType getRecipeType(){return InfusionPackageType.INSTANCE;}
    public boolean isValid(){return recipe!=null;}
    public List<IPackagePattern> getPatterns(){return patterns;}
    public List<ItemStack> getInputs(){return inputs.stream().map(ItemStack::copy).toList();}
    public ItemStack output(){return isValid()?recipe.assemble(matrix,MiscHelper.INSTANCE.getRegistryAccess()).copy():ItemStack.EMPTY;}
    public List<ItemStack> getOutputs(){return isValid()?List.of(output()):List.of();}
    public List<ItemStack> remainingItems(){return recipe.getRemainingItems(matrix);}
    public Int2ObjectMap<ItemStack> getEncoderStacks(){var map=new Int2ObjectOpenHashMap<ItemStack>();for(int i=0;i<10;i++)map.put(InfusionPackageType.SLOT_ORDER[i],matrix.getItem(i).copy());return map;}
    public boolean equals(Object other){return other instanceof InfusionPackageInfo info&&MiscHelper.INSTANCE.recipeEquals(this,recipe,info,info.recipe);}
    public int hashCode(){return MiscHelper.INSTANCE.recipeHashCode(this,recipe);}
}
