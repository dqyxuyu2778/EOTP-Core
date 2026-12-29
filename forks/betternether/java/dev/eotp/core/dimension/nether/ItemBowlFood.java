package dev.eotp.core.dimension.nether;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class ItemBowlFood extends Item {
    private final FoodShape bowlFood;

    public ItemBowlFood(FoodProperties component, FoodShape food) {
        super(component == null ? new Item.Properties().stacksTo(16) : new Item.Properties().food(component).stacksTo(16));
        food.setItem(this);
        this.bowlFood = food;
    }

    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown() &&
                world.isEmptyBlock(pos) &&
                CityFurnishings.BOWL.get()
                                           .defaultBlockState()
                                           .canSurvive(world, pos)) {
            if (!world.isClientSide()) {
                BlockState state = CityFurnishings.BOWL.get()
                                                              .defaultBlockState()
                                                              .setValue(BlockStalagnateBowl.FOOD, bowlFood);
                world.setBlock(pos, state, 3);
            }
            if (!world.isClientSide && !context.getPlayer().isCreative()) {
                context.getItemInHand().shrink(1);
            }
            world.playLocalSound(
                    pos.getX() + 0.5,
                    pos.getY() + 0.25,
                    pos.getZ() + 0.5,
                    SoundEvents.WOOD_PLACE,
                    SoundSource.BLOCKS,
                    0.8F,
                    1.0F,
                    true
            );
            return InteractionResult.CONSUME;
        }
        return super.useOn(context);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level world, LivingEntity user) {
        if (stack.getCount() == 1) {
            super.finishUsingItem(stack, world, user);
            return new ItemStack(FoodShape.NONE.getItem(), 1);
        } else {
            if (user instanceof Player) {
                Player player = (Player) user;
                if (!player.isCreative() && !world.isClientSide && !player.addItem(new ItemStack(FoodShape.NONE.getItem())))
                    player.drop(new ItemStack(FoodShape.NONE.getItem()), false);
            }
            return super.finishUsingItem(stack, world, user);
        }
    }
}
