/*
 * Minecraft Forge
 * Copyright (c) 2016-2020.
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation version 2.1
 * of the License.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301  USA
 */

// Adapted for NeoForge 1.21.1 by EOTP. Only this finite-flow implementation is LGPL-2.1-only.
package dev.eotp.moreplanets;
import net.minecraft.core.*;import net.minecraft.server.level.ServerLevel;import net.minecraft.util.RandomSource;import net.minecraft.sounds.*;import net.minecraft.world.entity.*;import net.minecraft.world.entity.item.ItemEntity;import net.minecraft.world.entity.player.Player;import net.minecraft.world.item.*;import net.minecraft.world.level.*;import net.minecraft.world.level.block.*;import net.minecraft.world.level.block.state.*;import net.minecraft.world.level.material.*;import net.minecraft.world.phys.shapes.*;
/** Native bucket/fluid integration with Forge 1.12 finite volume conservation and upward density flow. */
public final class FiniteGasBlock extends Block implements BucketPickup {
 private final PlanetGases.Gas gas;private final int density;private final int densityDir=1,quantaPerBlock=8,tickRate=5;
 FiniteGasBlock(PlanetGases.Gas gas){super(BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noCollission().noLootTable());this.gas=gas;density=gas.density;registerDefaultState(stateDefinition.any().setValue(PlanetGases.QUANTA,7));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(PlanetGases.QUANTA);}
 @Override protected FluidState getFluidState(BlockState state){return gas.fluid.get().defaultFluidState().setValue(PlanetGases.QUANTA,state.getValue(PlanetGases.QUANTA));}
 @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.INVISIBLE;}
 @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return Shapes.empty();}
 @Override protected void onPlace(BlockState s,Level l,BlockPos p,BlockState old,boolean moving){l.scheduleTick(p,this,tickRate);}
 @Override protected void neighborChanged(BlockState s,Level l,BlockPos p,Block b,BlockPos from,boolean moving){l.scheduleTick(p,this,tickRate);}
 @Override public ItemStack pickupBlock(Player player,LevelAccessor l,BlockPos p,BlockState s){if(s.getValue(PlanetGases.QUANTA)==7){l.setBlock(p,Blocks.AIR.defaultBlockState(),3);return new ItemStack(gas.bucket.get());}return ItemStack.EMPTY;}
 @Override public java.util.Optional<SoundEvent> getPickupSound(){return java.util.Optional.of(SoundEvents.BUCKET_FILL);}
 @Override protected void entityInside(BlockState s,Level l,BlockPos p,Entity e){if(gas.name.equals("helium_gas")&&!(e instanceof Player player&&player.getAbilities().flying)){var v=e.getDeltaMovement();e.setDeltaMovement(v.x,e instanceof ItemEntity?.32:.28,v.z);e.fallDistance=0;}}
 private int getQuantaValueBelow(Level l,BlockPos p,int limit){BlockState s=l.getBlockState(p);if(s.isAir())return 0;if(!s.is(this))return -1;int amount=s.getValue(PlanetGases.QUANTA)+1;return amount<limit?amount:-1;}
 private boolean displaceIfPossible(Level l,BlockPos p){BlockState s=l.getBlockState(p);return !s.is(this)&&s.getFluidState().isEmpty()&&s.canBeReplaced()&&s.getBlock()!=Blocks.FIRE;}
 private int getDensity(Level l,BlockPos p){var f=l.getFluidState(p);return f.isEmpty()?Integer.MAX_VALUE:f.getFluidType().getDensity();}
    protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource rand)
    {
        boolean changed = false;
        int quantaRemaining = state.getValue(PlanetGases.QUANTA) + 1;

        // Flow vertically if possible
        int prevRemaining = quantaRemaining;
        quantaRemaining = tryToFlowVerticallyInto(world, pos, quantaRemaining);

        if (quantaRemaining < 1)
        {
            return;
        }
        else if (quantaRemaining != prevRemaining)
        {
            changed = true;
            if (quantaRemaining == 1)
            {
                world.setBlockAndUpdate(pos, state.setValue(PlanetGases.QUANTA, quantaRemaining - 1));
                return;
            }
        }
        else if (quantaRemaining == 1)
        {
            return;
        }

        // Flow out if possible
        int lowerThan = quantaRemaining - 1;
        int total = quantaRemaining;
        int count = 1;

        for (Direction side : Direction.Plane.HORIZONTAL)
        {
            BlockPos off = pos.relative(side);
            if (displaceIfPossible(world, off))
                world.removeBlock(off,false);

            int quanta = getQuantaValueBelow(world, off, lowerThan);
            if (quanta >= 0)
            {
                count++;
                total += quanta;
            }
        }

        if (count == 1)
        {
            if (changed)
            {
                world.setBlockAndUpdate(pos, state.setValue(PlanetGases.QUANTA, quantaRemaining - 1));
            }
            return;
        }

        int each = total / count;
        int rem = total % count;

        for (Direction side : Direction.Plane.HORIZONTAL)
        {
            BlockPos off = pos.relative(side);
            int quanta = getQuantaValueBelow(world, off, lowerThan);
            if (quanta >= 0)
            {
                int newQuanta = each;
                if (rem == count || rem > 1 && rand.nextInt(count - rem) != 0)
                {
                    ++newQuanta;
                    --rem;
                }

                if (newQuanta != quanta)
                {
                    if (newQuanta == 0)
                    {
                        world.removeBlock(off,false);
                    }
                    else
                    {
                        world.setBlockAndUpdate(off, defaultBlockState().setValue(PlanetGases.QUANTA, newQuanta - 1));
                    }
                    world.scheduleTick(off, this, tickRate);
                }
                --count;
            }
        }

        if (rem > 0)
        {
            ++each;
        }
        world.setBlockAndUpdate(pos, state.setValue(PlanetGases.QUANTA, each - 1));
    }

    public int tryToFlowVerticallyInto(ServerLevel world, BlockPos pos, int amtToInput)
    {
        BlockState myState = world.getBlockState(pos);
        BlockPos other = pos.offset(0, densityDir, 0);
        if (world.isOutsideBuildHeight(other))
        {
            world.removeBlock(pos,false);
            return 0;
        }

        int amt = getQuantaValueBelow(world, other, quantaPerBlock);
        if (amt >= 0)
        {
            amt += amtToInput;
            if (amt > quantaPerBlock)
            {
                world.setBlockAndUpdate(other, myState.setValue(PlanetGases.QUANTA, quantaPerBlock - 1));
                world.scheduleTick(other, this, tickRate);
                return amt - quantaPerBlock;
            }
            else if (amt > 0)
            {
                world.setBlockAndUpdate(other, myState.setValue(PlanetGases.QUANTA, amt - 1));
                world.scheduleTick(other, this, tickRate);
                world.removeBlock(pos,false);
                return 0;
            }
            return amtToInput;
        }
        else
        {
            int density_other = getDensity(world, other);
            if (density_other == Integer.MAX_VALUE)
            {
                if (displaceIfPossible(world, other))
                {
                    world.setBlockAndUpdate(other, myState.setValue(PlanetGases.QUANTA, amtToInput - 1));
                    world.scheduleTick(other, this, tickRate);
                    world.removeBlock(pos,false);
                    return 0;
                }
                else
                {
                    return amtToInput;
                }
            }

            if (densityDir < 0)
            {
                if (density_other < density) // then swap
                {
                    BlockState state = world.getBlockState(other);
                    world.setBlockAndUpdate(other, myState.setValue(PlanetGases.QUANTA, amtToInput - 1));
                    world.setBlockAndUpdate(pos,   state);
                    world.scheduleTick(other, this, tickRate);
                    world.scheduleTick(pos,   state.getBlock(), tickRate);
                    return 0;
                }
            }
            else
            {
                if (density_other > density)
                {
                    BlockState state = world.getBlockState(other);
                    world.setBlockAndUpdate(other, myState.setValue(PlanetGases.QUANTA, amtToInput - 1));
                    world.setBlockAndUpdate(pos, state);
                    world.scheduleTick(other, this,  tickRate);
                    world.scheduleTick(pos, state.getBlock(), tickRate);
                    return 0;
                }
            }
            return amtToInput;
        }
    }

}
