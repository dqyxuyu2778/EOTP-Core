package dev.eotp.core.storage;

import appeng.api.stacks.*;
import com.mojang.serialization.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.List;
import java.util.Objects;

/** Biome identity is its registry name, never a save-specific numeric ID. */
public final class BiomeKey extends AEKey {
    public static final MapCodec<BiomeKey> CODEC = ResourceLocation.CODEC.fieldOf("biome").xmap(BiomeKey::new, BiomeKey::getId);
    private final ResourceLocation id;
    public BiomeKey(ResourceLocation id) { this.id=Objects.requireNonNull(id); }
    @Override public AEKeyType getType(){return BiomeKeyType.INSTANCE;}
    @Override public AEKey dropSecondary(){return this;}
    @Override public Object getPrimaryKey(){return id;}
    @Override public ResourceLocation getId(){return id;}
    @Override public boolean hasComponents(){return false;}
    @Override protected Component computeDisplayName(){return Component.translatableWithFallback("biome."+id.getNamespace()+"."+id.getPath().replace('/','.'),java.util.Arrays.stream(id.getPath().replace('/','_').split("_")).map(w->w.isEmpty()?w:Character.toUpperCase(w.charAt(0))+w.substring(1)).collect(java.util.stream.Collectors.joining(" ")));}
    @Override public CompoundTag toTag(HolderLookup.Provider registries){var tag=new CompoundTag();tag.putString("biome",id.toString());return tag;}
    @Override public void writeToPacket(RegistryFriendlyByteBuf buf){buf.writeResourceLocation(id);}
    @Override public void addDrops(long amount,List<ItemStack> drops,Level level,BlockPos pos){}
    @Override public boolean equals(Object other){return other instanceof BiomeKey k&&id.equals(k.id);}
    @Override public int hashCode(){return id.hashCode();}
}
