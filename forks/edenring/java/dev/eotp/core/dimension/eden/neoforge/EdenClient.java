package dev.eotp.core.dimension.eden.neoforge;
import dev.eotp.core.dimension.eden.EdenDevices;
import dev.eotp.core.dimension.eden.blocks.entities.renderers.EdenPortalBlockEntityRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
@EventBusSubscriber(modid="edenring", bus=EventBusSubscriber.Bus.MOD, value=Dist.CLIENT)
public final class EdenClient {
    public static final net.minecraft.client.model.geom.ModelLayerLocation DISKWING_MODEL = new net.minecraft.client.model.geom.ModelLayerLocation(EdenDevices.id("diskwing"), "main");
    @SubscribeEvent static void endSnow(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(dev.eotp.core.dimension.ecology.EcologyAtmosphere.AMBER_SPHERE.get(), dev.eotp.core.dimension.end.ParticleGlowingSphere.FactoryGlowingSphere::new);
        event.registerSpriteSet(dev.eotp.core.dimension.ecology.EcologyAtmosphere.GLOWING_SPHERE.get(), dev.eotp.core.dimension.end.ParticleGlowingSphere.FactoryGlowingSphere::new);
        event.registerSpriteSet(dev.eotp.core.dimension.ecology.EcologyAtmosphere.PORTAL_SPHERE.get(), dev.eotp.core.dimension.end.ParticlePortalSphere.FactoryPortalSphere::new);
        event.registerSpriteSet(dev.eotp.core.dimension.ecology.EcologyAtmosphere.GEYSER.get(), dev.eotp.core.dimension.end.ParticleGeyser.FactoryGeyser::new);
        event.registerSpriteSet(dev.eotp.core.dimension.ecology.EcologyAtmosphere.SMARAGDANT_PARTICLE.get(), dev.eotp.core.dimension.end.SmaragdantParticle.SmaragdantParticleFactory::new);
        event.registerSpriteSet(dev.eotp.core.dimension.ecology.EcologyAtmosphere.JUNGLE_SPORE.get(), dev.eotp.core.dimension.end.ParticleJungleSpore.FactoryJungleSpore::new);
        event.registerSpriteSet(dev.eotp.core.dimension.ecology.EcologyAtmosphere.SULPHUR_PARTICLE.get(), dev.eotp.core.dimension.end.ParticleSulphur.FactorySulphur::new);
        event.registerSpriteSet(dev.eotp.core.dimension.end.IceStarBlocks.PETAL.get(), dev.eotp.core.dimension.end.ParticleTenaneaPetal.FactoryTenaneaPetal::new);
        event.registerSpriteSet(dev.eotp.core.dimension.end.IceStarBlocks.FIREFLY.get(), dev.eotp.core.dimension.end.FireflyParticle.FireflyParticleFactory::new);
        event.registerSpriteSet(dev.eotp.core.dimension.end.IceStarBlocks.FLAKE.get(), dev.eotp.core.dimension.end.ParticleSnowflake.FactorySnowflake::new);
    }
    @SubscribeEvent static void fireflyLayer(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(dev.eotp.core.dimension.nether.client.RenderFirefly.LAYER,
            dev.eotp.core.dimension.nether.client.ModelEntityFirefly::getTexturedModelData);
    }
    @SubscribeEvent static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {event.registerLayerDefinition(DISKWING_MODEL,dev.eotp.core.dimension.eden.client.entities.models.DiskwingEntityModel::getTexturedModelData);}
    private static final dev.eotp.core.dimension.eden.OpenSimplexNoise VOLVOX_TINT = new dev.eotp.core.dimension.eden.OpenSimplexNoise("volvox".hashCode());
    private static int mossColor(int rgb) {
        float[] hsv = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        return java.awt.Color.HSBtoRGB(hsv[0] + 0.02F, hsv[1], hsv[2]);
    }
    @SubscribeEvent static void blockColors(RegisterColorHandlersEvent.Block event) {
                event.register((state, world, pos, index) -> dev.eotp.core.dimension.ecology.nativeblocks.TenaneaFlowersBlock.tint(pos), dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper.block("betterend:betterend/tenanea_flowers"));
        event.register((state, world, pos, index) -> 0xffed0014 | (dev.eotp.core.dimension.ecology.nativeblocks.HelixTreeLeavesBlock.getGreen(state.getValue(dev.eotp.core.dimension.ecology.nativeblocks.HelixTreeLeavesBlock.COLOR)) << 8), dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper.block("betterend:betterend/helix_tree_leaves"));
        event.register((state, world, pos, index) -> ((dev.eotp.core.dimension.ecology.nativeblocks.JellyshroomCapBlock)state.getBlock()).tint(state), dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper.block("betterend:betterend/jellyshroom_cap_purple"));
        event.register((state,world,pos,index) -> ((dev.eotp.core.dimension.nether.BlockNetherSakuraLeaves)state.getBlock()).getColor(state,world,pos), dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper.block("betternether:betternether/nether_sakura_leaves"));
        event.register((state,world,pos,tint)->dev.eotp.core.dimension.machine.EndPortals.getColor(state.getValue(dev.eotp.core.dimension.machine.EndPortalBlock.PORTAL)), dev.eotp.core.dimension.machine.EternalPortals.PORTAL.get());
        event.register((state,level,pos,index) -> dev.eotp.core.dimension.end.CrystalMountainBlocks.tint(pos), dev.eotp.core.dimension.end.CrystalMountainBlocks.CRYSTAL.get());
        for (var plant : dev.eotp.core.dimension.eden.EdenFlora.ALL) {
            if (plant == dev.eotp.core.dimension.eden.EdenFlora.VOLVOX_BLOCK) {
                event.register((state, level, pos, index) -> {
                    if (pos == null) return 0xffffffff;
                    double noise = VOLVOX_TINT.eval(pos.getX()*0.3, pos.getY()*0.3, pos.getZ()*0.3);
                    int step = net.minecraft.util.Mth.clamp((int)Math.floor((noise*0.5+0.5)*3.5+0.25), 0, 3);
                    return net.minecraft.util.FastColor.ARGB32.color(255, 255-step*43, 255-step*34, 255);
                }, plant.get());
                continue;
            }
            if (plant == dev.eotp.core.dimension.eden.EdenFlora.EDEN_MYCELIUM || plant == dev.eotp.core.dimension.eden.EdenFlora.PULSE_TREE || plant == dev.eotp.core.dimension.eden.EdenFlora.PULSE_TREE_SAPLING) continue;
            if (plant == dev.eotp.core.dimension.eden.EdenFlora.EDEN_MOSS) {
                event.register((state, level, pos, tint) -> level != null && pos != null
                        ? mossColor(net.minecraft.client.renderer.BiomeColors.getAverageGrassColor(level, pos))
                        : net.minecraft.world.level.GrassColor.get(0.5, 1), plant.get());
                continue;
            }
            event.register((state, level, pos, tint) -> level != null && pos != null
                ? net.minecraft.client.renderer.BiomeColors.getAverageGrassColor(level,pos)
                : net.minecraft.world.level.GrassColor.get(0.5,1), plant.get());
        }
    }
    @SubscribeEvent static void itemColors(RegisterColorHandlersEvent.Item event) {
                event.register((stack, index) -> 0xffffffff, dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper.block("betterend:betterend/tenanea_flowers"));
        event.register((stack, index) -> 0xffed7714, dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper.block("betterend:betterend/helix_tree_leaves"));
        event.register((stack, index) -> ((dev.eotp.core.dimension.ecology.nativeblocks.JellyshroomCapBlock)dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper.block("betterend:betterend/jellyshroom_cap_purple")).itemTint(), dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper.block("betterend:betterend/jellyshroom_cap_purple"));
        event.register((stack,index) -> 0xfffb718f, dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper.block("betternether:betternether/nether_sakura_leaves"));
        event.register((stack,index) -> 0xfff33aff, dev.eotp.core.dimension.end.CrystalMountainBlocks.CRYSTAL.get());
        for (var plant : dev.eotp.core.dimension.eden.EdenFlora.ALL) {
            event.register((stack, tint) -> tint == 1 || plant == dev.eotp.core.dimension.eden.EdenFlora.EDEN_MOSS || plant == dev.eotp.core.dimension.eden.EdenFlora.EDEN_GRASS
                ? net.minecraft.world.level.GrassColor.get(0.5,1) : 0xffffffff, plant.get());
        }
    }
    @SubscribeEvent static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(dev.eotp.core.dimension.nether.ObsidianParticles.BLUE_DRIPPING_OBSIDIAN_TEAR.get(), dev.eotp.core.dimension.nether.client.BNParticleProvider.ObsidianTearHangProvider::new);
        event.registerSpriteSet(dev.eotp.core.dimension.nether.ObsidianParticles.BLUE_FALLING_OBSIDIAN_TEAR.get(), dev.eotp.core.dimension.nether.client.BNParticleProvider.ObsidianTearFallProvider::new);
        event.registerSpriteSet(dev.eotp.core.dimension.nether.ObsidianParticles.BLUE_LANDING_OBSIDIAN_TEAR.get(), dev.eotp.core.dimension.nether.client.BNParticleProvider.ObsidianTearLandProvider::new);
        event.registerSpriteSet(dev.eotp.core.dimension.nether.ObsidianParticles.BLUE_DRIPPING_OBSIDIAN_WEEP.get(), dev.eotp.core.dimension.nether.client.BNParticleProvider.ObsidianWeepHangProvider::new);
        event.registerSpriteSet(dev.eotp.core.dimension.nether.ObsidianParticles.BLUE_FALLING_OBSIDIAN_WEEP.get(), dev.eotp.core.dimension.nether.client.BNParticleProvider.ObsidianWeepFallProvider::new);
        event.registerSpriteSet(dev.eotp.core.dimension.nether.ObsidianParticles.BLUE_LANDING_OBSIDIAN_WEEP.get(), dev.eotp.core.dimension.nether.client.BNParticleProvider.ObsidianWeepLandProvider::new);
        event.registerSpriteSet(dev.eotp.core.dimension.nether.ObsidianParticles.DRIPPING_OBSIDIAN_WEEP.get(), dev.eotp.core.dimension.nether.client.BNParticleProvider.ObsidianVanillaWeepHangProvider::new);
        event.registerSpriteSet(dev.eotp.core.dimension.nether.ObsidianParticles.FALLING_OBSIDIAN_WEEP.get(), dev.eotp.core.dimension.nether.client.BNParticleProvider.ObsidianVanillaWeepFallProvider::new);
        event.registerSpriteSet(dev.eotp.core.dimension.nether.ObsidianParticles.LANDING_OBSIDIAN_WEEP.get(), dev.eotp.core.dimension.nether.client.BNParticleProvider.ObsidianVanillaWeepLandProvider::new);

