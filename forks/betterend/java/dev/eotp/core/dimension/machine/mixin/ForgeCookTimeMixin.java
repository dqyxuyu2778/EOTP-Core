package dev.eotp.core.dimension.machine.mixin;
import dev.eotp.core.dimension.machine.PortFurnace;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(AbstractFurnaceBlockEntity.class)
abstract class ForgeCookTimeMixin {
    @ModifyReturnValue(method="getTotalCookTime", at=@At("RETURN"))
    private static int eotp$forgeTime(int original,Level level, AbstractFurnaceBlockEntity furnace) {
        return furnace instanceof PortFurnace.Entity entity && entity.isForge() ? Math.max(1,original/PortFurnace.FORGE_SPEED) : original;
    }
    @org.spongepowered.asm.mixin.injection.Inject(method="getBurnDuration",at=@At("RETURN"))
    private void eotp$crystalBurn(net.minecraft.world.item.ItemStack fuel, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Integer> result) {
        if(result.getReturnValueI()<=0)return;
        var id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(fuel.getItem());
        if(!id.getNamespace().equals("betternether") || !(id.getPath().equals("betternether/gloomsculk_crystal") || id.getPath().equals("betternether/gloomsculk_geode_crystal")))return;
        var be=(net.minecraft.world.level.block.entity.BlockEntity)(Object)this;
        if(be.getLevel() instanceof net.minecraft.server.level.ServerLevel level) {
            var pos=be.getBlockPos();
            if(level.getNearestPlayer(pos.getX()+0.5,pos.getY()+0.5,pos.getZ()+0.5,8,false) instanceof net.minecraft.server.level.ServerPlayer player)
                dev.eotp.core.dimension.nether.NetherProgress.BURN.get().trigger(player);
        }
    }
}
