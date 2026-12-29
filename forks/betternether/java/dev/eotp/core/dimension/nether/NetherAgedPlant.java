package dev.eotp.core.dimension.nether;

import dev.eotp.core.dimension.machine.BlockCommonPlant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.*;

public final class NetherAgedPlant extends BlockCommonPlant {
    public enum Kind { AGAVE, BLACK_APPLE, FEATHER_FERN, INK_BUSH, MAGMA_FLOWER, ORANGE_MUSHROOM }
    private final Kind kind;
    private static Properties properties(Kind kind) {
        var props = Properties.ofFullCopy(Blocks.NETHER_WART).noCollission().noOcclusion();
        return switch (kind) {
            case AGAVE -> props.mapColor(MapColor.TERRACOTTA_ORANGE).instabreak().offsetType(OffsetType.XZ);
            case FEATHER_FERN -> props.mapColor(MapColor.COLOR_LIGHT_BLUE).offsetType(OffsetType.XZ);
            case INK_BUSH -> props.mapColor(MapColor.COLOR_BLACK).sound(SoundType.CROP);
            case ORANGE_MUSHROOM -> props.mapColor(MapColor.COLOR_ORANGE).strength(.5F);
            default -> props.mapColor(MapColor.TERRACOTTA_ORANGE);
        };
    }
    public NetherAgedPlant(Kind kind) {
        super(properties(kind));
        this.kind=kind;
    }
    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        var soil=level.getBlockState(pos.below());
        boolean sand=soil.is(Blocks.SAND) || soil.is(Blocks.RED_SAND);
        return switch (kind) {
            case AGAVE -> soil.is(Blocks.GRAVEL);
            case MAGMA_FLOWER -> sand || soil.is(Blocks.MAGMA_BLOCK) || soil.is(NetherSeedlings.SCULK);
            case ORANGE_MUSHROOM -> soil.is(NetherSeedlings.MYCELIUM);
            default -> sand || NetherSeedlings.ground(soil);
        };
    }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (kind) {
            case AGAVE, FEATHER_FERN -> {
                var offset=state.getOffset(level,pos);
                yield box(2,0,2,14,14,14).move(offset.x,offset.y,offset.z);
            }
            case BLACK_APPLE -> box(4,0,4,12,16,12);
            case MAGMA_FLOWER -> box(1,0,1,15,12,15);
            case ORANGE_MUSHROOM -> switch(state.getValue(AGE)) {
                case 0 -> box(4,0,4,12,6,12);
                case 1 -> box(2,0,2,14,10,14);
                case 2 -> box(1,0,1,15,14,15);
                default -> Shapes.block();
            };
            default -> super.getShape(state,level,pos,context);
        };
    }
    @Override public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (kind==Kind.AGAVE && state.getValue(AGE)>1) entity.hurt(level.damageSources().cactus(),1);
    }
    @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        if (kind==Kind.INK_BUSH || kind==Kind.BLACK_APPLE) {
            String seed=kind==Kind.INK_BUSH ? "ink_bush_seed" : "black_apple_seed";
            return new ItemStack(BuiltInRegistries.BLOCK.get(ResourceLocation.parse("betternether:betternether/"+seed)));
        }
        return super.getCloneItemStack(level,pos,state);
    }
}
