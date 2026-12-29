package dev.eotp.moreplanets;
import net.minecraft.core.*;import net.minecraft.util.RandomSource;import net.minecraft.server.level.ServerLevel;import net.minecraft.world.level.*;import net.minecraft.world.level.block.*;import net.minecraft.world.level.block.state.*;
/** More Planets MIT electrical-fire spread/age rules; native flame shape, flammability and damage. */
public final class ElectricalFire extends FireBlock {
 public ElectricalFire(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.FIRE).lightLevel(s->15));}
 @Override protected void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){if(!old.is(this))level.scheduleTick(pos,this,60+level.random.nextInt(10));}
@Override protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource rand)
    {
        if (world.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK))
        {
            if (!world.hasChunksAt(pos.offset(-2,-2,-2),pos.offset(2,2,2)))
            {
                return;
            }
            if (!state.canSurvive(world,pos))
            {
                world.removeBlock(pos,false);
            }

            Block block = world.getBlockState(pos.below()).getBlock();
            boolean flag = world.getBlockState(pos.below()).isFireSource(world,pos.below(),Direction.UP);

            if (!flag && world.isRaining() && this.isNearRain(world, pos))
            {
                world.removeBlock(pos,false);
            }
            else
            {
                int i = state.getValue(AGE);

                if (i < 15)
                {
                    state = state.setValue(AGE, i + rand.nextInt(3) / 2);
                    world.setBlock(pos, state, 4);
                }

                world.scheduleTick(pos,this,60+rand.nextInt(10));

                if (!flag)
                {
                    if (!this.canNeighborCatchFire(world, pos))
                    {
                        if ((!world.getBlockState(pos.below()).isFaceSturdy(world,pos.below(),Direction.UP) || i > 3) && world.dimension().location().equals(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("moreplanets","nibiru")))
                        {
                            world.removeBlock(pos,false);
                        }
                        return;
                    }

                    if (!this.canCatchFire(world, pos.below(), Direction.UP) && i == 15 && rand.nextInt(4) == 0)
                    {
                        world.removeBlock(pos,false);
                        return;
                    }
                }

                boolean flag1 = world.getBiome(pos).is(net.minecraft.tags.BiomeTags.INCREASED_FIRE_BURNOUT);
                int j = 0;

                if (flag1)
                {
                    j = -50;
                }

                this.tryCatchFire(world, pos.east(), 300 + j, rand, i, Direction.WEST);
                this.tryCatchFire(world, pos.west(), 300 + j, rand, i, Direction.EAST);
                this.tryCatchFire(world, pos.below(), 250 + j, rand, i, Direction.UP);
                this.tryCatchFire(world, pos.above(), 250 + j, rand, i, Direction.DOWN);
                this.tryCatchFire(world, pos.north(), 300 + j, rand, i, Direction.SOUTH);
                this.tryCatchFire(world, pos.south(), 300 + j, rand, i, Direction.NORTH);

                for (int k = -1; k <= 1; ++k)
                {
                    for (int l = -1; l <= 1; ++l)
                    {
                        for (int i1 = -1; i1 <= 4; ++i1)
                        {
                            if (k != 0 || i1 != 0 || l != 0)
                            {
                                int j1 = 100;

                                if (i1 > 1)
                                {
                                    j1 += (i1 - 1) * 100;
                                }

                                BlockPos blockpos = pos.offset(k, i1, l);
                                int k1 = this.getNeighborEncouragement(world, blockpos);

                                if (k1 > 0)
                                {
                                    int l1 = (k1 + 40 + world.getDifficulty().getId() * 7) / (i + 30);

                                    if (flag1)
                                    {
                                        l1 /= 2;
                                    }

                                    if (l1 > 0 && rand.nextInt(j1) <= l1 && (!world.isRaining() || !this.isNearRain(world, blockpos)))
                                    {
                                        int i2 = i + rand.nextInt(5) / 4;

                                        if (i2 > 15)
                                        {
                                            i2 = 15;
                                        }
                                        world.setBlock(blockpos, state.setValue(AGE, i2), 3);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
private void tryCatchFire(Level world, BlockPos pos, int chance, RandomSource random, int age, Direction face)
    {
        int i = world.getBlockState(pos).getFlammability(world,pos,face);

        if (random.nextInt(chance) < i)
        {
            BlockState iblockstate = world.getBlockState(pos);

            if (random.nextInt(age + 10) < 5 && !world.isRainingAt(pos))
            {
                int j = age + random.nextInt(5) / 4;

                if (j > 15)
                {
                    j = 15;
                }
                world.setBlock(pos, this.defaultBlockState().setValue(AGE, j), 3);
            }
            else
            {
                world.removeBlock(pos,false);
            }

            if (iblockstate.getBlock() == Blocks.TNT)
            {
                iblockstate.onCaughtFire(world,pos,face,null);
            }
        }
    }
private boolean canNeighborCatchFire(Level world, BlockPos pos)
    {
        for (Direction enumfacing : Direction.values())
        {
            if (this.canCatchFire(world, pos.relative(enumfacing), enumfacing.getOpposite()))
            {
                return true;
            }
        }
        return false;
    }
private int getNeighborEncouragement(Level world, BlockPos pos)
    {
        if (!world.isEmptyBlock(pos))
        {
            return 0;
        }
        else
        {
            int i = 0;

            for (Direction enumfacing : Direction.values())
            {
                i = Math.max(world.getBlockState(pos.relative(enumfacing)).getFlammability(world, pos.relative(enumfacing), enumfacing.getOpposite()), i);
            }
            return i;
        }
    }
}