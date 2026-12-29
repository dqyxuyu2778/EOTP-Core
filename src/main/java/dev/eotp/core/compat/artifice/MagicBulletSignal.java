package dev.eotp.core.compat.artifice;

import dev.eotp.core.EOTPCore;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record MagicBulletSignal(int shooter,int phase,Vec3 origin,Vec3 vector) implements CustomPacketPayload {
    private static final Type<MagicBulletSignal> TYPE = new Type<>(EOTPCore.id("magic_bullet_fx"));
    public Type<MagicBulletSignal> type(){return TYPE;}
    static void register(RegisterPayloadHandlersEvent e) {
        StreamCodec<RegistryFriendlyByteBuf,MagicBulletSignal> codec=StreamCodec.of(
            (b,s)->{b.writeVarInt(s.shooter); b.writeByte(s.phase); b.writeVec3(s.origin); b.writeVec3(s.vector);},
            b->new MagicBulletSignal(b.readVarInt(),b.readUnsignedByte(),b.readVec3(),b.readVec3()));
        e.registrar("1").playToClient(TYPE,codec,(s,ctx)->dev.eotp.core.client.MagicBulletEffects.accept(s));
    }
}
