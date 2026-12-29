package dev.eotp.core.packaged;
import com.mojang.serialization.*;
import it.unimi.dsi.fastutil.ints.*;
import net.minecraft.core.Vec3i;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.*;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import thelm.packagedauto.api.*;
import java.util.*;

/** Native PackagedAuto encoder integration, with AoA's base followed by nine ingredients. */
public final class InfusionPackageType implements IPackageRecipeType {
    public static final InfusionPackageType INSTANCE = new InfusionPackageType();
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("eotp_core", "aoa_infusion");
    public static final int[] SLOT_ORDER = {37,30,31,32,39,40,41,48,49,50};
    private static final IntSet SLOTS = IntSets.unmodifiable(new IntRBTreeSet(SLOT_ORDER));
    public ResourceLocation getName(){return ID;}
    public MutableComponent getDisplayName(){return Component.translatable("recipe.eotp_core.aoa_infusion");}
    public MutableComponent getShortDisplayName(){return Component.translatable("recipe.aoa3.infusion");}
    public MapCodec<InfusionPackageInfo> getRecipeInfoMapCodec(){return InfusionPackageInfo.MAP_CODEC;}
    public Codec<InfusionPackageInfo> getRecipeInfoCodec(){return InfusionPackageInfo.CODEC;}
    public StreamCodec<RegistryFriendlyByteBuf,InfusionPackageInfo> getRecipeInfoStreamCodec(){return InfusionPackageInfo.STREAM_CODEC;}
    public IPackageRecipeInfo generateRecipeInfoFromStacks(List<ItemStack> inputs,List<ItemStack> outputs,Level level){return InfusionPackageInfo.encode(inputs,level);}
    public IntSet getEnabledSlots(){return SLOTS;}
    public List<ResourceLocation> getJEICategories(){return List.of(ResourceLocation.fromNamespaceAndPath("aoa3","infusion"));}
    public Object getRepresentation(){return PackagedInfusionContent.ITEM.toStack();}
    public Vec3i getSlotColor(int slot){return SLOTS.contains(slot)||slot==81 ? new Vec3i(139,139,139) : new Vec3i(64,64,64);}
    public Int2ObjectMap<ItemStack> getRecipeTransferMap(IRecipeSlotsViewWrapper layout){
        Int2ObjectMap<ItemStack> map=new Int2ObjectOpenHashMap<>();int i=0;
        for(var slot:layout.getRecipeSlotViews()){
            if(!slot.isInput())continue;
            if(i>=SLOT_ORDER.length)break;
            Object ingredient=slot.getDisplayedIngredient().orElse(null);
            if(ingredient instanceof ItemStack stack&&!stack.isEmpty())map.put(SLOT_ORDER[i],stack.copyWithCount(1));
            i++;
        }
        return map;
    }
}
