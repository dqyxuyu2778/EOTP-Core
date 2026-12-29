package dev.eotp.core.compat.essentiaarray;

import cn.dancingsnow.neoecoae.multiblock.cluster.NECluster;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;

public final class ArrayCluster extends NECluster<ArrayCluster> {
    final BlockPos port;
    final Rotation rotation;
    ArrayCluster(BlockPos port, Rotation rotation, EssentiaArray.Tier tier) {
        super(corner(port, rotation, tier, true), corner(port, rotation, tier, false));
        this.port = port;
        this.rotation = rotation;
    }
    final java.util.List<ArrayCapacitor> capacitors = new java.util.ArrayList<>();
    final java.util.List<ArrayDrive> drives = new java.util.ArrayList<>();
    private Boolean lastConnection;
    void updateAppearance(net.minecraft.world.level.Level level, boolean connected) {
        if (lastConnection != null && lastConnection == connected) return;
        var members = getBlockEntities();
        while (members.hasNext()) {
            var member = members.next();
            var state = member.getBlockState();
            if (!member.isRemoved() && state.getBlock() instanceof ArrayBlock<?> &&
                    state.getValue(ArrayBlock.CONNECTED) != connected) {
                level.setBlock(member.getBlockPos(), state.setValue(ArrayBlock.CONNECTED, connected),
                        net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            }
        }
        lastConnection = connected;
    }
    private static BlockPos corner(BlockPos port, Rotation rotation, EssentiaArray.Tier tier, boolean min) {
        var a = port.offset(new BlockPos(-tier.radius, -1, 0).rotate(rotation));
        var b = port.offset(new BlockPos(tier.radius, tier.height-2, tier.radius*2).rotate(rotation));
        return min ? new BlockPos(Math.min(a.getX(),b.getX()),a.getY(),Math.min(a.getZ(),b.getZ()))
                   : new BlockPos(Math.max(a.getX(),b.getX()),b.getY(),Math.max(a.getZ(),b.getZ()));
    }
}
