package dev.eotp.core.compat.emberae;
import appeng.api.stacks.*;
import com.mojang.serialization.MapCodec;
import dev.eotp.core.EOTPCore;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
public final class EmberKeyType extends AEKeyType {
    public static final EmberKeyType INSTANCE = new EmberKeyType();
    private EmberKeyType(){super(EOTPCore.id("ember"),EmberKey.class,Component.translatable("eotp_core.type.ember"));}
    @Override public MapCodec<EmberKey> codec(){return EmberKey.CODEC;}
    @Override public AEKey readFromPacket(RegistryFriendlyByteBuf buf){return EmberKey.INSTANCE;}
    @Override public int getAmountPerUnit(){return EmberAmounts.UNITS_PER_EMBER;}
    @Override public int getAmountPerByte(){return 1024 * EmberAmounts.UNITS_PER_EMBER;}
    @Override public int getAmountPerOperation(){return 32 * EmberAmounts.UNITS_PER_EMBER;}
    @Override public String getUnitSymbol(){return "Ember";}
}
