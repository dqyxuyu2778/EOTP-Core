package dev.eotp.core.botanical;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.PrimedTnt;
import velrondevs.botania.registry.BotaniaAttachments;
import velrondevs.botania.xplat.XplatAbstractions;

/** Resolved lazily on the first server-side flower tick, after entity registration. */
final class CreepTnt {
    private static final Map<EntityType<?>, CreepFuses> TYPES = new IdentityHashMap<>();

    static {
        for (var fuse : CreepFuses.values())
            BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(fuse.entityId))
                    .ifPresent(type -> TYPES.put(type, fuse));
    }

    private CreepTnt() {}

    static CreepFuses kind(Entity entity) {
        return TYPES.get(entity.getType());
    }

    static boolean due(ServerLevel level, Entity entity) {
        var kind = kind(entity);
        if (kind == null || entity.level() != level || !entity.isAlive()) return false;
        // A Terra Entity NPC also throws an anonymous PrimedTnt with the vanilla ID.
        if (!kind.acceptsClass(entity.getClass())) return false;
        int fuse = switch (kind) {
            case INDUSTRIAL -> Industrial.read(entity);
            case PRESENT -> Present.read(entity);
            default -> entity instanceof PrimedTnt tnt ? tnt.getFuse() : Integer.MIN_VALUE;
        };
        if (fuse != kind.lastFuse || level.tickRateManager().isEntityFrozen(entity)) return false;
        var pos = entity.blockPosition();
        return level.isLoaded(pos) && level.isPositionEntityTicking(pos)
                && kind.due(fuse, entity.isAlive(), level.getFluidState(pos).isEmpty(), entity.isInWater());
    }

    static boolean marked(Entity entity) {
        if (entity instanceof PrimedTnt tnt)
            return XplatAbstractions.INSTANCE.ethicalComponent(tnt).isUnethical();
        var attached = entity.getExistingDataOrNull(BotaniaAttachments.TNT_ETHICAL);
        return attached != null && attached.isUnethical();
    }

    // These entities are not PrimedTnt subclasses. Keep optional mod references in
    // separate classes, reached only after the corresponding entity type is found.
    private static final class Industrial {
        static int read(Entity entity) {
            return entity instanceof com.miophas.singularity_iteration.common.block.reactor.mio_icif_Entity_IC_TNT_Primed tnt
                    ? tnt.getFuse() : Integer.MIN_VALUE;
        }
    }

    private static final class Present {
        static int read(Entity entity) {
            return entity instanceof com.aetherteam.aether.entity.block.TntPresent present
                    ? present.getFuse() : Integer.MIN_VALUE;
        }
    }
}
