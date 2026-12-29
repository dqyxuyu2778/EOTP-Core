package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SmallAmaranitaBlock extends BasePlantBlock {
    public SmallAmaranitaBlock() {
        super(
                Properties.ofFullCopy(Blocks.FERN).offsetType(OffsetType.NONE).mapColor(MapColor.COLOR_RED).offsetType(OffsetType.XZ)
        );
    }

    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 10, 12);

    @Override
    public void performBonemeal(ServerLevel world, RandomSource random, BlockPos pos, BlockState state) {
        BlockPos bigPos = growBig(world, pos);
        if (bigPos != null) {
            if (world.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE).getOptional(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/gigantic_amaranita")).orElseThrow().place(world, world.getChunkSource().getGenerator(),random,pos)) {
                replaceMushroom(world, bigPos);
                replaceMushroom(world, bigPos.south());
                replaceMushroom(world, bigPos.east());
                replaceMushroom(world, bigPos.south().east());

                return;
            }
        }

        world.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE).getOptional(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/large_amaranita")).orElseThrow().place(world, world.getChunkSource().getGenerator(),random,pos);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        Vec3 vec3d = state.getOffset(view, pos);
        return SHAPE.move(vec3d.x, vec3d.y, vec3d.z);
    }

    private BlockPos growBig(ServerLevel world, BlockPos pos) {
        for (int x = -1; x < 2; x++) {
            for (int z = -1; z < 2; z++) {
                BlockPos p = pos.offset(x, 0, z);
                if (checkFrame(world, p)) {
                    return p;
                }
            }
        }
        return null;
    }

    private boolean checkFrame(ServerLevel world, BlockPos pos) {
        return world.getBlockState(pos).is(this) && world.getBlockState(pos.south()).is(this) && world.getBlockState(pos
                                                                                                              .east())
                                                                                                      .is(this) && world
                .getBlockState(
                        pos.south().east())
                .is(this);
    }

    private void replaceMushroom(ServerLevel world, BlockPos pos) {
        if (world.getBlockState(pos).is(this)) {
            world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
    }

    @Override
    public boolean isBonemealSuccess(Level world, RandomSource random, BlockPos pos, BlockState state) {
        return random.nextInt(8) == 0;
    }

    @Override
    public boolean isTerrain(BlockState state) {
        return (state.is(NetherBlocksHelper.block("betterend:betterend/sangnum")) || state.is(NetherBlocksHelper.block("betterend:betterend/mossy_obsidian")) || state.is(NetherBlocksHelper.block("betterend:betterend/mossy_dragon_bone"))) || state.is(NetherBlocksHelper.block("betterend:betterend/end_moss"));
    }
}