        event.registerSpriteSet(EdenDevices.AURITIS_LEAF_PARTICLE.get(), dev.eotp.core.dimension.eden.particles.LeafParticle.ParticleFactory::new);
        event.registerSpriteSet(EdenDevices.WIND_PARTICLE.get(), dev.eotp.core.dimension.eden.particles.WindParticle.ParticleFactory::new);
        event.registerSpriteSet(EdenDevices.YOUNG_VOLVOX.get(), dev.eotp.core.dimension.eden.particles.OscillatingParticle.ParticleFactory::new);
    }
    @SubscribeEvent static void sky(RegisterDimensionSpecialEffectsEvent event) {
        event.register(EdenDevices.LEVEL.location(), new EdenDimensionEffects());
    }
    @SubscribeEvent static void portal(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(dev.eotp.core.dimension.nether.Fireflies.TYPE.get(),dev.eotp.core.dimension.nether.client.RenderFirefly::new);
        event.registerEntityRenderer(EdenDevices.PAINTING.get(),dev.eotp.core.dimension.eden.client.entities.renderers.EdenPaintingRenderer::new);
        event.registerEntityRenderer(EdenDevices.DISKWING.get(), dev.eotp.core.dimension.eden.client.entities.renderers.DiskwingEntityRenderer::new);
        event.registerEntityRenderer(EdenDevices.LIGHTNING_RAY.get(), dev.eotp.core.dimension.eden.client.entities.renderers.LightningRayRenderer::new);
        event.registerBlockEntityRenderer(dev.eotp.core.dimension.machine.EndPedestals.ENTITY.get(), dev.eotp.core.dimension.machine.EndPedestalRenderer::new);
        event.registerBlockEntityRenderer(dev.eotp.core.dimension.machine.EternalPortals.ENTITY.get(), dev.eotp.core.dimension.machine.EndPedestalRenderer::new);
        event.registerBlockEntityRenderer(EdenDevices.PORTAL_ENTITY.get(), EdenPortalBlockEntityRenderer::new);
    }
}
