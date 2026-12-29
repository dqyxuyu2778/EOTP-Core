package dev.eotp.core.packaged.machines;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.*;
import thelm.packagedauto.util.*;
import java.util.*;

public final class MachinePackageInfo implements IPackageRecipeInfo {
    public static final MapCodec<MachinePackageInfo> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.STRING.xmap(MachineKind::valueOf, MachineKind::name).fieldOf("kind").forGetter(MachinePackageInfo::kind),
        ResourceLocation.CODEC.fieldOf("id").forGetter(MachinePackageInfo::id),
        ItemStack.OPTIONAL_CODEC.sizeLimitedListOf(16).fieldOf("input").forGetter(MachinePackageInfo::matrixItems),
        ItemStack.OPTIONAL_CODEC.fieldOf("choice").forGetter(MachinePackageInfo::choice)
    ).apply(i, MachinePackageInfo::new));
    public static final Codec<MachinePackageInfo> CODEC = MAP_CODEC.codec();
    public static final StreamCodec<RegistryFriendlyByteBuf,MachinePackageInfo> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8.map(MachineKind::valueOf, MachineKind::name), MachinePackageInfo::kind,
        ResourceLocation.STREAM_CODEC, MachinePackageInfo::id,
        ItemStack.OPTIONAL_LIST_STREAM_CODEC, MachinePackageInfo::matrixItems,
        ItemStack.OPTIONAL_STREAM_CODEC, MachinePackageInfo::choice, MachinePackageInfo::new);
    private final MachineKind kind;
    private final ResourceLocation id;
    private final List<ItemStack> matrix;
    private final ItemStack choice;
    private final NativeMachineRecipes.Resolved resolved;
    private final List<IPackagePattern> patterns;
    public MachinePackageInfo(MachineKind kind, ResourceLocation id, List<ItemStack> items, ItemStack choice) {
        this.kind = kind; this.id = id;
        this.matrix = items.stream().map(ItemStack::copy).toList(); this.choice = choice.copy();
        resolved = NativeMachineRecipes.resolve(kind, id, matrix, choice, false);
        var patterns = new ArrayList<IPackagePattern>();
        int count = getInputs().size();
        for (int i = 0; i * 9 < count; i++) patterns.add(new PackagePattern(this, i));
        this.patterns = List.copyOf(patterns);
    }
    public MachineKind kind() { return kind; }
    public ResourceLocation id() { return id; }
    public ItemStack choice() { return choice.copy(); }
    public List<ItemStack> matrixItems() { return matrix.stream().map(ItemStack::copy).toList(); }
    public NativeMachineRecipes.Resolved resolveFresh() { return NativeMachineRecipes.resolve(kind,id,matrix,choice,false); }
    public IPackageRecipeType getRecipeType() { return PackagedMachinesContent.types.get(kind); }
    public boolean isValid() { return resolved != null && resolved.products().size() + resolved.returns().size() <= 9; }
    public List<IPackagePattern> getPatterns() { return patterns; }
    public List<ItemStack> getInputs() { return MiscHelper.INSTANCE.condenseStacks(kind == MachineKind.SHAKER ? matrix.stream().map(NativeMachineRecipes::withoutQuality).toList() : matrixItems()); }
    public List<ItemStack> getOutputs() {
        if (!isValid()) return List.of();
        var list = new ArrayList<>(NativeMachineRecipes.copies(resolved.products()));
        list.addAll(NativeMachineRecipes.copies(resolved.returns()));
        return MiscHelper.INSTANCE.condenseStacks(list);
    }
    public boolean isCraftable() { return isPackageable() && !getOutputs().isEmpty(); }
    public Int2ObjectMap<ItemStack> getEncoderStacks() {
        var map = new Int2ObjectOpenHashMap<ItemStack>();
        for (int i = 0; i < Math.min(matrix.size(),16); i++) map.put(MachinePackageType.SLOT_ORDER[i],matrix.get(i).copy());
        if (kind == MachineKind.SCROLL) map.put(81,choice.copy());
        return map;
    }
    public boolean equals(Object object) {
        if (!(object instanceof MachinePackageInfo other) || kind != other.kind || !id.equals(other.id)
                || !ItemStack.matches(choice,other.choice) || matrix.size() != other.matrix.size()) return false;
        for (int i = 0; i < matrix.size(); i++) if (!ItemStack.matches(matrix.get(i),other.matrix.get(i))) return false;
        return true;
    }
    public int hashCode() {
        int hash = Objects.hash(kind,id,ItemStack.hashItemAndComponents(choice));
        for (ItemStack item : matrix) hash = 31 * hash + Objects.hash(ItemStack.hashItemAndComponents(item),item.getCount());
        return hash;
    }
}
