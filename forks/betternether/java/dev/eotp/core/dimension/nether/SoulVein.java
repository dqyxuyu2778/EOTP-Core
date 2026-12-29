package dev.eotp.core.dimension.nether;

import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;

/** BetterNether BlockSoulVein and its itemless substrate, adapted from the upstream 1.21.1 implementation. */
public final class SoulVein extends Block implements BonemealableBlock {
    private static final TagKey<Block> SAND = TagKey.create(Registries.BLOCK,ForkContent.id("betternether/nether_sand"));
    private static final VoxelShape SHAPE = Block.box(0,0,0,16,1,16);
    public static final DeferredBlock<Block> VEINED_SAND = ForkContent.BLOCKS.register("betternether/veined_sand",
        () -> new Block(Properties.ofFullCopy(Blocks.SAND).mapColor(MapColor.COLOR_BROWN)) {
            @Override protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos adjacent) {
                return level.getBlockState(pos.above()).getBlock() instanceof SoulVein ? state : Blocks.SOUL_SAND.defaultBlockState();
            }
            @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
                return new ItemStack(Blocks.SOUL_SAND);
            }
        });
    public static void register() { }
    public SoulVein() { super(Properties.ofFullCopy(Blocks.NETHER_SPROUTS).mapColor(MapColor.COLOR_PURPLE)); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPE; }
    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) { return level.getBlockState(pos.below()).is(SAND); }
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos adjacent) {
        return canSurvive(state,level,pos) ? state : Blocks.AIR.defaultBlockState();
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level.getBlockState(pos.below()).is(Blocks.SOUL_SAND)) level.setBlockAndUpdate(pos.below(), VEINED_SAND.get().defaultBlockState());
    }
    @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) { return true; }
    @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) { return true; }
    @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        popResource(level,pos,new ItemStack(this));
    }
}
