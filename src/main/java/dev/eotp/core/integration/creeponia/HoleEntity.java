package dev.eotp.core.integration.creeponia;

import dev.eotp.core.integration.creeponia.fx.BlastMesh.Kind;
import dev.eotp.core.integration.creeponia.fx.CreeponiaBlast;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/** A short-lived explosion remnant. Its position is the explosion anchor, not the moving core. */
public final class HoleEntity extends Entity {
    private final Kind kind;
    private long born;
    private boolean spent;

    HoleEntity(EntityType<? extends HoleEntity> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
        this.born = level.getGameTime();
        noPhysics = true;
    }

    public static void spawn(ServerLevel world, Kind kind, Vec3 anchor) {
        if (kind != Kind.BLACK_TNT && kind != Kind.WHITE_TNT) return;
        var type = kind == Kind.BLACK_TNT ? CreeponiaContent.BLACK_HOLE : CreeponiaContent.WHITE_HOLE;
        var hole = type.get().create(world);
        if (hole == null) return;
        hole.setPos(anchor);
        hole.updateBounds(hole.coreAt(world.getGameTime()));
        world.addFreshEntity(hole);
    }

    public Kind kind() { return kind; }
    public long born() { return born; }

    private HoleCore coreAt(long now) {
        return HoleCore.at(position(), kind, now - born);
    }

    private void updateBounds(HoleCore core) {
        setBoundingBox(new AABB(core.center(), core.center()).inflate(core.radius()));
    }

    @Override public void tick() {
        if (spent || isRemoved()) return;
        long now = level().getGameTime();
        if (now - born >= kind.ticks || now < born) {
            if (!level().isClientSide()) discard();
            return;
        }
        var core = coreAt(now);
        updateBounds(core);
        // Only black holes initiate contact. Both shapes use the same clock even if
        // the white hole hasn't ticked yet. The fading outer rings have no hitbox.
        if (!(level() instanceof ServerLevel world) || kind != Kind.BLACK_TNT || core.radius() <= 0) return;
        HoleEntity match = null;
        Vec3 point = null;
        double nearest = Double.POSITIVE_INFINITY;
        // The other AABB can still be one animation step behind its current shape.
        for (HoleEntity other : world.getEntitiesOfClass(HoleEntity.class, getBoundingBox().inflate(2),
                e -> e.kind == Kind.WHITE_TNT && !e.spent && e.isAlive() && e.level() == world)) {
            var white = other.coreAt(now);
            double distance = core.center().distanceToSqr(white.center());
            if (!core.touches(white) || distance > nearest
                    || (distance == nearest && match != null && other.getId() >= match.getId())) continue;
            nearest = distance;
            match = other;
            point = core.contact(white);
        }
        if (match == null) return;
        // Claim both before any removal callbacks run. This is not another TNT explosion.
        spent = match.spent = true;
        int seed = getUUID().hashCode() ^ match.getUUID().hashCode();
        discard();
        match.discard();
        CreeponiaBlast.annihilation(world, point, seed);
        if (ModList.get().isLoaded("lychee")) AnnihilationMother.convert(world, point);
    }

    // Vanilla entity tracking handles visibility, removal, and players arriving mid-pulse.
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity tracker) {
        return new ClientboundAddEntityPacket(this, tracker, Math.clamp(level().getGameTime() - born, 0, kind.ticks));
    }

    @Override public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        born = level().getGameTime() - Math.clamp(packet.getData(), 0, kind.ticks);
        updateBounds(coreAt(level().getGameTime()));
    }

    @Override public boolean ignoreExplosion(Explosion explosion) { return true; }
    @Override public boolean isIgnoringBlockTriggers() { return true; }
    @Override public boolean canUsePortal(boolean allowPassengers) { return false; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
