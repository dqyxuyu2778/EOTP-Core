package dev.eotp.core.machine.tank;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.fluids.*;

final class ZaniteTankItem extends BlockItem {
    private static final int BUCKET = FluidType.BUCKET_VOLUME;

    ZaniteTankItem(Block block, Properties properties) { super(block, properties); }

    private static FluidStack contents(ItemStack item) {
        return item.getOrDefault(ZaniteTank.CONTENT.get(), SimpleFluidContent.EMPTY).copy();
    }

    private static boolean canCollect(FluidStack stored, FluidStack incoming) {
        return !incoming.isEmpty() && stored.getAmount() <= ZaniteTank.CAPACITY - BUCKET
            && (stored.isEmpty() || FluidStack.isSameFluidSameComponents(stored, incoming));
    }

    @Override public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null || player.isSecondaryUseActive()) return super.useOn(ctx);
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof AbstractCauldronBlock)) return InteractionResult.PASS;
        ItemStack stack = ctx.getItemInHand();
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, ctx.getClickedFace(), stack)) return InteractionResult.FAIL;
        FluidStack stored = contents(stack);
        FluidStack source = state.is(Blocks.LAVA_CAULDRON) ? new FluidStack(Fluids.LAVA, BUCKET)
            : state.is(Blocks.WATER_CAULDRON) && state.getValue(LayeredCauldronBlock.LEVEL) == 3
                ? new FluidStack(Fluids.WATER, BUCKET) : FluidStack.EMPTY;
        if (canCollect(stored, source)) {
            ItemStack filled = stack.copyWithCount(1);
            filled.set(ZaniteTank.CONTENT.get(), SimpleFluidContent.copyOf(source.copyWithAmount(stored.getAmount() + BUCKET)));
            return CauldronInteraction.fillBucket(state, level, pos, player, ctx.getHand(), stack, filled,
                ignored -> true, source.is(Fluids.LAVA) ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL).result();
        }
        if (stored.getAmount() < BUCKET || stored.getFluid().getBucket() == Items.AIR) return InteractionResult.FAIL;
        // The cauldron chooses the bucket interaction, including modded cauldron rules.
        ItemStack bucket = new ItemStack(stored.getFluid().getBucket());
        var result = state.useItemOn(bucket, level, player, ctx.getHand(),
            new net.minecraft.world.phys.BlockHitResult(ctx.getClickLocation(), ctx.getClickedFace(), pos, ctx.isInside()));
        if (result.consumesAction() && !level.isClientSide) {
            consumeBucket(stack, stored, player);
            player.setItemInHand(ctx.getHand(), stack);
        }
        return result.consumesAction() ? result.result() : InteractionResult.FAIL;
    }

    private static void consumeBucket(ItemStack stack, FluidStack stored, Player player) {
        if (player.getAbilities().instabuild) return;
        stored.shrink(BUCKET);
        if (stored.isEmpty()) stack.remove(ZaniteTank.CONTENT.get());
        else stack.set(ZaniteTank.CONTENT.get(), SimpleFluidContent.copyOf(stored));
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) return InteractionResultHolder.pass(stack);
        FluidStack stored = contents(stack);
        if (stored.getAmount() <= ZaniteTank.CAPACITY - BUCKET) {
            var hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
            var pos = hit.getBlockPos();
            var fluid = level.getFluidState(pos);
            if (hit.getType() == HitResult.Type.BLOCK && fluid.isSource()
                    && level.getBlockState(pos).getBlock() instanceof BucketPickup
                    && canCollect(stored, new FluidStack(fluid.getType(), BUCKET))) {
                if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos.relative(hit.getDirection()),hit.getDirection(),stack))
                    return InteractionResultHolder.fail(stack);
                if (level.isClientSide) return InteractionResultHolder.success(stack);
                var pickup = FluidUtil.tryPickUpFluid(stack, player, level, pos, hit.getDirection());
                if (!pickup.isSuccess()) return InteractionResultHolder.fail(stack);
                player.awardStat(Stats.ITEM_USED.get(this));
                level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
                return InteractionResultHolder.consume(ItemUtils.createFilledResult(stack, player, pickup.getResult()));
            }
        }
        if (stored.getAmount() < BUCKET) return InteractionResultHolder.pass(stack);
        var hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        if (hit.getType() != HitResult.Type.BLOCK) return InteractionResultHolder.pass(stack);
        var pos = hit.getBlockPos();
        var neighbor = pos.relative(hit.getDirection());
        var state = level.getBlockState(pos);
        var fluid = stored.getFluid();
        var dest = state.getBlock() instanceof LiquidBlockContainer target
            && target.canPlaceLiquid(player, level, pos, state, fluid) ? pos : neighbor;
        if (!level.mayInteract(player, pos) || !level.mayInteract(player, dest)
                || !player.mayUseItemAt(neighbor, hit.getDirection(), stack)) return InteractionResultHolder.fail(stack);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (fluid.getBucket() instanceof BucketItem bucket) {
            ItemStack source = new ItemStack(bucket);
            if (!bucket.emptyContents(player, level, dest, hit, source)) return InteractionResultHolder.fail(stack);
            consumeBucket(stack, stored, player);
        } else {
            var result = FluidUtil.tryPlaceFluid(player, level, hand, dest, stack, stored.copyWithAmount(BUCKET));
            if (!result.isSuccess()) return InteractionResultHolder.fail(stack);
            if (!player.getAbilities().instabuild) stack = result.getResult();
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.consume(stack);
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, lines, flag);
        FluidStack stored = contents(stack);
        if (!stored.isEmpty()) lines.add(stored.getHoverName().copy().append("  " + stored.getAmount() + " / " + ZaniteTank.CAPACITY + " mB"));
    }
}
