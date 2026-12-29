package dev.eotp.core.packaged.machines;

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

public final class MachinePackageType implements IPackageRecipeType {
    public static final int[] SLOT_ORDER = {20,21,22,23,29,30,31,32,38,39,40,41,47,48,49,50};
    public final MachineKind kind;
    private final IntSet slots;
    public MachinePackageType(MachineKind kind) {
        this.kind = kind;
        var enabled = new IntRBTreeSet(Arrays.copyOf(SLOT_ORDER, kind.slots));
        if(kind == MachineKind.SCROLL) enabled.add(81);
        slots = IntSets.unmodifiable(enabled);
    }
    public ResourceLocation getName() { return ResourceLocation.fromNamespaceAndPath("eotp_core", kind.id); }
    public MutableComponent getDisplayName() { return Component.translatable("block.eotp_core." + kind.blockId()); }
    public MutableComponent getShortDisplayName() { return Component.translatable("recipe.eotp_core." + kind.id); }
    public MapCodec<MachinePackageInfo> getRecipeInfoMapCodec() { return MachinePackageInfo.MAP_CODEC; }
    public Codec<MachinePackageInfo> getRecipeInfoCodec() { return MachinePackageInfo.CODEC; }
    public StreamCodec<RegistryFriendlyByteBuf, MachinePackageInfo> getRecipeInfoStreamCodec() { return MachinePackageInfo.STREAM_CODEC; }
    public IPackageRecipeInfo generateRecipeInfoFromStacks(List<ItemStack> inputs, List<ItemStack> outputs, Level level) {
        var raw = new ArrayList<ItemStack>();
        for (int i = 0; i < kind.slots; i++) raw.add(SLOT_ORDER[i] < inputs.size() ? inputs.get(SLOT_ORDER[i]).copy() : ItemStack.EMPTY);
        return NativeMachineRecipes.encode(kind, raw, outputs.isEmpty() ? ItemStack.EMPTY : outputs.getFirst(), level);
    }
    public IntSet getEnabledSlots() { return slots; }
    public boolean canSetOutput() { return kind == MachineKind.SCROLL; }
    // Returns are emitted by the station, never fabricated by a packager handling the ingredients.
    public boolean hasCraftingRemainingItem() { return false; }
    public List<ResourceLocation> getJEICategories() { return List.of(kind.category); }
    public Object getRepresentation() { return PackagedMachinesContent.entries.get(kind).item().toStack(); }
    public Vec3i getSlotColor(int slot) { return slots.contains(slot) || slot >= 81 ? new Vec3i(139,139,139) : new Vec3i(64,64,64); }
    public Int2ObjectMap<ItemStack> getRecipeTransferMap(IRecipeSlotsViewWrapper layout) {
        var map = new Int2ObjectOpenHashMap<ItemStack>();
        int index = 0;
        for (var slot : layout.getRecipeSlotViews()) {
            Object ingredient = slot.getDisplayedIngredient().orElse(null);
            if (slot.isOutput()) {
                if (kind == MachineKind.SCROLL && ingredient instanceof ItemStack stack) map.put(81, stack.copy());
                continue;
            }
            // Divine's template and the mortar's tool are JEI catalysts, not normal input slots.
            if (!slot.isInput() && kind != MachineKind.DIVINE && kind != MachineKind.POUND) continue;
            if (index >= kind.slots) break;
            if (ingredient instanceof ItemStack stack) map.put(SLOT_ORDER[index], stack.copy());
            index++;
        }
        return map;
    }
}
