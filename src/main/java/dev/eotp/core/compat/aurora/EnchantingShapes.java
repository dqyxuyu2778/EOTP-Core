package dev.eotp.core.compat.aurora;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.*;

/** From the reviewed Blockbench solids. The lower sleeve stays within the Ars Arcane Core. */
final class EnchantingShapes {
    static final VoxelShape CENTER=union(
            Block.box(5,13,5,11,15,11),
            Block.box(6,11,6,10,13,10),
            Block.box(7,11,1.0,9,13,6.0),
            Block.box(7,9,1.0,9,11,4.0),
            Block.box(10.0,11,7.0,15.0,13,9.0),
            Block.box(12.0,9,7.0,15.0,11,9.0),
            Block.box(7,11,10.0,9,13,15.0),
            Block.box(7,9,12.0,9,11,15.0),
            Block.box(1.0,11,7.0,6.0,13,9.0),
            Block.box(1.0,9,7.0,4.0,11,9.0),
            Block.box(5,1,5,11,3,11),
            Block.box(6,3,6,10,5,10),
            Block.box(7,3,1.0,9,5,6.0),
            Block.box(7,5,1.0,9,7,4.0),
            Block.box(1.0,3,7.0,6.0,5,9.0),
            Block.box(1.0,5,7.0,4.0,7,9.0),
            Block.box(7,3,10.0,9,5,15.0),
            Block.box(7,5,12.0,9,7,15.0),
            Block.box(10.0,3,7.0,15.0,5,9.0),
            Block.box(12.0,5,7.0,15.0,7,9.0),
            Block.box(1.48,6.99,7.48,2.52,7.28,8.52),
            Block.box(1.48,8.72,7.48,2.52,9.01,8.52),
            Block.box(13.48,6.99,7.48,14.52,7.28,8.52),
            Block.box(13.48,8.72,7.48,14.52,9.01,8.52),
            Block.box(7.48,6.99,1.48,8.52,7.28,2.52),
            Block.box(7.48,8.72,1.48,8.52,9.01,2.52),
            Block.box(7.48,6.99,13.48,8.52,7.28,14.52),
            Block.box(7.48,8.72,13.48,8.52,9.01,14.52),
            Block.box(6.42,6.42,6.42,9.58,9.58,9.58));
    static final VoxelShape STAND=union(
            Block.box(2,11,2,14,13,14),
            Block.box(5,0,5,11,2.15,11),
            Block.box(5,9.15,5,11,11,11),
            Block.box(7,9.12,1,9,11,5),
            Block.box(7,0,1,9,2.16,5),
            Block.box(1,9.12,7,5,11,9),
            Block.box(1,0,7,5,2.16,9),
            Block.box(7,9.12,11,9,11,15),
            Block.box(7,0,11,9,2.16,15),
            Block.box(11,9.12,7,15,11,9),
            Block.box(11,0,7,15,2.16,9),
            Block.box(2.7,13,3.7,3.7,14,5.7),
            Block.box(2.7,13,10.3,3.7,14,12.3),
            Block.box(12.3,13,3.7,13.3,14,5.7),
            Block.box(12.3,13,10.3,13.3,14,12.3),
            Block.box(3.7,13,2.7,5.7,14,3.7),
            Block.box(10.3,13,2.7,12.3,14,3.7),
            Block.box(3.7,13,12.3,5.7,14,13.3),
            Block.box(10.3,13,12.3,12.3,14,13.3),
            Block.box(3.6,1.68,3.6,12.4,2.83,12.4),
            Block.box(3.6,8.73,3.6,12.4,9.82,12.4),
            Block.box(3.94,2.8,3.94,12.06,8.76,12.06),
            Block.box(3.65,2.82,3.65,4.6,8.75,4.6),
            Block.box(3.65,2.82,11.4,4.6,8.75,12.35),
            Block.box(11.4,2.82,3.65,12.35,8.75,4.6),
            Block.box(11.4,2.82,11.4,12.35,8.75,12.35),
            Block.box(5.8,13.01,5.8,10.2,13.52,10.2));
    private static VoxelShape union(VoxelShape... pieces) {
        VoxelShape shape=Shapes.empty();
        for (var v:pieces) shape=Shapes.joinUnoptimized(shape,v,BooleanOp.OR);
        return shape.optimize();
    }
    private EnchantingShapes() {}
}
