package dev.eotp.core.botanical;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.item.PrimedTnt;

/** Entity registry keys only. Block items, minecarts, projectiles and creepers are never eligible. */
enum CreepFuses {
    VANILLA("minecraft:tnt", 1),
    GEM("eotp_core:gem_tnt", 1),
    BLACK_HOLE("eotp_core:black_hole_tnt", 1),
    WHITE_HOLE("eotp_core:white_hole_tnt", 1),
    NUCLEAR("eotp_core:nuclear_tnt", 1),
    STORMFLASH("eotp_core:stormflash_tnt", 1),
    TINY("ae2:tiny_tnt_primed", 0),
    INDUSTRIAL("mio_icif:ic_tnt_primed", 1),
    BARREL("immersiveengineering:explosive", 0),
    TEAR("eternal_starlight:tear_bomb", 1),
    PRESENT("aether:tnt_present", 1);

    static final int RANGE = 12;
    final String entityId;
    final int lastFuse;

    CreepFuses(String entityId, int lastFuse) {
        this.entityId = entityId;
        this.lastFuse = lastFuse;
    }

    // AE2 checks <= 0 before decrementing, IE decrements and checks < 0.
    // All remaining implementations decrement and check <= 0, like vanilla.
    boolean due(int fuse, boolean alive, boolean dryBlock, boolean inWater) {
        return fuse == lastFuse && alive && dryBlock && (this != TINY || !inWater);
    }

    boolean acceptsClass(Class<?> type) {
        return this != VANILLA || type == PrimedTnt.class;
    }

    static AABB area(BlockPos effectivePos) {
        return new AABB(effectivePos).inflate(RANGE);
    }

    static boolean accepting(int mana, boolean removed) {
        return !removed && mana == 0;
    }
}
