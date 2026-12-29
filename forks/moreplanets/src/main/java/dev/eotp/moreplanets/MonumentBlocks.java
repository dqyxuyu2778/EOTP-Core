package dev.eotp.moreplanets;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.item.DyeColor;
import net.minecraft.util.RandomSource;
import net.minecraft.core.particles.ParticleTypes;
/** Original Nibiru monument materials and infection-only sponge absorption. */
public final class MonumentBlocks {
 public static void register(){
 MorePlanets.block("infected_sea_lantern",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.SEA_LANTERN).strength(.3F)));
 MorePlanets.block("infected_sponge",()->new InfectedSponge(false));MorePlanets.block("infected_wet_sponge",()->new InfectedSponge(true));
 MorePlanets.block("multalic_crystal_block",()->new StainedGlassBlock(DyeColor.BLUE,BlockBehaviour.Properties.ofFullCopy(Blocks.BLUE_STAINED_GLASS).strength(3)){
 @Override protected int getLightBlock(BlockState state,BlockGetter level,BlockPos pos){return 3;}
 @Override public Integer getBeaconColorMultiplier(BlockState state,LevelReader level,BlockPos pos,BlockPos beacon){return 0xff002c7f;}
 });
 }
 private static final class InfectedSponge extends Block {
 private final boolean wet;InfectedSponge(boolean wet){super(BlockBehaviour.Properties.ofFullCopy(wet?Blocks.WET_SPONGE:Blocks.SPONGE).strength(.6F));this.wet=wet;}
 @Override protected void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){if(!old.is(this))absorb(level,pos);}
 @Override protected void neighborChanged(BlockState state,Level level,BlockPos pos,Block other,BlockPos from,boolean moving){absorb(level,pos);}
 private void absorb(Level level,BlockPos pos){if(wet||level.isClientSide)return;record Visit(BlockPos pos,int depth){}var queue=new ArrayDeque<Visit>();var removed=new ArrayList<BlockPos>();queue.add(new Visit(pos,0));var water=PlanetFluids.ALL.get("infected_water_fluid_mp").block.get();while(!queue.isEmpty()){var visit=queue.remove();for(Direction direction:Direction.values()){BlockPos next=visit.pos.relative(direction);if(level.getBlockState(next).is(water)){level.setBlock(next,Blocks.AIR.defaultBlockState(),2);removed.add(next);if(visit.depth<6)queue.add(new Visit(next,visit.depth+1));}}if(removed.size()>64)break;}if(!removed.isEmpty()){level.setBlock(pos,MorePlanets.CONTENT.get("infected_wet_sponge").get().defaultBlockState(),2);for(BlockPos q:removed)level.updateNeighborsAt(q,Blocks.AIR);level.levelEvent(2001,pos,Block.getId(water.defaultBlockState()));}}
 }
}
