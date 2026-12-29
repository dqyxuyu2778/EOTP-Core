package dev.eotp.core.dimension.end;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class AncientEmeraldIceBlock extends net.minecraft.world.level.block.Block {
    public AncientEmeraldIceBlock() {
        super(BlockBehaviour.Properties.ofFullCopy(Blocks.BLUE_ICE)
                .randomTicks()
                .isValidSpawn((state, world, pos, entityType) -> entityType.is(EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        Direction dir = Direction.getRandom(random);

        if (random.nextBoolean()) {
            int x = random.nextInt(5) - 2;
            int y = random.nextInt(5) - 2;
            int z = random.nextInt(5) - 2;
            BlockPos p = pos.offset(x, y, z);
            if (world.getBlockState(p).is(Blocks.WATER)) {
                world.setBlockAndUpdate(p, IceStarBlocks.ICE.get().defaultBlockState());
                makeParticles(world, p, random);
            }
        }

        pos = pos.relative(dir);
        state = world.getBlockState(pos);
        if (state.is(Blocks.WATER)) {
            world.setBlockAndUpdate(pos, IceStarBlocks.ICE.get().defaultBlockState());
            makeParticles(world, pos, random);
        } else if (state.is(IceStarBlocks.ICE.get())) {
            world.setBlockAndUpdate(pos, IceStarBlocks.denseIce().defaultBlockState());
            makeParticles(world, pos, random);
        }
    }

    private void makeParticles(ServerLevel world, BlockPos pos, RandomSource random) {
        world.sendParticles(
                IceStarBlocks.FLAKE.get(),
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5,
                20,
                0.5,
                0.5,
                0.5,
                0
        );
    }

    @Override
    public void stepOn(Level level, BlockPos blockPos, BlockState blockState, Entity entity) {
        super.stepOn(level, blockPos, blockState, entity);
        entity.setIsInPowderSnow(true);
    }
}
