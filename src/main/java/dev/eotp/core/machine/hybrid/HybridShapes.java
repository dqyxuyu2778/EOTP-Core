package dev.eotp.core.machine.hybrid;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Cubes exported from the four approved Blockbench projects. */
final class HybridShapes {
    private HybridShapes() {}
    static final VoxelShape MATRIX = Shapes.or(
            Block.box(2, 2, 2, 14, 14, 14),
            Block.box(-1, -1, -1, 7, 7, 7),
            Block.box(-1, -1, 9, 7, 7, 17),
            Block.box(-1, 9, -1, 7, 17, 7),
            Block.box(-1, 9, 9, 7, 17, 17),
            Block.box(9, -1, -1, 17, 7, 7),
            Block.box(9, -1, 9, 17, 7, 17),
            Block.box(9, 9, -1, 17, 17, 7),
            Block.box(9, 9, 9, 17, 17, 17)).optimize();
    static final VoxelShape CACHE = Shapes.or(
            Block.box(0, 0, 0, 16, 4, 16),
            Block.box(2, 12, 2, 14, 16, 14),
            Block.box(4, 4, 4, 12, 12, 12),
            Block.box(3.5, 4, 3.5, 12.5, 5, 12.5),
            Block.box(3.5, 11, 3.5, 12.5, 12, 12.5),
            Block.box(1.97, 13, 1.97, 14.03, 13.65, 14.03)).optimize();
    static final VoxelShape ITEM = Shapes.or(
            Block.box(0, 0, 0, 16, 4, 16),
            Block.box(2, 12, 2, 14, 16, 14),
            Block.box(4, 4, 4, 12, 12, 12)).optimize();
    static final VoxelShape FLUID = Shapes.or(
            Block.box(0, 0, 0, 16, 4, 16),
            Block.box(2, 12, 2, 14, 16, 14),
            Block.box(4, 4, 4, 12, 12, 12),
            Block.box(3.5, 4, 3.5, 12.5, 5, 12.5),
            Block.box(3.5, 11, 3.5, 12.5, 12, 12.5),
            Block.box(3.75, 5, 3.75, 5.25, 11, 5.25),
            Block.box(3.75, 5, 10.75, 5.25, 11, 12.25),
            Block.box(10.75, 5, 3.75, 12.25, 11, 5.25),
            Block.box(10.75, 5, 10.75, 12.25, 11, 12.25),
            Block.box(2, 16, 2, 14, 16.75, 3),
            Block.box(2, 16, 13, 14, 16.75, 14),
            Block.box(2, 16, 3, 3, 16.75, 13),
            Block.box(13, 16, 3, 14, 16.75, 13)).optimize();
}
