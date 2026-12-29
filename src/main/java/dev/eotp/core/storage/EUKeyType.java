package dev.eotp.core.storage;
import appeng.api.stacks.*;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import dev.eotp.core.EOTPCore;
public final class EUKeyType extends AEKeyType {
    public static final EUKeyType INSTANCE=new EUKeyType();
    private EUKeyType(){super(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EOTPCore.MOD_ID,"eu"),EUKey.class,Component.translatable("eotp_core.type.eu"));}
    @Override public MapCodec<EUKey> codec(){return EUKey.CODEC;}
    @Override public AEKey readFromPacket(RegistryFriendlyByteBuf buf){return EUKey.readFromPacket(buf);}
    @Override public int getAmountPerByte(){return 1024;}
    @Override public int getAmountPerOperation(){return 1024;}
    @Override public String getUnitSymbol(){return "EU";}
}
