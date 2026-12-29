package dev.eotp.core.integration.behemoth;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import dev.eotp.core.EOTPCore;

/** Commit the structure and one boss together, only for the two compact templates. */
final class SmallDungeonPlacement {
    private SmallDungeonPlacement() {}

    // CommonHooks.onPlaceItemIntoWorld normally posts the claim event only after Item.useOn
    // returns. A mob added before that event would survive a veto. Drain only this template's
    // snapshots, post that same event once here and roll everything back on a rejected spawn.
    static String place(ServerLevel level, Player player, Direction forward, SmallDungeon dungeon,
                        DungeonSite site, StructureTemplate template, StructurePlaceSettings settings,
                        Set<BlockPos> footprint) {
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(EOTPCore.id(dungeon.boss()));
        if (type.isEmpty() || !(type.get().create(level) instanceof Mob boss)) return "boss";
        var spawn = site.spawn();
        boss.moveTo(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, forward.getOpposite().toYRot(), 0);
        boss.setPersistenceRequired();
        Set<BlockPos> expected = new HashSet<>();
        for (var local : footprint)
            expected.add(site.origin().offset(StructureTemplate.calculateRelativePosition(settings, local)));

        var snapshots = new ArrayList<BlockSnapshot>(expected.size());
        boolean outerCapture = level.captureBlockSnapshots;
        boolean committed = false;
        int start = level.capturedBlockSnapshots.size();
        try {
            level.captureBlockSnapshots = true;
            boolean placed;
            try {
                placed = template.placeInWorld(level, site.origin(), site.origin(), settings.setKnownShape(true),
                        level.getRandom(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            } finally {
                level.captureBlockSnapshots = false;
                var added = level.capturedBlockSnapshots.subList(start, level.capturedBlockSnapshots.size());
                snapshots.addAll(added);
                added.clear();
            }
            if (!placed || snapshots.size() != expected.size()) return "missing";
            for (var snap : snapshots) {
                if (!expected.remove(snap.getPos()) || !snap.getState().isAir()
                        || snap.getCurrentState().isAir()) return "missing";
            }
            if (EventHooks.onMultiBlockPlace(player, List.copyOf(snapshots), Direction.UP)) return "protected";
            if (!level.noCollision(boss, boss.getBoundingBox()) || !level.addFreshEntity(boss)) return "boss";
            for (var snap : snapshots) {
                var pos = snap.getPos();
                var state = level.getBlockState(pos);
                state.onPlace(level, pos, snap.getState(), false);
                level.markAndNotifyBlock(pos, level.getChunkAt(pos), snap.getState(), state, snap.getFlags(), 512);
            }
            committed = true;
            return null;
        } finally {
            boolean restoring = level.restoringBlockSnapshots;
            try {
                if (!committed) {
                    if (boss.isAddedToLevel()) boss.discard();
                    level.restoringBlockSnapshots = true;
                    for (int i = snapshots.size() - 1; i >= 0; i--) snapshots.get(i).restore();
                }
            } finally {
                level.restoringBlockSnapshots = restoring;
                level.captureBlockSnapshots = outerCapture;
            }
        }
    }
}
