package dev.eotp.core.dimension.end;

import dev.eotp.core.dimension.ForkContent;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.phys.shapes.*;

public final class EndSapling extends SaplingBlock {
    private final Set<String> ground;
    private final ResourceKey<ConfiguredFeature<?,?>> feature;
    private static final VoxelShape SHAPE=Block.box(4,0,4,12,14,12);

    private EndSapling(String tree,int light,String... ground){
        super(null,Properties.ofFullCopy(Blocks.OAK_SAPLING).lightLevel(state->light));
        this.ground=Set.of(ground);
        this.feature=ResourceKey.create(Registries.CONFIGURED_FEATURE,ResourceLocation.parse("betterend:betterend/"+tree));
    }
    @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos){
        ResourceLocation id=BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return ForkContent.owns(id) && id.getPath().startsWith("betterend/") && ground.contains(id.getPath().replace("/basic/","/").substring(10));
    }
    @Override public VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext context){return SHAPE;}
    @Override public boolean isBonemealSuccess(Level level,RandomSource random,BlockPos pos,BlockState state){return random.nextInt(16)==0;}
    @Override public void advanceTree(ServerLevel level,BlockPos pos,BlockState state,RandomSource random){
        if(state.getValue(STAGE)==0){level.setBlock(pos,state.cycle(STAGE),4);return;}
        var value=level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOptional(feature.location());
        if(value.isEmpty())return;
        var empty=level.getFluidState(pos).createLegacyBlock();
        level.setBlock(pos,empty,4);
        if(!value.get().place(level,level.getChunkSource().getGenerator(),random,pos))level.setBlock(pos,state,4);
        else if(level.getBlockState(pos)==empty)level.sendBlockUpdated(pos,state,empty,2);
    }
    @Override public void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
        if(isBonemealSuccess(level,random,pos,state))advanceTree(level,pos,state,random);
    }
    private static void register(String name,String tree,int light,String... ground){
        var block=ForkContent.BLOCKS.register("betterend/"+name+"_sapling",()->new EndSapling(tree,light,ground));
        ForkContent.ITEMS.registerSimpleBlockItem(block);
    }
    public static void register(){
        register("dragon_tree","dragon_tree",0,"shadow_grass");
        register("helix_tree","helix_tree",0,"amber_moss");
        register("lacugrove","lacugrove",0,"end_moss","endstone_dust");
        register("lucernia","lucernia",0,"rutiscus");
        register("mossy_glowshroom","mossy_glowshroom",7,"end_moss","end_mycelium");
        register("pythadendron","pythadendron_tree",0,"chorus_nylium");
        register("tenanea","tenanea",0,"pink_moss");
        register("umbrella_tree","umbrella_tree",0,"jungle_moss");
    }
}
