package dev.eotp.core.integration.creeponia.fx;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.creeponia.HoleEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Spawn the two short-lived holes only on actual detonation. Other blasts remain visual only. */
@EventBusSubscriber(modid = EOTPCore.MOD_ID)
public record CreeponiaBlast(ResourceLocation dimension, ResourceLocation source, Vec3 center, int seed)
        implements CustomPacketPayload {
    private static final Type<CreeponiaBlast> TYPE = new Type<>(EOTPCore.id("creeponia_blast"));
    private static final StreamCodec<RegistryFriendlyByteBuf, CreeponiaBlast> CODEC = StreamCodec.of(
        (buf, msg) -> {
            buf.writeResourceLocation(msg.dimension);
            buf.writeResourceLocation(msg.source);
            buf.writeVec3(msg.center);
            buf.writeInt(msg.seed);
        },
        buf -> new CreeponiaBlast(buf.readResourceLocation(), buf.readResourceLocation(),
                                  buf.readVec3(), buf.readInt()));

    @Override public Type<CreeponiaBlast> type() { return TYPE; }

    @EventBusSubscriber(modid = EOTPCore.MOD_ID)
    public static final class Network {
        @SubscribeEvent public static void register(RegisterPayloadHandlersEvent event) {
            event.registrar("1").playToClient(TYPE, CODEC, (msg, context) -> CreeponiaBlastClient.accept(msg));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel world)) return;
        var explosion = event.getExplosion();
        var entity = explosion.getDirectSourceEntity();
        if (entity == null) return;
        // PrimedTnt may already have been discarded here. Identity comes from its type.
        var source = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (source == null) return;
        var kind = BlastMesh.Kind.find(source.getNamespace(), source.getPath());
        if (kind == null) return;
        if (kind == BlastMesh.Kind.BLACK_TNT || kind == BlastMesh.Kind.WHITE_TNT) {
            HoleEntity.spawn(world, kind, explosion.center());
            return; // The vanilla spawn/removal packets now drive these two effects.
        }
        send(world, source, explosion.center(), entity.getUUID().hashCode());
    }

    /** Synthetic visual only. No EntityType, explosion, damage, drops or extra packet format. */
    public static void annihilation(ServerLevel world, Vec3 center, int seed) {
        send(world, EOTPCore.id("hole_annihilation"), center, seed);
    }

    private static void send(ServerLevel world, ResourceLocation source, Vec3 p, int seed) {
        var packet = new CreeponiaBlast(world.dimension().location(), source, p, seed);
        PacketDistributor.sendToPlayersNear(world, null, p.x, p.y, p.z, 64., packet);
    }
}
