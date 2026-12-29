package dev.eotp.core.dimension.structure;

import dev.eotp.core.dimension.ecology.sdf.SDF;
import dev.eotp.core.dimension.ecology.sdf.operator.*;
import dev.eotp.core.dimension.ecology.sdf.primitive.SDFCappedCone;
import dev.eotp.core.dimension.ecology.sdf.primitive.SDFPrimitive;
import dev.eotp.core.dimension.ecology.sdf.primitive.SDFSphere;
import dev.eotp.core.dimension.ecology.BlocksHelper;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.ecology.SplineHelper;
import dev.eotp.core.dimension.eden.OpenSimplexNoise;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

import org.joml.Vector3f;
import dev.eotp.core.dimension.ecology.CanopyBlocks;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

public class GiantMossyGlowshroomStructure extends FeatureBaseStructure {
    static final com.mojang.serialization.MapCodec<GiantMossyGlowshroomStructure> CODEC = simpleCodec(GiantMossyGlowshroomStructure::new);
    public GiantMossyGlowshroomStructure(StructureSettings s) {
        super(s);
    }


    @Override
    protected void generatePieces(StructurePiecesBuilder structurePiecesBuilder, GenerationContext context) {
        var random = context.random();
        int x=context.chunkPos().getBlockX(random.nextIntBetweenInclusive(4,12));
        int z=context.chunkPos().getBlockZ(random.nextIntBetweenInclusive(4,12));
        int y=context.chunkGenerator().getBaseHeight(x,z,net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,context.heightAccessor(),context.randomState());
        if (y<=5) return;
        var center = new BlockPos(x,y,z);
        random.nextInt(); // Upstream draws the voxel piece ID before computing its shape.
        var voxels = new java.util.HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();
        getSDF(center,random).fillRecursive(center,pos -> voxels.getOrDefault(pos,Blocks.AIR.defaultBlockState()),voxels::put);
        var chunks = new java.util.HashMap<net.minecraft.world.level.ChunkPos,java.util.Map<BlockPos,net.minecraft.world.level.block.state.BlockState>>();
        voxels.forEach((pos,state)->chunks.computeIfAbsent(new net.minecraft.world.level.ChunkPos(pos),key->new java.util.HashMap<>()).put(pos,state));
        chunks.values().forEach(entries->structurePiecesBuilder.addPiece(new GiantMushroomPiece(entries)));
    }

