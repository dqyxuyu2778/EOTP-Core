package dev.eotp.core.compat.emberae;
import appeng.api.stacks.*;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.List;
public final class EmberKey extends AEKey {
    public static final EmberKey INSTANCE=new EmberKey();
    public static final MapCodec<EmberKey> CODEC=MapCodec.unit(INSTANCE);
    private static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("embers","ember");
    private EmberKey(){}
    @Override public AEKeyType getType(){return EmberKeyType.INSTANCE;}
    @Override public AEKey dropSecondary(){return this;}
    @Override public Object getPrimaryKey(){return ID;}
    @Override public ResourceLocation getId(){return ID;}
    @Override public boolean hasComponents(){return false;}
    @Override protected Component computeDisplayName(){return Component.translatable("eotp_core.type.ember");}
    @Override public CompoundTag toTag(HolderLookup.Provider registries){return new CompoundTag();}
    @Override public void writeToPacket(RegistryFriendlyByteBuf buf){}
    @Override public void addDrops(long amount,List<ItemStack> drops,Level level,BlockPos pos){}
    @Override public boolean equals(Object other){return other instanceof EmberKey;}
    @Override public int hashCode(){return ID.hashCode();}
}
