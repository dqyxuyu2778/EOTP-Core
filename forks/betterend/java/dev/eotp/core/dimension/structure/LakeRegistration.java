package dev.eotp.core.dimension.structure;
import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.neoforged.neoforge.registries.*;
import net.neoforged.bus.api.IEventBus;
public final class LakeRegistration {
    private static final ForkContent.RegistryGroup<StructureType<?>> TYPES=ForkContent.create(Registries.STRUCTURE_TYPE);
    private static final ForkContent.RegistryGroup<StructurePieceType> PIECES=ForkContent.create(Registries.STRUCTURE_PIECE);
    static final DeferredHolder<StructureType<?>,StructureType<EndLakeStructure>> END_LAKE=TYPES.register("betterend/end_lake",()->()->EndLakeStructure.CODEC);
    static final DeferredHolder<StructureType<?>,StructureType<EndLakeNormalStructure>> END_LAKE_NORMAL=TYPES.register("betterend/end_lake_normal",()->()->EndLakeNormalStructure.CODEC);
    static final DeferredHolder<StructureType<?>,StructureType<EndLakeRareStructure>> END_LAKE_RARE=TYPES.register("betterend/end_lake_rare",()->()->EndLakeRareStructure.CODEC);
    static final DeferredHolder<StructureType<?>,StructureType<MegaLakeStructure>> MEGALAKE=TYPES.register("betterend/megalake",()->()->MegaLakeStructure.CODEC);
    static final DeferredHolder<StructureType<?>,StructureType<MegaLakeSmallStructure>> MEGALAKE_SMALL=TYPES.register("betterend/megalake_small",()->()->MegaLakeSmallStructure.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> LAKE_PIECE=PIECES.register("betterend/lake_piece",()->LakePiece::new);
    static final DeferredHolder<StructurePieceType,StructurePieceType> END_LAKE_PIECE=PIECES.register("betterend/end_lake_piece",()->EndLakePiece::new);
    static final DeferredHolder<StructureType<?>,StructureType<MegaLavaLakeStructure>> LAVA_LAKE =
        TYPES.register("betternether/mega_lava_lake", () -> () -> MegaLavaLakeStructure.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> LAVA_LAKE_PIECE =
        PIECES.register("betternether/lava_lake_piece", () -> LavaLakePiece::new);
    static final DeferredHolder<StructureType<?>,StructureType<EndSulphuricCaveStructure>> SULPHUR_CAVE =
        TYPES.register("betterend/sulphuric_cave", () -> () -> EndSulphuricCaveStructure.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> SULPHUR_CAVE_PIECE =
        PIECES.register("betterend/sulphuric_cave_piece", () -> SulphuricCavePiece::new);
    static final DeferredHolder<StructureType<?>,StructureType<GiantMossyGlowshroomStructure>> GIANT_MUSHROOM =
        TYPES.register("betterend/giant_mossy_glowshroom", () -> () -> GiantMossyGlowshroomStructure.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> GIANT_MUSHROOM_PIECE =
        PIECES.register("betterend/giant_glowshroom_voxels", () -> GiantMushroomPiece::new);
    public static void register(IEventBus bus){TYPES.register(bus);PIECES.register(bus);}
}
