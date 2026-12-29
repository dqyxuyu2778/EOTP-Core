package dev.eotp.core.client;

import com.hollingsworth.arsnouveau.common.block.SourceJar;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.aurora.AuroraLink;
import dev.eotp.core.integration.hymn.HymnCrystalDrop;
import dev.eotp.core.integration.hymn.HymnVoidConversion;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

public final class CorePonder implements PonderPlugin {
    @EventBusSubscriber(modid = EOTPCore.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Client {
        @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
            if (ModList.get().isLoaded("ponder")) event.enqueueWork(() -> PonderIndex.addPlugin(new CorePonder()));
        }
    }

    private static volatile java.util.function.Consumer<PonderSceneRegistrationHelper<ResourceLocation>> addon;
    public static void addScenes(java.util.function.Consumer<PonderSceneRegistrationHelper<ResourceLocation>> register) {
        addon = java.util.Objects.requireNonNull(register);
    }

    public String getModId() { return EOTPCore.MOD_ID; }

    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> scenes) {
        for (String link : new String[]{"ambrosium_sourcelink", "aurorian_sourcelink", "distillation_sourcelink"}) {
            if (BuiltInRegistries.ITEM.containsKey(EOTPCore.id(link))) {
                scenes.addStoryBoard(EOTPCore.id(link), link, (scene, util) -> sourcelink(scene, util, link));
            }
        }
        dev.eotp.core.engraving.EngravingPonder.register(scenes);
        CreepEntropinnyumPonder.register(scenes);
        if (addon != null) addon.accept(scenes);
        if (BuiltInRegistries.ITEM.containsKey(HymnVoidConversion.RESULT))
            scenes.addStoryBoard(HymnVoidConversion.RESULT, "hymn_crystal", CorePonder::crystal);
    }

    private static void sourcelink(SceneBuilder scene, SceneBuildingUtil util, String id) {
        boolean fuel = id.equals("ambrosium_sourcelink");
        boolean steam = id.equals("distillation_sourcelink");
        scene.title(id, fuel ? "Fuel into Source" : steam ? "Steam Source from distillation" : "Collecting Aurorian Source");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.world().showSection(util.select().fromTo(0, 1, 0, 6, 3, 4), Direction.DOWN);
        BlockPos link = new BlockPos(2, 1, 5), jar = new BlockPos(4, 1, 5);
        scene.world().showSection(util.select().position(link), Direction.DOWN);
        scene.world().showSection(util.select().position(jar), Direction.DOWN);
        scene.idle(12);
        if (fuel) {
            var item = scene.world().createItemEntity(new Vec3(2.5, 2.5, 4.6), Vec3.ZERO,
                    stack(ResourceLocation.parse("aether:ambrosium_shard")));
            scene.overlay().showText(60).text("Drop an Enchanter fuel near the link.").pointAt(Vec3.atCenterOf(link));
            scene.idle(50);
            scene.world().modifyEntity(item, Entity::discard);
        } else {
            scene.overlay().showText(70).text(steam ? "A formed distillation tower must be processing within eight blocks."
                    : "The link generates Aurorian Source only in the Aurorian dimension.").pointAt(
                    Vec3.atCenterOf(steam ? new BlockPos(3, 1, 4) : link));
            scene.idle(70);
        }
        scene.addKeyframe();
        scene.overlay().showText(80).text(fuel ? "Fuel value is based on Enchanter burn time. Source is released immediately."
                : steam ? "While the tower runs, the link produces 20 Steam Source per second."
                : "Here the link produces 10 Aurorian Source per second.").pointAt(Vec3.atCenterOf(link));
        for (int step = 1; step <= 3; step++) {
            var pos = Vec3.atCenterOf(link).add(.35, .4, 0);
            scene.effects().emitParticles(pos, scene.effects().simpleParticleEmitter(
                    fuel ? ParticleTypes.ENCHANT : steam ? ParticleTypes.CLOUD : ParticleTypes.GLOW,
                    new Vec3(.12, 0, 0)), 1, 10);
            int fill = step;
            scene.world().modifyBlock(jar, state -> state.setValue(SourceJar.fill, fill)
                    .setValue(AuroraLink.AURORA, fuel ? 0 : steam ? 2 : 1), false);
            scene.idle(24);
        }
        scene.idle(12);
        scene.overlay().showText(55).text("An empty or matching Source Jar receives the Source.").pointAt(Vec3.atCenterOf(jar));
        scene.idle(55);
        scene.markAsFinished();
    }

    private static ItemStack stack(ResourceLocation id) { return BuiltInRegistries.ITEM.get(id).getDefaultInstance(); }

    private static void crystal(SceneBuilder scene, SceneBuildingUtil util) {
        scene.title("hymn_crystal", "Forming a Hymn Crystal in the void");
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(.8f);
        scene.world().showSection(util.select().fromTo(0, 3, 0, 2, 3, 6), null);
        scene.overlay().showText(75).text("Drop one fragment of each Holystone and one Ambrosium Slag together into the void.")
                .pointAt(new Vec3(2.8, 3.8, 3.5));
        scene.idle(20);
        int i = 0;
        for (var input : HymnVoidConversion.INPUTS) {
            scene.world().createItemEntity(new Vec3(2.55, 4.3, 2.5 + i++ * .46), new Vec3(.18, .07, 0), stack(input));
            scene.idle(4);
        }
        scene.idle(39);
        scene.world().modifyEntities(ItemEntity.class, Entity::discard);
        scene.addKeyframe();
        scene.world().createEntity(level -> HymnCrystalDrop.preview(level, stack(HymnVoidConversion.RESULT),
                new Vec3(4.5, .05, 3.25), 4.55));
        scene.overlay().showText(85).text("The crystal rises from the void, surrounded by three orbiting lights.")
                .pointAt(new Vec3(4.5, 2, 3.25));
        scene.idle(114);
        scene.overlay().showText(90).text("Collect it within five seconds of hovering, or it falls again.")
                .pointAt(new Vec3(4.5, 4.25, 3.25));
        scene.idle(125);
        scene.markAsFinished();
    }
}
