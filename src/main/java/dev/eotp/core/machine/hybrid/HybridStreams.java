package dev.eotp.core.machine.hybrid;

import com.leclowndu93150.thaumaturge.content.effect.EffectDispatch;
import dev.eotp.core.compat.aurora.SpecialSource;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Match EssentiaSources.drain. Native aspect transfers already dispatch their own stream. */
final class HybridStreams {
    private HybridStreams() {}

    static void transfer(ServerLevel level, HybridProvider source, BlockPos matrix,
                         HybridCost cost, long paid, long due, int interval) {
        if (paid <= 0 || cost.kind() == HybridCost.Kind.ASPECT) return;
        Vec3 start = source.getBlockPos().getCenter().add(source.drainEffectOffset());
        Vec3 end = matrix.below().getCenter();
        int rgb = color(cost, level.getGameTime());
        EffectDispatch.spawnEssentiaStream(level, start, end, rgb, 0,
                level.getRandom().nextInt(8), .1f, paid < due ? interval : 0, 0.0);
    }

    static int color(HybridCost cost, long tick) {
        return switch (cost.kind()) {
            case FE, SI_EU, MI_EU, EMBER, MANA -> cost.kind().barColor();
            case SOURCE -> sourceColor(cost.id().orElseThrow());
            case LUMEN -> Lumens.color(cost.id().orElseThrow(), tick);
            case BREATH -> Breaths.color(cost.id().orElseThrow());
            case ASPECT -> throw new IllegalArgumentException("EssentiaSources owns aspect effects");
        };
    }

    // Bright tones sampled from the source sprites, without any client imports on a server.
    private static int sourceColor(ResourceLocation id) {
        var source = SpecialSource.byId(id);
        if (source == null) return 0xad5aff; // Ars Nouveau
        return source.color();
    }

    // These integrations are optional. They are reached only after a successful typed ME debit.
    private static final class Lumens {
        static int color(ResourceLocation id, long tick) {
            var lumen = hellfirepvp.astralsorcery.common.lib.RegistriesAS.REGISTRY_LUMEN.get(id);
            return lumen == null ? 0xffffff : lumen.getColor(tick).getColor() & 0xffffff;
        }
    }

    private static final class Breaths {
        static int color(ResourceLocation id) {
            String path = id.getPath();
            if (!path.endsWith("_dragon_breath")) return 0xffffff;
            String entity = path.substring(0, path.length() - "_breath".length());
            var dragon = com.iafenvoy.iceandfire.api.DragonCatalog.byEntity(entity).orElse(null);
            if (dragon == null) return 0xffffff;
            return (dragon.breath().hasColor() ? dragon.breath().color() : dragon.tint()) & 0xffffff;
        }
    }
}
