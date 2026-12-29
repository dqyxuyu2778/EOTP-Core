package dev.eotp.core.dimension.structure;
import dev.eotp.core.dimension.ecology.*;

import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * The low-density End lake variant. Shares all carve logic with {@link EndLakeStructure}; only its
 * {@link #type()} (and its structure-set spacing) differ.
 */
public class EndLakeRareStructure extends EndLakeStructure {
    static final com.mojang.serialization.MapCodec<EndLakeRareStructure> CODEC=simpleCodec(EndLakeRareStructure::new);
    public EndLakeRareStructure(Structure.StructureSettings structureSettings) {
        super(structureSettings);
    }

    @Override
    public StructureType<?> type() {
        return LakeRegistration.END_LAKE_RARE.get();
    }
}
