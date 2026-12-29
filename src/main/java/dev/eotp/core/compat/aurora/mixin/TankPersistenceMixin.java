package dev.eotp.core.compat.aurora.mixin;
import com.hollingsworth.arsnouveau.api.source.AbstractSourceMachine;
import dev.eotp.core.compat.aurora.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(value=AbstractSourceMachine.class,remap=false)
abstract class TankPersistenceMixin extends BlockEntity {
    protected TankPersistenceMixin(net.minecraft.world.level.block.entity.BlockEntityType<?> type,net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState state) { super(type,pos,state); }
    @Inject(method="saveAdditional",at=@At("TAIL"))
    private void eotp$save(CompoundTag tag,HolderLookup.Provider lookup,CallbackInfo ci) {
        if(((AbstractSourceMachine)(Object)this).sourceStorage instanceof AuroraTank t && t.kind()!=null)
            tag.putInt(t.kind().saveKey(), t.specialAmount());
    }
    @Inject(method="loadAdditional",at=@At("HEAD"))
    private void eotp$clearBeforeLoad(CompoundTag tag,HolderLookup.Provider lookup,CallbackInfo ci) {
        if(((AbstractSourceMachine)(Object)this).sourceStorage instanceof AuroraTank t) t.restore(null,0);
    }
    @Inject(method="loadAdditional",at=@At("TAIL"))
    private void eotp$load(CompoundTag tag,HolderLookup.Provider lookup,CallbackInfo ci) {
        if(((AbstractSourceMachine)(Object)this).sourceStorage instanceof AuroraTank t) {
            for (var type : SpecialSource.all()) {
                int amount = tag.getInt(type.saveKey());
                if (amount > 0) { t.restore(type,amount); return; }
            }
        }
    }
    @Inject(method="collectImplicitComponents",at=@At("TAIL"))
    private void eotp$collect(DataComponentMap.Builder out,CallbackInfo ci) {
        if(((AbstractSourceMachine)(Object)this).sourceStorage instanceof AuroraTank t && t.kind()!=null)
            out.set(t.kind().amountComponent(), (long)t.specialAmount());
    }
    @Inject(method="applyImplicitComponents",at=@At("TAIL"))
    private void eotp$apply(BlockEntity.DataComponentInput in,CallbackInfo ci) {
        if(((AbstractSourceMachine)(Object)this).sourceStorage instanceof AuroraTank t) {
            for (var type : SpecialSource.all()) {
                long amount = in.getOrDefault(type.amountComponent(),0L);
                if (amount > 0) { t.restore(type,amount); return; }
            }
            t.restore(null,0);
        }
    }
}
