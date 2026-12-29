package dev.eotp.core.storage;
import appeng.api.stacks.*;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import dev.eotp.core.EOTPCore;
public final class BiomeKeyType extends AEKeyType {
    public static final BiomeKeyType INSTANCE=new BiomeKeyType();
    private BiomeKeyType(){super(EOTPCore.id("biome"),BiomeKey.class,Component.translatable("eotp_core.type.biome"));}
    @Override public MapCodec<BiomeKey> codec(){return BiomeKey.CODEC;}
    @Override public AEKey readFromPacket(RegistryFriendlyByteBuf buf){return new BiomeKey(buf.readResourceLocation());}
    @Override public int getAmountPerByte(){return 8;}
    @Override public int getAmountPerOperation(){return 1;}
    @Override public String getUnitSymbol(){return "";}
}
