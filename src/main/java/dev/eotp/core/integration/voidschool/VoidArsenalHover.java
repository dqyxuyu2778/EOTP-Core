package dev.eotp.core.integration.voidschool;

import dev.eotp.core.EOTPCore;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Send the authoritative altitude once when the native channel reaches its apex. */
record VoidArsenalHover(boolean holding, double altitude) implements CustomPacketPayload {
    static final String HEIGHT = "eotp_core:void_arsenal_hover_height";
    private static final Type<VoidArsenalHover> TYPE = new Type<>(EOTPCore.id("void_arsenal_hover"));
    private static final StreamCodec<RegistryFriendlyByteBuf, VoidArsenalHover> CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, VoidArsenalHover::holding,
        ByteBufCodecs.DOUBLE, VoidArsenalHover::altitude, VoidArsenalHover::new);

    @Override public Type<VoidArsenalHover> type() { return TYPE; }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (packet, context) -> {
            var data = context.player().getPersistentData();
            if (packet.holding) data.putDouble(HEIGHT, packet.altitude);
            else data.remove(HEIGHT);
        });
    }

    static void send(ServerPlayer caster, boolean holding, double altitude) {
        PacketDistributor.sendToPlayer(caster, new VoidArsenalHover(holding, altitude));
    }
}
