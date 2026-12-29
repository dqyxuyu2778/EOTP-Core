package dev.eotp.core.dimension.structure.city;

import java.util.function.Supplier;
import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class NetherCityRegistry {
    private static final ForkContent.RegistryGroup<StructureType<?>> TYPES = ForkContent.create(Registries.STRUCTURE_TYPE);
    private static final ForkContent.RegistryGroup<StructurePieceType> PIECES = ForkContent.create(Registries.STRUCTURE_PIECE);
    static final Supplier<StructureType<CityStructure>> CITY = TYPES.register("betternether/nether_city", () -> () -> Structure.simpleCodec(CityStructure::new));
    static final Supplier<StructurePieceType> BUILDING = PIECES.register("betternether/city_building", () -> CityPiece::new);
    static final Supplier<StructurePieceType> CAVE = PIECES.register("betternether/city_cave", () -> CavePiece::new);

    public static void register(IEventBus bus) { TYPES.register(bus); PIECES.register(bus); }
    static Block block(String id) {
        var path = "betternether/" + id;
        return BuiltInRegistries.BLOCK.getOptional(ForkContent.id(path)).orElseGet(
            () -> BuiltInRegistries.BLOCK.getOptional(ForkContent.basic(path)).orElseThrow());
    }
    static boolean ground(BlockState state) {
        return state.is(Blocks.MAGMA_BLOCK) || state.is(BlockTags.BASE_STONE_NETHER) || state.is(BlockTags.NYLIUM)
            || state.is(Blocks.SOUL_SAND) || state.is(Blocks.SOUL_SOIL) || state.is(TagKey.create(Registries.BLOCK,ForkContent.id("betternether/nether_ground")));
    }
}
