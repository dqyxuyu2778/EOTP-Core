package dev.eotp.core.dimension.nether;

import dev.eotp.core.dimension.ForkContent;
import dev.eotp.core.dimension.ecology.nether.GloomwoodTreeFeature;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;

public final class NetherSeedlings {
    static final GameRules.Key<GameRules.BooleanValue> LARGE_WILLOWS = GameRules.register("betternether:grow_large_willows",GameRules.Category.UPDATES,GameRules.BooleanValue.create(true));
    static TagKey<Block> tag(String name) {return TagKey.create(Registries.BLOCK,ForkContent.id(name));}
    static final TagKey<Block> TERRAIN=tag("ecology/wover/surfaces/nether/terrain");
    static final TagKey<Block> SOUL=tag("ecology/wover/surfaces/soul_ground");
    static final TagKey<Block> RACK=tag("ecology/wover/surfaces/nether/netherrack");
    static final TagKey<Block> MYCELIUM=tag("ecology/wover/surfaces/nether/mycelium");
    static final TagKey<Block> SCULK=tag("ecology/wover/surfaces/sculk_like");
    static final TagKey<Block> FERTILE=tag("betternether/nether_farmland");

    static boolean ground(BlockState state) {
        return state.is(TERRAIN)||state.is(SOUL)||state.is(RACK)||state.is(MYCELIUM)||state.is(FERTILE)||state.is(BlockTags.NYLIUM)||state.is(BlockTags.BASE_STONE_NETHER);
    }
    static boolean place(String name, ServerLevel level,BlockPos pos,RandomSource random) {
        return level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOptional(ForkContent.id("betternether/"+name))
                .orElseThrow().place(level,level.getChunkSource().getGenerator(),random,pos);
    }
    static class Tree extends SaplingBlock {
        final String feature;
        Tree(String feature) {
            super(null,Properties.ofFullCopy(Blocks.OAK_SAPLING));
            this.feature=feature;
        }
        @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos) {
            if(feature.equals("tree_mushroom_fir"))return state.is(MYCELIUM);
            return ground(state)||(feature.equals("tree_gloomwood")?state.is(SCULK):state.is(BlockTags.SAND));
        }
        @Override public boolean isValidBonemealTarget(LevelReader level,BlockPos pos,BlockState state) {
            return !feature.equals("tree_gloomwood")||GloomwoodTreeFeature.hasRoomToGrow(level,pos);
        }
        @Override public boolean isBonemealSuccess(Level level,RandomSource rng,BlockPos pos,BlockState state){return rng.nextFloat()<.45F;}
        @Override public void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource rng) {
            if(isBonemealSuccess(level,rng,pos,state))advanceTree(level,pos,state,rng);
        }
        String feature(BlockState state){return feature;}
        @Override public void advanceTree(ServerLevel level,BlockPos pos,BlockState state,RandomSource rng) {
            if(state.getValue(STAGE)==0){level.setBlock(pos,state.cycle(STAGE),4);return;}
            if(feature.equals("tree_willow") && level.getGameRules().getBoolean(LARGE_WILLOWS)) {
                for(int x=-1;x<=0;x++)for(int z=-1;z<=0;z++){
                    var base=pos.offset(x,0,z);
                    var positions=new BlockPos[]{base,base.east(),base.south(),base.east().south()};
                    var states=new BlockState[4];
                    boolean full=true;
                    for(int n=0;n<4;n++){ states[n]=level.getBlockState(positions[n]);full &= states[n].is(this); }
                    if(!full)continue;
                    for(var at:positions)level.setBlock(at,Blocks.AIR.defaultBlockState(),4);
                    if(place("tree_old_willow",level,base,rng))return;
                    for(int n=0;n<4;n++)level.setBlock(positions[n],states[n],4);
                    x=1;break;
                }
            }
            var empty=level.getFluidState(pos).createLegacyBlock();
            level.setBlock(pos,empty,4);
            if(!place(feature(state),level,pos,rng))level.setBlock(pos,state,4);
            else if(level.getBlockState(pos)==empty)level.sendBlockUpdated(pos,state,empty,2);
        }
    }
    static class Hanging extends Tree {
        static final BooleanProperty TOP=BooleanProperty.create("top");
        Hanging() {super("stalagnate");registerDefaultState(defaultBlockState().setValue(TOP,true));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(TOP);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            var side=ctx.getClickedFace();
            return side.getAxis()==Direction.Axis.Y?defaultBlockState().setValue(TOP,side==Direction.DOWN):null;
        }
        @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
            var support=level.getBlockState(state.getValue(TOP)?pos.above():pos.below());return support.is(RACK)||support.is(Blocks.NETHERRACK)||support.is(FERTILE);
        }
        @Override String feature(BlockState state){return state.getValue(TOP)?"stalagnate_down":"stalagnate";}
        @Override public boolean isBonemealSuccess(Level level,RandomSource rng,BlockPos pos,BlockState state){return rng.nextInt(16)==0&&level.isEmptyBlock(state.getValue(TOP)?pos.below():pos.above());}
        @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx){
            return state.getValue(TOP)?box(4,4,4,12,16,12):box(4,0,4,12,12,12);
        }
    }
    static class Sprout extends BushBlock implements BonemealableBlock {
        private static final com.mojang.serialization.MapCodec<Sprout> CODEC=com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(i->i.group(
                com.mojang.serialization.Codec.STRING.fieldOf("target").forGetter(s->s.target),
                com.mojang.serialization.Codec.BOOL.fieldOf("mushroom").forGetter(s->s.mushroom)).apply(i,Sprout::new));
        @Override protected com.mojang.serialization.MapCodec<? extends BushBlock> codec(){return CODEC;}
        final String target;
        final boolean mushroom;
        Sprout(String target,boolean mushroom) {
            super(Properties.ofFullCopy(Blocks.OAK_SAPLING).lightLevel(s->mushroom?9:0));
            this.target=target;this.mushroom=mushroom;
        }
        @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos){
            if(target.equals("giant_mold"))return state.is(MYCELIUM);
            return mushroom?state.is(BlockTags.NYLIUM):ground(state)||state.is(BlockTags.SAND);
        }
        @Override public boolean isValidBonemealTarget(LevelReader level,BlockPos pos,BlockState state){return true;}
        @Override public boolean isBonemealSuccess(Level level,RandomSource rng,BlockPos pos,BlockState state){return rng.nextFloat()<(mushroom?.4F:.45F);}
        @Override public void performBonemeal(ServerLevel level,RandomSource rng,BlockPos pos,BlockState state){
            if(mushroom) {
                // The world-generation entry point expects an empty origin.
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 4);
                if (!place(target,level,pos,rng)) level.setBlock(pos,state,4);
            }
            else level.setBlockAndUpdate(pos,BuiltInRegistries.BLOCK.getOptional(ForkContent.id("betternether/"+target)).orElseThrow().defaultBlockState());
        }
        @Override public void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource rng){
            boolean grow=mushroom?isBonemealSuccess(level,rng,pos,state):rng.nextInt(level.getBlockState(pos.below()).is(FERTILE)?8:16)==0;
            if(grow)performBonemeal(level,rng,pos,state);
        }
        @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx){return box(4,0,4,12,mushroom?6:14,12);}
    }
    private static final class CeilingSeed extends Sprout {
        CeilingSeed(String feature){super(feature,true);}
        @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
            var above=pos.above(); var support=level.getBlockState(above);
            return target.equals("eye_vine")?support.is(RACK):support.isFaceSturdy(level,above,Direction.DOWN);
        }
        @Override protected BlockState updateShape(BlockState state,Direction side,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos other){
            return canSurvive(state,level,pos)?state:Blocks.AIR.defaultBlockState();
        }
        @Override public boolean isBonemealSuccess(Level level,RandomSource random,BlockPos pos,BlockState state){
            return random.nextInt(4)==0 && level.isEmptyBlock(pos.below());
        }
        @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx){return box(4,6,4,12,16,12);}
    }
    private static void add(String name,java.util.function.Supplier<Block> factory){
        ForkContent.ITEMS.registerSimpleBlockItem(ForkContent.BLOCKS.register("betternether/"+name,factory));
    }
    public static void register() {
        add("anchor_tree_sapling",BlockAnchorTreeSapling::new);
        add("mushroom_fir_sapling",()->new Tree("tree_mushroom_fir"));
        add("rubeus_sapling",()->new Tree("tree_rubeus"));
        add("nether_sakura_sapling",()->new Tree("tree_sakura") {
            @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){return level.getBlockState(pos.above()).is(RACK);}
            @Override protected BlockState updateShape(BlockState state,Direction side,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos other){return canSurvive(state,level,pos)?state:Blocks.AIR.defaultBlockState();}
        });
        add("giant_mold_sapling",()->new Sprout("giant_mold",true));
        for(String vine: new String[]{"eye","lumabus","golden_lumabus"})
            add(vine+"_seed",()->new CeilingSeed(vine+"_vine"));
        add("black_apple_seed",()->new Sprout("black_apple",false));
        add("ink_bush_seed",()->new Sprout("ink_bush",false));
        add("jellyfish_mushroom_sapling",()->new Sprout("jellyfish_mushroom",true));
        add("willow_sapling",()->new Tree("tree_willow"));
        add("gloomwood_sapling",()->new Tree("tree_gloomwood"));
        add("stalagnate_seed",Hanging::new);
    }
}
