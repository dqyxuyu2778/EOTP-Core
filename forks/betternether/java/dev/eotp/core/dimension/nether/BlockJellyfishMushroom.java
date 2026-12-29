package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.nether.NetherPlantShapes.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import com.google.common.collect.Lists;

import java.util.List;

public class BlockJellyfishMushroom extends Block {
    private static final VoxelShape TOP_SHAPE = box(1, 0, 1, 15, 16, 15);
    private static final VoxelShape MIDDLE_SHAPE = box(5, 0, 5, 11, 16, 11);
    public static final net.minecraft.world.level.block.state.properties.Property<String> SHAPE = dev.eotp.core.dimension.ecology.BlocksHelper.SHAPE;
    public static final EnumProperty<JellyShape> VISUAL = EnumProperty.create("visual", JellyShape.class);

    public BlockJellyfishMushroom() {
        super(Properties.ofFullCopy(Blocks.WARPED_STEM).mapColor(MapColor.COLOR_CYAN)
                       .lightLevel(s -> 13)
                       .destroyTime(0.1F)
                       .sound(SoundType.FUNGUS)
                       .strength(1)
                       .noOcclusion());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(SHAPE, VISUAL);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return state.getValue(SHAPE).equals("top") ? TOP_SHAPE : MIDDLE_SHAPE;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ItemStack getCloneItemStack(LevelReader world, BlockPos pos, BlockState state) {
        return new ItemStack(NetherBlocksHelper.block("betternether:betternether/jellyfish_mushroom_sapling"));
    }

    @OnlyIn(Dist.CLIENT)
    public float getShadeBrightness(BlockState state, BlockGetter view, BlockPos pos) {
        return 1.0F;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter view, BlockPos pos) {
        return true;
    }

    @Override
    public BlockState updateShape(
            BlockState state,
            Direction facing,
            BlockState neighborState,
            LevelAccessor world,
            BlockPos pos,
            BlockPos neighborPos
    ) {
        switch (state.getValue(SHAPE)) {
            case "bottom":
                return world.getBlockState(pos.below()).isFaceSturdy(world, pos.below(), Direction.UP)
                        ? state
                        : Blocks.AIR.defaultBlockState();
            case "middle":
                return world.getBlockState(pos.above()).getBlock() == this && world.getBlockState(pos.below())
                                                                                   .isFaceSturdy(
                                                                                           world,
                                                                                           pos.below(),
                                                                                           Direction.UP
                                                                                   )
                        ? state
                        : Blocks.AIR.defaultBlockState();
            case "top":
            default:
                return world.getBlockState(pos.below()).getBlock() == this ? state : Blocks.AIR.defaultBlockState();
        }
    }

    @Override
    public void fallOn(Level world, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        if (!world.getBlockState(pos).getValue(SHAPE).equals("top"))
            return;
        if (entity.isSuppressingBounce())
            super.fallOn(world, state, pos, entity, fallDistance);
        else
            entity.causeFallDamage(fallDistance, 0.0F, world.damageSources().fall());
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter world, Entity entity) {
        if (entity.isSuppressingBounce())
            super.updateEntityAfterFallOn(world, entity);
        else
            this.bounce(entity);
    }

    private void bounce(Entity entity) {
        Vec3 vec3d = entity.getDeltaMovement();
        if (vec3d.y < 0.0D) {
            double d = entity instanceof LivingEntity ? 1.0D : 0.8D;
            entity.setDeltaMovement(vec3d.x, -vec3d.y * d, vec3d.z);
        }
    }

    @Override
    public void stepOn(Level world, BlockPos pos, BlockState state, Entity entity) {
        if (!world.getBlockState(pos).getValue(SHAPE).equals("top")) {
            super.stepOn(world, pos, state, entity);
            return;
        }

        double d = Math.abs(entity.getDeltaMovement().y);
        if (d < 0.1D && !entity.isSteppingCarefully()) {
            double e = 0.4D + d * 0.2D;
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(e, 1.0D, e));
        }
        super.stepOn(world, pos, state, entity);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        if (state.getValue(SHAPE).equals("top")) {
            return Lists.newArrayList(
                    new ItemStack(
                            NetherBlocksHelper.block("betternether:betternether/jellyfish_mushroom_sapling"),
                            builder.getLevel().random.nextIntBetweenInclusive(1, 2)
                    ),
                    new ItemStack(
                            net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("betternether:betternether/basic/glowstone_pile")),
                            builder.getLevel().random.nextIntBetweenInclusive(0, 2)
                    ),
                    new ItemStack(Items.SLIME_BALL, builder.getLevel().random.nextIntBetweenInclusive(0, 1))
            );
        } else if (state.getValue(SHAPE).equals("bottom"))
            return Lists.newArrayList(new ItemStack(
                    NetherBlocksHelper.block("betternether:betternether/jellyfish_mushroom_sapling"),
                    builder.getLevel().random.nextIntBetweenInclusive(1, 2)
            ));
        else
            return Lists.newArrayList(new ItemStack(NetherBlocksHelper.block("betternether:betternether/basic/nether_mushroom_stem")));
    }
}
