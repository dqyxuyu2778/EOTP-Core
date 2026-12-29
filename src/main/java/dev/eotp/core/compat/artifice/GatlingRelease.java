package dev.eotp.core.compat.artifice;

import dev.eotp.core.EOTPCore;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record GatlingRelease() implements CustomPacketPayload {
    public static final GatlingRelease INSTANCE = new GatlingRelease();
    private static final Type<GatlingRelease> TYPE = new Type<>(EOTPCore.id("gatling_release"));
    public Type<GatlingRelease> type() { return TYPE; }
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, StreamCodec.unit(INSTANCE), (packet, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player && MagicBulletGun.finishGatlingBurst(player))
                PacketDistributor.sendToPlayersTrackingEntity(player, new MagicBulletSignal(player.getId(),
                        MagicBulletGun.GATLING_RELEASE, player.position(), player.getLookAngle()));
        });
    }
}
