package dev.eotp.core.compat.essentiaarray;

import appeng.me.cluster.MBCalculator;
import cn.dancingsnow.neoecoae.blocks.entity.NEBlockEntity;
import cn.dancingsnow.neoecoae.multiblock.calculator.NEClusterCalculator;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;

final class ArrayCalculator extends NEClusterCalculator<ArrayCluster> {
    ArrayCalculator(NEBlockEntity<ArrayCluster,?> member) { super(member); }
    private EssentiaArray.Tier tier() { return ((ArrayBlock<?>)target.getBlockState().getBlock()).tier; }
    @Override protected int maxLength() { return 33; }
    @Override protected Holder<Block> casing() { return tier().blocks.get(EssentiaArray.Part.CASING); }
    @Override public boolean isValidBlockEntity(BlockEntity entity) {
        return entity instanceof ArrayMember<?> member && ((ArrayBlock<?>)member.getBlockState().getBlock()).tier == tier();
    }

    // The aperture and projecting arms do not have ECO's rectangular casing envelope.
    // Resolve native member notifications to the port, coalescing updates for a placement batch.
    @Override public void calculateMultiblock(ServerLevel level, BlockPos ignored) {
        if (MBCalculator.isModificationInProgress() || target.isRemoved()) return;
        if (target.getCluster() != null) {
            schedule(level, target.getCluster().port);
            return;
        }
        // An unformed casing can occupy thousands of slots. Only anchored pieces
        // can locate the port directly. Its periodic check covers the final loose part.
        var block = (ArrayBlock<?>)target.getBlockState().getBlock();
        if (block.part == EssentiaArray.Part.ME_PORT) schedule(level,target.getBlockPos());
        if (block.part == EssentiaArray.Part.CONTROLLER) {
            var offset=target.getBlockState().getValue(ArrayBlock.FACING).getNormal();
            schedule(level,target.getBlockPos().subtract(offset.multiply(2*tier().radius)));
        }
    }
    private void schedule(ServerLevel level, BlockPos pos) {
        if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ArrayPort port && port.tier() == tier()) port.invalidateStructure();
    }
    @Override public void updateMultiblockAfterNeighborUpdate(ServerLevel level, BlockPos pos, BlockPos neighbor) {
        calculateMultiblock(level, pos);
    }
    @Override public boolean verifyInternalStructure(ServerLevel level, BlockPos port, BlockPos controller) {
        for (var r : Rotation.values()) {
            if (port.offset(tier().controller.rotate(r)).equals(controller)) return EssentiaArray.matches(level,port,tier(),r);
        }
        return false;
    }
    @Override public ArrayCluster createCluster(ServerLevel level, BlockPos port, BlockPos controller) {
        for (var r : Rotation.values()) if (port.offset(tier().controller.rotate(r)).equals(controller)) return new ArrayCluster(port,r,tier());
        throw new IllegalArgumentException("Controller outside source array");
    }
    @Override public void updateBlockEntities(ArrayCluster cluster, ServerLevel level, BlockPos port, BlockPos controller) {
        for (var entry : tier().plan()) {
            var pos = port.offset(entry.relativePos().rotate(cluster.rotation));
            var member = (ArrayMember<?>)level.getBlockEntity(pos);
            cluster.addBlockEntity(member);
            if (member instanceof ArrayCapacitor unit) cluster.capacitors.add(unit);
            if (member instanceof ArrayDrive drive) cluster.drives.add(drive);
            member.updateCluster(cluster);
            var state = level.getBlockState(pos).setValue(ArrayBlock.FACING,cluster.rotation.rotate(Direction.SOUTH))
                    .setValue(ArrayBlock.SKIN,member instanceof ArrayDrive ? 0 : entry.targetState().getValue(ArrayBlock.SKIN));
            level.setBlock(pos,state,Block.UPDATE_CLIENTS);
        }
        cluster.updateStatus(true);
        if (level.getBlockEntity(port) instanceof ArrayPort host) host.refreshDrives();
    }

    void reconcile(ServerLevel level, ArrayPort port) {
        var old = port.getCluster();
        if (old != null && EssentiaArray.matches(level,old.port,tier(),old.rotation)) return;
        if (old != null) old.destroy();
        for (var rotation : Rotation.values()) {
            var controller = port.getBlockPos().offset(tier().controller.rotate(rotation));
            if (!verifyInternalStructure(level,port.getBlockPos(),controller)) continue;
            var cluster = createCluster(level,port.getBlockPos(),controller);
            updateBlockEntities(cluster,level,port.getBlockPos(),controller);
            return;
        }
    }
}
