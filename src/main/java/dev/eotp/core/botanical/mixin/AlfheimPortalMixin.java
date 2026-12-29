package dev.eotp.core.botanical.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.eotp.core.botanical.AlfheimFrame;
import dev.eotp.core.botanical.AlfheimPower;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import velrondevs.botania.api.state.enums.AlfheimPortalState;
import velrondevs.botania.common.block.block_entity.AlfheimPortalBlockEntity;

/** Keep the native wand, ticking, pylon activation, item intake, scheduling and spawn flags. */
@Mixin(value=AlfheimPortalBlockEntity.class, remap=false)
abstract class AlfheimPortalMixin implements AlfheimFrame.Access {
    @Shadow @Final private List<ItemStack> stacksIn;
    @Shadow private boolean closeNow;
    @Shadow public int ticksOpen;
    @Shadow private void spawnItem(ItemStack stack) { throw new AssertionError(); }
    @Shadow private boolean isValidPylonPosition(BlockPos pos) { throw new AssertionError(); }
    @Shadow public abstract List<BlockPos> locatePylons(boolean rescan);
    @Shadow public abstract void lightPylons();

    @Unique private AlfheimFrame eotp$frame;
    @Unique private ResourceLocation eotp$profile;
    @Override public AlfheimFrame eotp$currentFrame() { return eotp$frame; }

    @Inject(method="writePacketNBT", at=@At("TAIL"))
    private void eotp$write(CompoundTag tag, HolderLookup.Provider provider, CallbackInfo ci) {
        if (eotp$profile != null) tag.putString("eotpAlfheimProfile",eotp$profile.toString());
    }
    @Inject(method="readPacketNBT", at=@At("TAIL"))
    private void eotp$read(CompoundTag tag, HolderLookup.Provider provider, CallbackInfo ci) {
        eotp$profile = tag.contains("eotpAlfheimProfile") ? ResourceLocation.tryParse(tag.getString("eotpAlfheimProfile")) : null;
        eotp$frame = null;
    }

    @Inject(method="getValidState", at=@At("HEAD"), cancellable=true)
    private void eotp$shape(AlfheimPortalState old, CallbackInfoReturnable<AlfheimPortalState> cir) {
        AlfheimPortalBlockEntity self = (AlfheimPortalBlockEntity)(Object)this;
        Level level = self.getLevel();
        if (level == null) return;
        boolean starting = old == AlfheimPortalState.OFF;
        // Resolve against the current recipe manager so /reload cannot leave a stale trade list.
        if (!starting && eotp$frame != null && eotp$frame.axis() == old && ticksOpen % 20 != 0) {
            if (!eotp$frame.valid(level)) {
                cir.setReturnValue(AlfheimPortalState.OFF);
                return;
            }
        } else {
            eotp$frame = AlfheimFrame.find(self,old);
        }
        ResourceLocation id = eotp$frame == null ? null : eotp$frame.id();
        if (!level.isClientSide && !starting && ticksOpen > 0 && !java.util.Objects.equals(id,eotp$profile)) {
            cir.setReturnValue(AlfheimPortalState.OFF);
            return;
        }
        if (starting || ticksOpen == 0 || level.isClientSide) {
            if (starting && (id != null || eotp$profile != null)) ticksOpen = 0;
            if (!level.isClientSide && !stacksIn.isEmpty() && !java.util.Objects.equals(id,eotp$profile)) {
                for (var pending : stacksIn) spawnItem(pending.copy());
                stacksIn.clear();
                self.setChanged();
            }
            eotp$profile = id;
        }
        if (eotp$frame == null) return;
        lightPylons();
        cir.setReturnValue(eotp$frame.axis());
    }

    @Inject(method="locatePylons", at=@At("HEAD"), cancellable=true)
    private void eotp$configuredPylons(boolean rescan, CallbackInfoReturnable<List<BlockPos>> cir) {
        if (eotp$frame != null && !eotp$frame.offsets().isEmpty())
            cir.setReturnValue(eotp$frame.offsets().stream().filter(this::isValidPylonPosition).toList());
    }

    @WrapOperation(method="lightPylons", at=@At(value="INVOKE",
            target="Lvelrondevs/botania/common/block/block_entity/AlfheimPortalBlockEntity;consumeMana(Ljava/util/List;IZ)Z"))
    private boolean eotp$activation(AlfheimPortalBlockEntity self, List<BlockPos> pylons, int cost, boolean close, Operation<Boolean> original) {
        if (eotp$frame == null) return original.call(self,pylons,cost,close);
        var level = self.getLevel();
        if (level == null || level.isClientSide) return false;
        var gate = eotp$frame.gate();
        boolean paid = AlfheimPower.pay(level,pylons,gate.count(),gate.opening(),List.of());
        if (!paid) closeNow = true;
        self.setChanged();
        return paid;
    }

    @Unique private static boolean eotp$accept(AlfheimFrame frame, ItemStack stack) {
        for (var trade : frame.trades()) if (trade.containsItem(stack)) return true;
        return false;
    }

    // Revived discards entities before consulting validateItemUsage. Do not swallow off-recipe items.
    @WrapOperation(method="commonTick", at=@At(value="INVOKE", target="Lnet/minecraft/world/entity/item/ItemEntity;isAlive()Z"))
    private static boolean eotp$filter(ItemEntity entity, Operation<Boolean> original, Level level, BlockPos pos,
                                       BlockState state, AlfheimPortalBlockEntity self) {
        if (!original.call(entity)) return false;
        var frame = ((AlfheimFrame.Access)self).eotp$currentFrame();
        return frame == null || eotp$accept(frame,entity.getItem());
    }

    @Inject(method="validateItemUsage", at=@At("HEAD"), cancellable=true)
    private void eotp$input(ItemEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (eotp$frame != null) cir.setReturnValue(eotp$accept(eotp$frame,entity.getItem()));
    }

    @Inject(method="resolveRecipes", at=@At("HEAD"), cancellable=true)
    private void eotp$resolve(CallbackInfo ci) {
        if (eotp$frame == null) return;
        ci.cancel();
        var self = (AlfheimPortalBlockEntity)(Object)this;
        var level = self.getLevel();
        if (closeNow || level == null || level.isClientSide || !eotp$frame.valid(level)) return;
        for (var trade : eotp$frame.trades()) {
            var matched = trade.match(stacksIn);
            if (matched.isEmpty()) continue;
            var outputs = trade.getOutputs(matched.get());
            if (outputs.isEmpty()) return;
            var plan = eotp$frame.plan(level,trade);
            if (plan.isEmpty()) return;
            var pylons = locatePylons(false);
            if (pylons.size() < trade.gate().count()) pylons = locatePylons(true);
            if (!AlfheimPower.pay(level,pylons,trade.gate().count(),trade.mana(),plan.get())) return;
            for (var item : matched.get()) stacksIn.remove(item);
            for (var output : outputs) spawnItem(output.copy());
            if (!plan.get().isEmpty()) closeNow = true;
            self.setChanged();
            break;
        }
    }

    @ModifyArgs(method="blockParticle", at=@At(value="INVOKE",
            target="Lvelrondevs/botania/client/fx/WispParticleData;wisp(FFFF)Lvelrondevs/botania/client/fx/WispParticleData;"))
    private void eotp$particle(Args args) {
        if (eotp$frame == null) return;
        int rgb = eotp$frame.gate().color();
        args.set(1, ((rgb >> 16) & 255) / 255F);
        args.set(2, ((rgb >> 8) & 255) / 255F);
        args.set(3, (rgb & 255) / 255F);
    }
}

