package dev.eotp.core.integration.behemoth;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** The clicked block remains outside. The first floor block is one up and one forward. */
record DungeonSite(BlockPos origin, BlockPos spawn, Rotation rotation) {
    static DungeonSite orient(BlockPos clicked, Direction forward, Direction inward,
                              BlockPos entry, BlockPos arena) {
        for (Rotation rotation : Rotation.values()) {
            if (rotation.rotate(inward) != forward) continue;
            BlockPos origin = clicked.above().relative(forward)
                    .subtract(StructureTemplate.transform(entry, Mirror.NONE, rotation, BlockPos.ZERO));
            BlockPos spawn = origin.offset(StructureTemplate.transform(arena, Mirror.NONE, rotation, BlockPos.ZERO));
            return new DungeonSite(origin, spawn, rotation);
        }
        throw new IllegalArgumentException("Expected horizontal dungeon directions");
    }
}
