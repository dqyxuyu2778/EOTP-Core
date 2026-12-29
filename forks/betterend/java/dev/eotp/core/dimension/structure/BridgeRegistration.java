package dev.eotp.core.dimension.structure;
import dev.eotp.core.dimension.ForkContent;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class BridgeRegistration {
    private static final ForkContent.RegistryGroup<StructureType<?>> TYPES = ForkContent.create(Registries.STRUCTURE_TYPE);
    private static final ForkContent.RegistryGroup<StructurePieceType> PIECES = ForkContent.create(Registries.STRUCTURE_PIECE);
    static final DeferredHolder<StructureType<?>,StructureType<EternalPortalStructure>> ETERNAL=TYPES.register("betterend/eternal_portal",()->()->EternalPortalStructure.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> ETERNAL_PIECE=PIECES.register("betterend/eternal_portal",()->(ctx,tag)->new EternalPortalPiece(ctx.structureTemplateManager(),tag));
    static final DeferredHolder<StructureType<?>, StructureType<EndBridgeStructure>> TYPE =
        TYPES.register("betterend/end_bridge", () -> () -> EndBridgeStructure.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE =
        PIECES.register("betterend/end_bridge", () -> EndBridgePiece::new);
    static final DeferredHolder<StructureType<?>, StructureType<PaintedMountainStructure>> PAINTED =
        TYPES.register("betterend/painted_mountain", () -> () -> PaintedMountainStructure.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> PAINTED_PIECE =
        PIECES.register("betterend/painted_mountain", () -> PaintedMountainPiece::new);
    static final DeferredHolder<StructureType<?>, StructureType<GhastHiveStructure>> HIVE =
        TYPES.register("betternether/ghast_hive", () -> () -> GhastHiveStructure.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> HIVE_PIECE =
        PIECES.register("betternether/ghast_hive", () -> GhastHivePiece::new);
    static final DeferredHolder<StructureType<?>, StructureType<GiantIceStarStructure>> STAR =
        TYPES.register("betterend/giant_ice_star", () -> () -> GiantIceStarStructure.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> STAR_PIECE =
        PIECES.register("betterend/giant_ice_star", () -> GiantIceStarPiece::new);
    static final DeferredHolder<StructureType<?>, StructureType<NetherPillarStructure>> PILLARS =
        TYPES.register("betternether/pillars", () -> () -> NetherPillarStructure.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> PILLAR_PIECE =
        PIECES.register("betternether/pillars", () -> NetherPillarPiece::new);
    static final DeferredHolder<StructureType<?>, StructureType<MountainStructure>> CRYSTAL_MOUNTAIN =
        TYPES.register("betterend/mountain", () -> () -> MountainStructure.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> CRYSTAL_MOUNTAIN_PIECE =
        PIECES.register("betterend/mountain", () -> CrystalMountainPiece::new);
    static final DeferredHolder<StructureType<?>, StructureType<FlowerIslandStructure>> ISLAND =
        TYPES.register("betterend/small_island", () -> () -> FlowerIslandStructure.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> ISLAND_PIECE =
        PIECES.register("betterend/small_island", () -> FlowerIslandPiece::new);
    static final DeferredHolder<StructureType<?>, StructureType<NetherTemplateGroup>> TEMPLATE_GROUP =
        TYPES.register("betternether/template_group", () -> () -> NetherTemplateGroup.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> TEMPLATE_PIECE =
        PIECES.register("betternether/template_group", () -> NetherTemplatePiece::new);
    static final TagKey<Biome> ISLANDS = biomeTag("has_structure/betterend/end_bridge");
    static final TagKey<Biome> LAND = biomeTag("betterend/bridge_land");
    private static TagKey<Biome> biomeTag(String id) {
        return TagKey.create(Registries.BIOME, ForkContent.id( id));
    }
    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }
}
