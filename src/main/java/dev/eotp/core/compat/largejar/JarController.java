package dev.eotp.core.compat.largejar;

import dev.eotp.core.compat.aurora.*;
import com.hollingsworth.arsnouveau.common.block.tile.SourceJarTile;
import com.hollingsworth.arsnouveau.common.capability.SourceStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class JarController extends SourceJarTile {
    JarController(BlockPos pos, BlockState state) { super(LargeJar.CONTROLLER.get(),pos,state); }
    @Override protected SourceStorage createDefaultStorage() {
        AuroraTank storage=new AuroraTank(this,false);
        storage.setMaxSource(Math.multiplyExact(storage.getSourceCapacity(),1024));
        return storage;
    }
    private int lastSignal=-1;
    @Override public boolean updateBlock() {
        if (level==null || isRemoved()) return false;
        boolean changed=super.updateBlock();
        if (!level.isClientSide) {
            int signal=getBlockState().getAnalogOutputSignal(level,worldPosition);
            if (signal!=lastSignal) {
                lastSignal=signal;
                for (int i=0;i<LargeJar.COUNT;i++) {
                    var pos=worldPosition.offset(LargeJar.offset(i));
                    if (level.hasChunkAt(pos)) level.updateNeighbourForOutputSignal(pos,LargeJar.BLOCK.get());
                }
            }
        }
        return changed;
    }
    public AuroraTank tank() { return (AuroraTank)getSourceStorage(); }
    public int stored() { return getSource() + tank().specialAmount(); }
    void restore(SpecialSource kind, int amount) {
        if (kind == null) setSource(amount);
        else tank().receive(kind, amount, false);
    }
    public int fillStage() {
        int source=stored();
        return source<=0 ? 0 : 1 + (int)Math.min(10,10L*source/tank().physicalCapacity());
    }
}
