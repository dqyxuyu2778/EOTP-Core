package dev.eotp.moreplanets.dungeon;
import java.util.*;
import javax.annotation.Nullable;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import dev.eotp.moreplanets.MorePlanets;
/** Original seven Nibiru hosts, with the native silverfish goals adapted to this infestation only. */
public final class NibiruInfestation {
 public static final List<String> HOSTS=List.of("nibiru_rock","nibiru_cobblestone","nibiru_vein_cobblestone","infected_stone_bricks","infected_vein_stone_bricks","infected_cracked_stone_bricks","infected_chiseled_stone_bricks");
 private static final Map<Block,Stone> INFESTED=new IdentityHashMap<>();
 public static boolean isHost(BlockState state){return INFESTED.containsKey(state.getBlock());}
 public static BlockState infestedState(BlockState host){return INFESTED.get(host.getBlock()).defaultBlockState();}
 public static void register(){for(String host:HOSTS){var block=MorePlanets.BLOCKS.register("infested_"+host,()->new Stone(DungeonContent.block(host)));MorePlanets.ITEMS.registerSimpleBlockItem(block);}}
 public static final class Stone extends Block {
  private final Block host;
  Stone(Block host){super(BlockBehaviour.Properties.ofFullCopy(host).destroyTime(host.defaultDestroyTime()/2).explosionResistance(.75F));this.host=host;INFESTED.put(host,this);}
  public BlockState hostState(BlockState state){return host.defaultBlockState();}
  @Override protected void spawnAfterBreak(BlockState state,ServerLevel level,BlockPos pos,ItemStack tool,boolean dropExperience){
   super.spawnAfterBreak(state,level,pos,tool,dropExperience);
   if(level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)&&!EnchantmentHelper.hasTag(tool,EnchantmentTags.PREVENTS_INFESTED_SPAWNS)){
    var worm=NibiruMobs.WORM.get().create(level);if(worm!=null){worm.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);level.addFreshEntity(worm);worm.spawnAnim();}
   }
  }
 }
    static class MergeGoal extends RandomStrollGoal {
        @Nullable
        private Direction selectedDirection;
        private boolean doMerge;

        public MergeGoal(NibiruMobs.InfectedWorm p_33558_) {
            super(p_33558_, 1.0, 10);
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (this.mob.getTarget() != null) {
                return false;
            } else if (!this.mob.getNavigation().isDone()) {
                return false;
            } else {
                RandomSource randomsource = this.mob.getRandom();
                if (net.neoforged.neoforge.event.EventHooks.canEntityGrief(this.mob.level(), this.mob) && randomsource.nextInt(reducedTickDelay(10)) == 0) {
                    this.selectedDirection = Direction.getRandom(randomsource);
                    BlockPos blockpos = BlockPos.containing(this.mob.getX(), this.mob.getY() + 0.5, this.mob.getZ()).relative(this.selectedDirection);
                    BlockState blockstate = this.mob.level().getBlockState(blockpos);
                    if (NibiruInfestation.isHost(blockstate)) {
                        this.doMerge = true;
                        return true;
                    }
                }

                this.doMerge = false;
                return super.canUse();
            }
        }

        @Override
        public boolean canContinueToUse() {
            return this.doMerge ? false : super.canContinueToUse();
        }

        @Override
        public void start() {
            if (!this.doMerge) {
                super.start();
            } else {
                LevelAccessor levelaccessor = this.mob.level();
                BlockPos blockpos = BlockPos.containing(this.mob.getX(), this.mob.getY() + 0.5, this.mob.getZ()).relative(this.selectedDirection);
                BlockState blockstate = levelaccessor.getBlockState(blockpos);
                if (NibiruInfestation.isHost(blockstate)) {
                    levelaccessor.setBlock(blockpos, NibiruInfestation.infestedState(blockstate), 3);
                    this.mob.spawnAnim();
                    this.mob.discard();
                }
            }
        }
    }

    static class WakeGoal extends Goal {
        private final NibiruMobs.InfectedWorm silverfish;
        private int lookForFriends;

        public WakeGoal(NibiruMobs.InfectedWorm p_33565_) {
            this.silverfish = p_33565_;
        }

        public void notifyHurt() {
            if (this.lookForFriends == 0) {
                this.lookForFriends = this.adjustedTickDelay(20);
            }
        }

        @Override
        public boolean canUse() {
            return this.lookForFriends > 0;
        }

        @Override
        public void tick() {
            this.lookForFriends--;
            if (this.lookForFriends <= 0) {
                Level level = this.silverfish.level();
                RandomSource randomsource = this.silverfish.getRandom();
                BlockPos blockpos = this.silverfish.blockPosition();

                for (int i = 0; i <= 5 && i >= -5; i = (i <= 0 ? 1 : 0) - i) {
                    for (int j = 0; j <= 10 && j >= -10; j = (j <= 0 ? 1 : 0) - j) {
                        for (int k = 0; k <= 10 && k >= -10; k = (k <= 0 ? 1 : 0) - k) {
                            BlockPos blockpos1 = blockpos.offset(j, i, k);
                            BlockState blockstate = level.getBlockState(blockpos1);
                            Block block = blockstate.getBlock();
                            if (block instanceof NibiruInfestation.Stone) {
                                if (net.neoforged.neoforge.event.EventHooks.canEntityGrief(level, this.silverfish)) {
                                    level.destroyBlock(blockpos1, true, this.silverfish);
                                } else {
                                    level.setBlock(blockpos1, ((NibiruInfestation.Stone)block).hostState(level.getBlockState(blockpos1)), 3);
                                }

                                if (randomsource.nextBoolean()) {
                                    return;
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
