package dev.eotp.core.client;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Ponder only. Display blocks and particles keep the diagram safe to rewind and scrub. */
final class CreepEntropinnyumPonder {
    private static final String ID = "creep_entropinnyum";
    private static final BlockPos FLOWER = new BlockPos(2, 1, 2);
    private static final BlockPos LEFT = new BlockPos(4, 1, 1);
    private static final BlockPos RIGHT = new BlockPos(0, 1, 3);
    private static final Vec3 BUD = Vec3.atCenterOf(FLOWER).add(0, .15, 0);

    private CreepEntropinnyumPonder() {}

    static void register(PonderSceneRegistrationHelper<ResourceLocation> scenes) {
        for (String block : new String[]{ID, "gem_tnt", "stormflash_tnt"}) {
            if (!BuiltInRegistries.BLOCK.containsKey(key(block))) return;
        }
        for (String item : new String[]{ID, "floating_" + ID}) {
            var component = key(item);
            if (BuiltInRegistries.ITEM.containsKey(component))
                scenes.addStoryBoard(component, ID, CreepEntropinnyumPonder::teach);
        }
    }

    private static ResourceLocation key(String path) {
        return ResourceLocation.fromNamespaceAndPath("eotp_core", path);
    }

    private static BlockState display(String path) {
        return BuiltInRegistries.BLOCK.get(key(path)).defaultBlockState();
    }

    private static void teach(SceneBuilder s, SceneBuildingUtil u) {
        s.title(ID, "Timing two kinds of TNT");
        s.configureBasePlate(0, 0, 5);
        s.scaleSceneView(1.08f);
        s.showBasePlate();
        s.idle(12);
        s.world().setBlock(FLOWER, display(ID), false);
        s.world().showSection(u.select().position(FLOWER), Direction.DOWN);
        s.idle(12);

        s.overlay().showText(84).text("Drain the flower with a Mana Spreader. Keep both TNT clear of fluids and within 12 blocks on each axis.").pointAt(BUD);
        s.idle(88);

        // Tick 112. The same fuse timing is not enough.
        s.addKeyframe();
        pair(s, u, true);
        s.overlay().showText(72).text("Time two Gem TNT to detonate on the same tick.").pointAt(Vec3.atCenterOf(LEFT));
        s.idle(80);
        clearPair(s);
        for (BlockPos p : new BlockPos[]{LEFT, RIGHT}) {
            s.effects().emitParticles(Vec3.atCenterOf(p),
                    s.effects().simpleParticleEmitter(ParticleTypes.EXPLOSION, Vec3.ZERO), 1, 2);
            s.overlay().showOutline(PonderPalette.RED, p, u.select().position(p), 42);
        }
        s.overlay().showText(60).text("Identical TNT are not absorbed. Both will still explode!").colored(PonderPalette.RED).pointAt(BUD);
        s.idle(68);

        // Tick 260. The right display is replaced, the left one stays Gem TNT.
        s.addKeyframe();
        pair(s, u, false);
        s.overlay().showText(76).text("Swap one for Stormflash TNT. Time both types to detonate on the same tick.").pointAt(Vec3.atCenterOf(RIGHT));
        s.idle(80);
        clearPair(s);
        for (BlockPos p : new BlockPos[]{LEFT, RIGHT}) {
            Vec3 from = Vec3.atCenterOf(p);
            s.effects().emitParticles(from, s.effects().simpleParticleEmitter(
                    ParticleTypes.END_ROD, BUD.subtract(from).scale(.09)), 1, 5);
        }
        s.effects().indicateSuccess(FLOWER);
        s.effects().emitParticles(BUD, s.effects().simpleParticleEmitter(
                ParticleTypes.HAPPY_VILLAGER, new Vec3(0, .025, 0)), .6f, 20);
        s.overlay().showText(84).text("Both are absorbed together for 52,000 Mana per pair, eight times the output of an Entropinnyum.").colored(PonderPalette.GREEN).pointAt(BUD);
        s.idle(92);

        // Tick 432. One pair is an example, never a whitelist.
        s.addKeyframe();
        s.overlay().showText(100).text("Mix any two types, including vanilla, Gem, Black Hole, White Hole, Nuclear, Stormflash and supported modded TNT.").pointAt(BUD);
        s.idle(108);
        s.overlay().showText(92).text("Drain the flower before the next pair. If either TNT is flagged as duplicated, the pair yields only 3 Mana.").pointAt(BUD);
        s.idle(100);
        s.markAsFinished();
    }

    private static void pair(SceneBuilder s, SceneBuildingUtil u, boolean same) {
        s.world().setBlock(LEFT, display("gem_tnt"), false);
        s.world().setBlock(RIGHT, display(same ? "gem_tnt" : "stormflash_tnt"), false);
        for (BlockPos p : new BlockPos[]{LEFT, RIGHT}) {
            // The second pair reuses the visible sections left by the first pair.
            if (same) s.world().showSection(u.select().position(p), Direction.DOWN);
            s.effects().emitParticles(Vec3.atCenterOf(p).add(0, .54, 0),
                    s.effects().simpleParticleEmitter(ParticleTypes.SMOKE, new Vec3(0, .04, 0)), .45f, 78);
        }
    }

    private static void clearPair(SceneBuilder s) {
        s.world().setBlock(LEFT, Blocks.AIR.defaultBlockState(), false);
        s.world().setBlock(RIGHT, Blocks.AIR.defaultBlockState(), false);
    }
}
