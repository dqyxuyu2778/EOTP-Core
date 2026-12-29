package dev.eotp.core;
import dev.eotp.core.storage.*;
import dev.eotp.core.machine.*;
import appeng.api.AECapabilities;
import appeng.api.stacks.AEKeyType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.*;
import java.util.*;
@Mod(EOTPCore.MOD_ID)
public final class EOTPCore {
    public static final String MOD_ID="eotp_core";
    public static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath(MOD_ID,path);}
    private static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> ART_PARTICLES=DeferredRegister.create(Registries.PARTICLE_TYPE,MOD_ID);
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,net.minecraft.core.particles.SimpleParticleType> SINGULARITY=ART_PARTICLES.register("singularity",()->new net.minecraft.core.particles.SimpleParticleType(false));
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,net.minecraft.core.particles.SimpleParticleType> AURORIAN_TRANSFER=ART_PARTICLES.register("aurorian_source_transfer",()->new net.minecraft.core.particles.SimpleParticleType(false));
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,net.minecraft.core.particles.SimpleParticleType> STEAM_TRANSFER=ART_PARTICLES.register("steam_source_transfer",()->new net.minecraft.core.particles.SimpleParticleType(false));
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,net.minecraft.core.particles.SimpleParticleType> DRAGON_SOURCE_TRANSFER=ART_PARTICLES.register("dragon_breath_source_transfer",()->new net.minecraft.core.particles.SimpleParticleType(false));
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,net.minecraft.core.particles.SimpleParticleType> BUBBLE_SOURCE_TRANSFER=ART_PARTICLES.register("bubble_source_transfer",()->new net.minecraft.core.particles.SimpleParticleType(false));
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,net.minecraft.core.particles.SimpleParticleType> FERMENTATION_SOURCE_TRANSFER=ART_PARTICLES.register("fermentation_source_transfer",()->new net.minecraft.core.particles.SimpleParticleType(false));
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,net.minecraft.core.particles.SimpleParticleType> CELEBRATION_SOURCE_TRANSFER=ART_PARTICLES.register("celebration_source_transfer",()->new net.minecraft.core.particles.SimpleParticleType(false));
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,net.minecraft.core.particles.SimpleParticleType> RADIATION_SOURCE_TRANSFER=ART_PARTICLES.register("radiation_source_transfer",()->new net.minecraft.core.particles.SimpleParticleType(false));
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,net.minecraft.core.particles.SimpleParticleType> CREEPONIA_SOURCE_TRANSFER=ART_PARTICLES.register("creeponia_source_transfer",()->new net.minecraft.core.particles.SimpleParticleType(false));
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,MOD_ID);
    public static final DeferredRegister<AEKeyType> KEY_TYPES=DeferredRegister.create(AEKeyType.REGISTRY_KEY,MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,MOD_ID);
    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,MOD_ID);
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>,net.minecraft.world.inventory.MenuType<EnvironmentExtractorMenu>> EXTRACTOR_MENU=MENUS.register("environment_extractor",()->appeng.menu.implementations.MenuTypeBuilder.<EnvironmentExtractorMenu,EnvironmentExtractorEntity>create(EnvironmentExtractorMenu::new,EnvironmentExtractorEntity.class).buildUnregistered(id("environment_extractor")));
    public static final Map<String,DeferredItem<? extends Item>> CELLS=new LinkedHashMap<>();
    public static final DeferredBlock<EnvironmentExtractorBlock> EXTRACTOR=BLOCKS.register("environment_extractor",EnvironmentExtractorBlock::new);
    public static final DeferredItem<BlockItem> EXTRACTOR_ITEM=ITEMS.registerSimpleBlockItem(EXTRACTOR);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<EnvironmentExtractorEntity>> EXTRACTOR_ENTITY=ENTITIES.register("environment_extractor",()->BlockEntityType.Builder.of(EnvironmentExtractorEntity::new,EXTRACTOR.get()).build(null));
    public static final DeferredItem<dev.eotp.core.integration.mining.base.ProspectingRod> PROSPECTING_ROD=
            ITEMS.register("prospecting_rod", dev.eotp.core.integration.mining.base.ProspectingRod::new);
    public static final DeferredItem<Item> BIOME_ICON=ITEMS.registerSimpleItem("biome_icon");
    public static final DeferredItem<Item> EU_ICON=ITEMS.registerSimpleItem("eu_icon");
    public EOTPCore(IEventBus bus, net.neoforged.fml.ModContainer container){
        if (net.neoforged.fml.ModList.get().isLoaded("aether")) {
            dev.eotp.core.integration.aether.AetherGroveGrass.register(bus);
        }
        if (net.neoforged.fml.ModList.get().isLoaded("aether") && net.neoforged.fml.ModList.get().isLoaded("ars_nouveau"))
            dev.eotp.core.integration.solarjar.SolarJarRecipe.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("ars_nouveau")
                && net.neoforged.fml.ModList.get().isLoaded("twilightforest"))
            bus.addListener(dev.eotp.core.integration.stormflash.NagaJarBehavior::register);
        // The attachment's codec is independent of the optional IE and MMCR runtimes.
        dev.eotp.core.integration.excavator.base.VeinReceipts.register(bus);
        dev.eotp.core.integration.hymn.HymnCrystalDrop.TYPES.register(bus);
        dev.eotp.core.machine.primitive.PrimitiveExtractor.register(bus);
        dev.eotp.core.machine.laser.FluidLaserDrill.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("laserio"))
            dev.eotp.core.compat.laserio.LaserCards.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("arseng") && net.neoforged.fml.ModList.get().isLoaded("extendedae"))
            dev.eotp.core.compat.extendedjar.ExtendedJar.register(bus);
        dev.eotp.core.machine.primitive.HolystonePacker.register(bus);
        dev.eotp.core.machine.infuser.MetallurgicInfuser.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("actuallyadditions"))
            dev.eotp.core.compat.reconstruction.ReconstructionChamber.register(bus);
        dev.eotp.core.machine.hybrid.HybridInfusion.register(bus);
        dev.eotp.core.fusion.FusionMachines.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("create_optical"))
            dev.eotp.core.optical.OpticalContent.register(bus);
        dev.eotp.core.p2p.TunnelParts.register(bus);
        dev.eotp.core.material.MetallurgyMaterials.register();
        dev.eotp.core.engraving.Circuits.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("botania")) dev.eotp.core.botanical.BotanicalContent.register(bus);
        dev.eotp.core.machine.tank.ZaniteTank.register(bus);
        dev.eotp.core.integration.revelation.AltarRecipe.register(bus);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT, CoreClientConfig.SPEC);
        bus.addListener(dev.eotp.core.compat.JitlLootCompatibility::addPacks);
        KEY_TYPES.register("biome",()->BiomeKeyType.INSTANCE);KEY_TYPES.register("eu",()->EUKeyType.INSTANCE);
        for(var type:List.of(BiomeKeyType.INSTANCE,EUKeyType.INSTANCE))for(int kib:new int[]{1,4,16,64,256,1024,4096,16384,65536,262144}){
            String id=(type==BiomeKeyType.INSTANCE?"biome":"eu")+"_cell_"+(kib<1024?kib+"k":kib/1024+"m");
            CELLS.put(id,ITEMS.register(id,()->new CoreCellItem(kib,type)));
        }
        dev.eotp.core.processing.scripted.ProcessingRegistry.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("kaleidoscope_tavern")) dev.eotp.core.compat.grape.TavernGrapes.register(bus);
        dev.eotp.core.packaged.PackagedInfusionContent.register(bus);
        dev.eotp.core.packaged.machines.PackagedMachinesContent.register(bus);
        dev.eotp.core.integration.AoAStaffSpells.register(bus);
        dev.eotp.core.integration.voidschool.VoidContent.register(bus);
        dev.eotp.core.integration.crystals.CrystalTypes.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("astralsorcery"))
            dev.eotp.core.integration.stardust.Resonance.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("chemlib") && net.neoforged.fml.ModList.get().isLoaded("kubejs"))
            dev.eotp.core.compat.chemlib.ChemLibIntegration.register(bus);
        dev.eotp.core.integration.fruit.FruitRealm.register(bus);
        dev.eotp.core.integration.soda.SodaRealm.register(bus);
        dev.eotp.core.integration.wood.RealmWoods.register(bus);
        bus.addListener(dev.eotp.core.integration.JitlStarSystem::addPacks);
        dev.eotp.core.taiga.TaigaContent.register(bus);
        dev.eotp.core.confluence.ConfluenceMaterials.register(bus);
        dev.eotp.core.confluence.ConfluenceBlades.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("irons_artifice")) dev.eotp.core.compat.artifice.ArtificeContent.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("aether") && net.neoforged.fml.ModList.get().isLoaded("ars_nouveau"))
            dev.eotp.core.compat.sourcelink.AmbrosiumSourcelink.register(bus);
        dev.eotp.core.compat.aurora.AuroraLink.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("ars_nouveau"))
            dev.eotp.core.compat.sourcepipe.SourcePipe.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("cataclysm")) {
            dev.eotp.core.integration.fieryiron.FieryIronRegistration.register(bus);
            dev.eotp.core.integration.aurora.AuroraRegistration.register(bus);
        }
        dev.eotp.core.integration.behemoth.HymnBehemoth.register(bus);
        dev.eotp.core.integration.creeponia.CreeponiaContent.register(bus);
        MissionContent.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("embers")) dev.eotp.core.compat.emberae.EmberAE.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("modularrouters") && net.neoforged.fml.ModList.get().isLoaded("ars_nouveau"))
            dev.eotp.core.compat.sourcerouter.SourceModules.register(bus);
        dev.eotp.core.compat.largejar.LargeJar.register(bus);
        dev.eotp.core.compat.essentiaarray.EssentiaArray.register(bus);
        dev.eotp.core.fluid.MigratedPackFluids.registerAliases(bus);
        dev.eotp.core.integration.revelation.DungeonLootBag.register();
        dev.eotp.core.integration.revelation.GoldRewardStacks.register(bus);
        EcoCells.register(bus);
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(dev.eotp.core.integration.mining.base.AmbrosiumCooling::register));
        TABS.register("fluids", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.eotp_core.fluids"))
                .icon(() -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.parse("kubejs:molten_stratus_bucket"))
                        .orElse(net.minecraft.world.item.Items.BUCKET).getDefaultInstance())
                .displayItems((params, out) -> displayFluidBuckets(out, "metal_buckets")).build());
        TABS.register("main",()->CreativeModeTab.builder().title(Component.translatable("itemGroup.eotp_core")).icon(()->EXTRACTOR_ITEM.toStack()).displayItems((params,out)->{dev.eotp.core.integration.revelation.DungeonLootBag.display(out);out.accept(EXTRACTOR_ITEM.get());
            out.accept(PROSPECTING_ROD.get());
            // The optional machine add-on owns these ports. Preserve their original tab position.
            for (var path : List.of("quad_source_input", "nonuple_source_input"))
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(id(path)).ifPresent(out::accept);
            if(net.neoforged.fml.ModList.get().isLoaded("botania"))dev.eotp.core.botanical.BotanicalContent.display(out);for(var tier:dev.eotp.core.compat.essentiaarray.EssentiaArray.Tier.values())tier.blocks.values().forEach(block->out.accept(block.get()));out.accept(dev.eotp.core.machine.primitive.PrimitiveExtractor.ITEM.get());out.accept(dev.eotp.core.machine.laser.FluidLaserDrill.PILLAR_ITEM.get());out.accept(dev.eotp.core.machine.primitive.HolystonePacker.ITEM.get());
            out.accept(dev.eotp.core.machine.infuser.MetallurgicInfuser.ITEM.get());
            dev.eotp.core.machine.hybrid.HybridInfusion.display(out);
            out.accept(dev.eotp.core.fusion.FusionMachines.CORE_ITEM.get());
            dev.eotp.core.fusion.FusionMachines.display(out);
            dev.eotp.core.confluence.ConfluenceMaterials.displayCasings(out);
            out.accept(dev.eotp.core.fusion.FusionMachines.QUEEN_SHARD.get());
            if (net.neoforged.fml.ModList.get().isLoaded("create_optical"))
                dev.eotp.core.optical.OpticalContent.list(out);
            dev.eotp.core.p2p.TunnelParts.display(out);
            out.accept(dev.eotp.core.compat.aurora.FluidImbuement.BLOCK.get());
            out.accept(dev.eotp.core.compat.aurora.BubbleSourcelink.BLOCK.get());
            if (net.neoforged.fml.ModList.get().isLoaded("ars_nouveau"))
                out.accept(dev.eotp.core.compat.sourcepipe.SourcePipe.BLOCK.get());
            if (net.neoforged.fml.ModList.get().isLoaded("botania"))
                out.accept(dev.eotp.core.compat.aurora.CelebrationSourcelink.BLOCK.get());
            if (net.neoforged.fml.ModList.get().isLoaded("astralsorcery"))
                out.accept(dev.eotp.core.integration.stardust.Resonance.ITEM.get());
            out.accept(dev.eotp.core.machine.tank.ZaniteTank.ITEM.get());out.accept(MissionContent.REFORMER_ITEM.get());CELLS.values().forEach(c->out.accept(c.get()));if (net.neoforged.fml.ModList.get().isLoaded("irons_artifice")) dev.eotp.core.compat.artifice.ArtificeContent.display(out);dev.eotp.core.integration.AoAStaffSpells.display(out);dev.eotp.core.integration.voidschool.VoidContent.displaySpell(out);out.accept(dev.eotp.core.integration.voidschool.VoidContent.GRAVITITE_BOOK.get());out.accept(dev.eotp.core.integration.voidschool.VoidContent.SOLAR_CODEX.get());out.accept(dev.eotp.core.integration.voidschool.VoidContent.RING.get());out.accept(dev.eotp.core.integration.voidschool.VoidContent.BOOK.get());dev.eotp.core.integration.crystals.CrystalTypes.display(out);dev.eotp.core.integration.fruit.FruitRealm.display(out);dev.eotp.core.integration.soda.SodaRealm.display(out);dev.eotp.core.integration.wood.RealmWoods.display(out);dev.eotp.core.processing.scripted.ProcessingRegistry.display(out);out.accept(dev.eotp.core.packaged.PackagedInfusionContent.ITEM.get());dev.eotp.core.packaged.machines.PackagedMachinesContent.entries.values().forEach(e->out.accept(e.item().get()));}).build());
        ART_PARTICLES.register(bus);ITEMS.register(bus);BLOCKS.register(bus);ENTITIES.register(bus);KEY_TYPES.register(bus);TABS.register(bus);MENUS.register(bus);
        bus.addListener((RegisterCapabilitiesEvent e)->e.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST,EXTRACTOR_ENTITY.get(),(be,side)->be));
        bus.addListener((FMLCommonSetupEvent e)->e.enqueueWork(()->{EUTransport.register();appeng.api.upgrades.Upgrades.add(appeng.core.definitions.AEItems.SPEED_CARD,EXTRACTOR_ITEM.get(),4);}));
    }
    public static void displayFluidBuckets(net.minecraft.world.item.CreativeModeTab.Output out, String tag) {
        var key = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, id(tag));
        net.minecraft.core.registries.BuiltInRegistries.ITEM.getTag(key)
                .ifPresent(items -> items.forEach(item -> out.accept(item.value())));
    }
}