    protected static SDF getSDF(BlockPos center, RandomSource random) {
        SDFCappedCone cone1 = new SDFCappedCone().setHeight(2.5F).setRadius1(1.5F).setRadius2(2.5F);
        SDFCappedCone cone2 = new SDFCappedCone().setHeight(3F).setRadius1(2.5F).setRadius2(13F);
        SDF posedCone2 = new SDFTranslate().setTranslate(0, 5, 0).setSource(cone2);
        SDF posedCone3 = new SDFTranslate().setTranslate(0, 12F, 0)
                                           .setSource(new SDFScale().setScale(2).setSource(cone2));
        SDF upCone = new SDFSubtraction().setSourceA(posedCone2).setSourceB(posedCone3);
        SDF wave = new SDFFlatWave().setRaysCount(12).setIntensity(1.3F).setSource(upCone);
        SDF cones = new SDFSmoothUnion().setRadius(3).setSourceA(cone1).setSourceB(wave);

        SDF innerCone = new SDFTranslate().setTranslate(0, 1.25F, 0).setSource(upCone);
        innerCone = new SDFScale3D().setScale(1.2F, 1F, 1.2F).setSource(innerCone);
        cones = new SDFUnion().setSourceA(cones).setSourceB(innerCone);

        SDF glowCone = new SDFCappedCone().setHeight(3F).setRadius1(2F).setRadius2(12.5F);
        SDFPrimitive priGlowCone = (SDFPrimitive) glowCone;
        glowCone = new SDFTranslate().setTranslate(0, 4.25F, 0).setSource(glowCone);
        glowCone = new SDFSubtraction().setSourceA(glowCone).setSourceB(posedCone3);

        cones = new SDFUnion().setSourceA(cones).setSourceB(glowCone);

        OpenSimplexNoise noise = new OpenSimplexNoise(1234);
        cones = new SDFCoordModify().setFunction((pos) -> {
            float dist = MHelper.length(pos.x(), pos.z());
            float y = pos.y() + (float) noise.eval(
                    pos.x() * 0.1 + center.getX(),
                    pos.z() * 0.1 + center.getZ()
            ) * dist * 0.3F - dist * 0.15F;
            pos.set(pos.x(), y, pos.z());
        }).setSource(cones);

        SDFTranslate HEAD_POS = (SDFTranslate) new SDFTranslate().setSource(new SDFTranslate().setTranslate(0, 2.5F, 0)
                                                                                              .setSource(cones));

        SDF roots = new SDFSphere().setRadius(4F);
        SDFPrimitive primRoots = (SDFPrimitive) roots;
        roots = new SDFScale3D().setScale(1, 0.7F, 1).setSource(roots);
        SDFFlatWave rotRoots = (SDFFlatWave) new SDFFlatWave().setRaysCount(5).setIntensity(1.5F).setSource(roots);

        SDFBinary function = new SDFSmoothUnion().setRadius(4)
                                                 .setSourceB(new SDFUnion().setSourceA(HEAD_POS).setSourceB(rotRoots));

        cone1.setBlock(CanopyBlocks.MOSSY_GLOWSHROOM_CAP());
        cone2.setBlock(CanopyBlocks.MOSSY_GLOWSHROOM_CAP());
        priGlowCone.setBlock(CanopyBlocks.MOSSY_GLOWSHROOM_HYMENOPHORE());
        primRoots.setBlock(CanopyBlocks.MOSSY_GLOWSHROOM.getBark());

        float height = MHelper.randRange(10F, 25F, random);
        int count = MHelper.floor(height / 4);
        List<Vector3f> spline = SplineHelper.makeSpline(0, 0, 0, 0, height, 0, count);
        SplineHelper.offsetParts(spline, random, 1F, 0, 1F);
        SDF sdf = SplineHelper.buildSDF(spline, 2.1F, 1.5F, (pos) -> {
            return CanopyBlocks.MOSSY_GLOWSHROOM.getBark().defaultBlockState();
        });
        Vector3f pos = spline.get(spline.size() - 1);
        float scale = MHelper.randRange(2F, 3.5F, random);

        HEAD_POS.setTranslate(pos.x(), pos.y(), pos.z());
        rotRoots.setAngle(random.nextFloat() * MHelper.PI2);
        function.setSourceA(sdf);

        return new SDFRound().setRadius(1.5F)
                             .setSource(new SDFScale().setScale(scale).setSource(function))
                             .addPostProcess((info) -> {
                                 if (CanopyBlocks.MOSSY_GLOWSHROOM.isTreeLog(info.getState())) {
                                     if (random.nextBoolean() && info.getStateUp()
                                                                     .getBlock() == CanopyBlocks.MOSSY_GLOWSHROOM_CAP()) {
                                         info.setState(CanopyBlocks.MOSSY_GLOWSHROOM_CAP().defaultBlockState()
                                                                                     .setValue(
                                                                                             BlocksHelper.TRANSITION,
                                                                                             true
                                                                                     ));
                                         return info.getState();
                                     } else if (!CanopyBlocks.MOSSY_GLOWSHROOM.isTreeLog(info.getStateUp()) || !CanopyBlocks.MOSSY_GLOWSHROOM
                                             .isTreeLog(info.getStateDown())) {
                                         info.setState(CanopyBlocks.MOSSY_GLOWSHROOM.getBark().defaultBlockState());
                                         return info.getState();
                                     }
                                 } else if (info.getState().getBlock() == CanopyBlocks.MOSSY_GLOWSHROOM_CAP()) {
                                     if (CanopyBlocks.MOSSY_GLOWSHROOM.isTreeLog(info.getStateDown().getBlock())) {
                                         info.setState(CanopyBlocks.MOSSY_GLOWSHROOM_CAP().defaultBlockState()
                                                                                     .setValue(
                                                                                             BlocksHelper.TRANSITION,
                                                                                             true
                                                                                     ));
                                         return info.getState();
                                     }

                                     info.setState(CanopyBlocks.MOSSY_GLOWSHROOM_CAP().defaultBlockState());
                                     return info.getState();
                                 } else if (info.getState().getBlock() == CanopyBlocks.MOSSY_GLOWSHROOM_HYMENOPHORE()) {
                                     for (Direction dir : BlocksHelper.HORIZONTAL) {
                                         if (info.getState(dir) == AIR) {
                                             info.setBlockPos(
                                                     info.getPos().relative(dir),
                                                     CanopyBlocks.MOSSY_GLOWSHROOM_FUR().defaultBlockState()
                                                                                   .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, dir)
                                             );
                                         }
                                     }

                                     if (info.getStateDown().getBlock() != CanopyBlocks.MOSSY_GLOWSHROOM_HYMENOPHORE()) {
                                         info.setBlockPos(
                                                 info.getPos().below(),
                                                 CanopyBlocks.MOSSY_GLOWSHROOM_FUR().defaultBlockState()
                                                                               .setValue(
                                                                                       net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,
                                                                                       Direction.DOWN
                                                                               )
                                         );
                                     }
                                 }
                                 return info.getState();
                             });
    }


    @Override
    public StructureType<GiantMossyGlowshroomStructure> type() {
        return LakeRegistration.GIANT_MUSHROOM.get();
    }
}
