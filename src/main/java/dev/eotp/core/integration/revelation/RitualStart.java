package dev.eotp.core.integration.revelation;

import dev.eotp.core.EOTPCore;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid=EOTPCore.MOD_ID, bus=EventBusSubscriber.Bus.MOD)
public record RitualStart(BlockPos altar, int tier, boolean cinematic, int formed, int turn) implements CustomPacketPayload {
    static final Type<RitualStart> TYPE = new Type<>(EOTPCore.id("revelation_start"));
    static final String KEY = "eotp_core:active_revelation_shot";
    @Override public Type<RitualStart> type() { return TYPE; }

    @SubscribeEvent public static void register(RegisterPayloadHandlersEvent event) {
        StreamCodec<RegistryFriendlyByteBuf,RitualStart> codec = StreamCodec.of(
            (buf, v) -> { buf.writeBlockPos(v.altar); buf.writeByte(v.tier); buf.writeBoolean(v.cinematic); buf.writeByte(v.formed); buf.writeByte(v.turn); },
            buf -> new RitualStart(buf.readBlockPos(), buf.readUnsignedByte(), buf.readBoolean(), buf.readUnsignedByte(), buf.readUnsignedByte()));
        event.registrar("1").playToClient(TYPE, codec, (v, ctx) -> {
            if (v.tier < 0 || v.tier > 2 || v.formed < 1 || v.formed > RevelationStructure.TIERS || v.turn > 3) return;
            var tag = new net.minecraft.nbt.CompoundTag();
            tag.putLong("position",v.altar.asLong());
            tag.putInt("tier",v.tier);
            tag.putBoolean("cinematic",v.cinematic);
            var player=ctx.player();
            if(!v.cinematic && player.getPersistentData().contains(KEY) &&
                player.getPersistentData().getCompound(KEY).getBoolean("cinematic")) return;
            tag.putInt("formed",v.formed); tag.putInt("turn",v.turn);
            tag.putLong("start",player.level().getGameTime()+RevelationStructure.RAY_TICKS);
            player.getPersistentData().put(KEY,tag);
        });
    }
    static void send(ServerPlayer player, BlockPos pos, int tier, boolean cinematic, RevelationStructure.Form form) {
        PacketDistributor.sendToPlayer(player,new RitualStart(pos,tier,cinematic,form.tier(),form.rotation().ordinal()));
    }
}
