package dev.eotp.core.integration.crystals;

import com.google.gson.JsonObject;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.crystals.CrystalCatalog.Cluster;
import dev.eotp.core.integration.crystals.CrystalCatalog.Crystal;
import dev.eotp.core.integration.crystals.CrystalCatalog.Mother;
import java.nio.file.Path;
import java.util.*;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public final class CrystalTypes {
    private CrystalTypes() {}
    private static volatile CrystalCatalog catalog = CrystalCatalog.EMPTY;
    static CrystalCatalog catalog() { return catalog; }
    private static final Map<String,DeferredBlock<AmethystClusterBlock>> clusters=new LinkedHashMap<>();
    static final List<String> BUD_SIZES = List.of("small","medium","large");
    static String bud(String id,int stage){return "crystal_bud/"+id+"/"+BUD_SIZES.get(stage);}
    static final class Mature extends AmethystClusterBlock {
        final String crystal;
        Mature(String crystal){
            super(7,3,BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_CLUSTER));
            this.crystal=crystal;
        }
    }
    private static final Map<String,List<DeferredBlock<Bud>>> buds=new LinkedHashMap<>();
    // A mature cluster owned by another mod keeps its original ID, item, loot and behavior.
    private static final Map<String,Block> nativeClusters = new HashMap<>();
    private static Block matureBlock(String id) {
        var local = clusters.get(id);
        return local == null ? Objects.requireNonNull(nativeClusters.get(id), id) : local.get();
    }
    static Block stageBlock(Mature mature,int stage){
        return stage==3 ? mature : buds.get(mature.crystal).get(stage).get();
    }
    private static final class Bud extends AmethystClusterBlock {
        final String crystal;
        final int stage;
        Bud(String crystal,int stage){
            super(3+stage,stage==0?4:3,BlockBehaviour.Properties.ofFullCopy(switch(stage){
                case 0 -> Blocks.SMALL_AMETHYST_BUD; case 1 -> Blocks.MEDIUM_AMETHYST_BUD; default -> Blocks.LARGE_AMETHYST_BUD;
            }).requiresCorrectToolForDrops());
            this.crystal=crystal;
            this.stage=stage;
        }
        Block next(){return stage==2?matureBlock(crystal):buds.get(crystal).get(stage+1).get();}
    }
    private static final Map<String,DeferredBlock<AmethystBlock>> rocks=new LinkedHashMap<>();
    private static final Map<String,DeferredItem<Item>> shards=new LinkedHashMap<>();
    // Published once after setup. BlockState instances are canonical, including water and facing.
    private static volatile Map<BlockState, BlockState> lookup = Map.of();
    static String mother(String path){return "budding_" + path;}
    static String cluster(String path){return "crystal_cluster/" + path;}
    static String shard(String path){return "crystal/" + path;}
    private static boolean active(String mod){return mod==null || mod.equals("minecraft") || ModList.get().isLoaded(mod);}
    private static final Map<String,List<JsonObject>> scripts = new LinkedHashMap<>();
    private static boolean frozen;
    public static void defineCrystal(JsonObject json) { stage("types", json); }
    public static void defineCluster(JsonObject json) { stage("clusters", json); }
    public static void defineMother(JsonObject json) { stage("mothers", json); }
    private static void stage(String kind, JsonObject json) {
        if (frozen) throw new IllegalStateException("Crystal definitions require a full restart");
        if (!json.has("id")) throw new IllegalArgumentException("Missing crystal definition id");
        scripts.computeIfAbsent(kind, key -> new ArrayList<>()).add(json.deepCopy());
    }

    public static void register(IEventBus bus){
        InfusionRecipe.register(bus);
        DepthGrowthRecipe.register(bus);
        RadiationRecipe.register(bus);
        bus.addListener((net.neoforged.neoforge.registries.NewRegistryEvent event) -> prepareRegistry());
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(CrystalTypes::validateRegistryLinks));
        bus.addListener(CrystalPack::add);
        bus.addListener(CrystalTypes::hide);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(CrystalMigration::load);
    }

    private static void prepareRegistry(){
        frozen = true;
        var builtin = ModList.get().getModFileById(EOTPCore.MOD_ID).getFile();
        Path external = FMLPaths.CONFIGDIR.get().resolve("eotp_core/crystal_catalog");
        catalog = CrystalCatalog.load(builtin.findResource("data", "eotp_core", "crystal_catalog"),
                external, scripts, CrystalTypes::active);
        scripts.clear();
        for (Crystal type : catalog.crystals().values()) {
            if (type.itemModel() != null) shards.put(type.id(), EOTPCore.ITEMS.registerSimpleItem(shard(type.id())));
        }
        for (Cluster c : catalog.clusters().values()) {
            var b = c.nativeMature() == null
                    ? EOTPCore.BLOCKS.<AmethystClusterBlock>register(cluster(c.id()), () -> new Mature(c.id()))
                    : null;
            var stages=new ArrayList<DeferredBlock<Bud>>();
            for(int stage=0;stage<BUD_SIZES.size();stage++){
                final int index=stage;
                var bud=EOTPCore.BLOCKS.register(bud(c.id(),stage),()->new Bud(c.id(),index));
                EOTPCore.ITEMS.registerSimpleBlockItem(bud);
                stages.add(bud);
            }
            buds.put(c.id(),List.copyOf(stages));
            if (b != null) {
                clusters.put(c.id(),b);
                EOTPCore.ITEMS.registerSimpleBlockItem(b);
            }
        }
        for(var m:catalog.mothers().values()){
            var b=EOTPCore.BLOCKS.<AmethystBlock>register(mother(m.id()), () ->
                    m.id().equals("cola") && active("nuclearcraftneohaul")
                            ? new RadiationMother(m) : new MotherBlock(m));
            rocks.put(m.id(),b);EOTPCore.ITEMS.registerSimpleBlockItem(b);
        }
        CrystalRegistryAliases.add(catalog);
    }

    private static void validateRegistryLinks() {
        for (Crystal type : catalog.crystals().values()) checkItem(type.itemId(), "crystal type " + type.id());
        for (Cluster cluster : catalog.clusters().values()) {
            checkItem(cluster.drop(), "drop for cluster " + cluster.id());
            if (cluster.nativeMature() == null) continue;
            Block target = checkBlock(ResourceLocation.parse(cluster.nativeMature()), "mature cluster for " + cluster.id());
            BlockState state = target.defaultBlockState();
            if (!state.hasProperty(AmethystClusterBlock.FACING) || !state.hasProperty(AmethystClusterBlock.WATERLOGGED))
                throw new IllegalArgumentException("Mature cluster must support facing and waterlogging: " + cluster.nativeMature());
            nativeClusters.put(cluster.id(), target);
        }
        for (Mother mother : catalog.mothers().values()) if (mother.decayTo() != null)
            checkBlock(ResourceLocation.parse(mother.decayTo()), "decay target for " + mother.id());
        Map<Block,Block> mapped = new IdentityHashMap<>();
        catalog.replacements().forEach((from, to) -> mapped.put(
                checkBlock(from, "source of crystal replacement " + from),
                checkBlock(to, "target of crystal replacement " + from)));
        lookup = replacementStates(mapped);
    }

    static Map<BlockState, BlockState> replacementStates(Map<Block, Block> blocks) {
        var states = new IdentityHashMap<BlockState, BlockState>();
        blocks.forEach((source, target) -> {
            for (var state : source.getStateDefinition().getPossibleStates()) {
                states.put(state, target.withPropertiesOf(state));
            }
        });
        return states;
    }
    private static void checkItem(String id, String usage) {
        if (BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElse(Items.AIR) == Items.AIR)
            throw new IllegalArgumentException("Missing item " + id + " (" + usage + ")");
    }
    private static Block checkBlock(ResourceLocation id, String usage) {
        Block block = BuiltInRegistries.BLOCK.getOptional(id).orElse(Blocks.AIR);
        if (block == Blocks.AIR) throw new IllegalArgumentException("Missing block " + id + " (" + usage + ")");
        return block;
    }
    private static void hide(BuildCreativeModeTabContentsEvent event){
        for(var old:catalog.replacements().keySet()){
            var item=BuiltInRegistries.ITEM.getOptional(old).orElse(Items.AIR);if(item==Items.AIR)continue;
            var stack=new ItemStack(item);
            if(event.getParentEntries().contains(stack))event.remove(stack,CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
            if(event.getSearchEntries().contains(stack))event.remove(stack,CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY);
        }
    }
    public static void display(CreativeModeTab.Output out) {
        rocks.values().forEach(b -> out.accept(b.get()));
        buds.values().forEach(stages -> stages.forEach(b -> out.accept(b.get())));
        clusters.values().forEach(b -> out.accept(b.get()));
        shards.values().forEach(i -> out.accept(i.get()));
    }
    public static Map<String,String> replacementIds(){
        Map<String,String> result=new LinkedHashMap<>();
        catalog.replacements().forEach((id,to)->result.put(id.toString(),to.toString()));return result;
    }
    public static BlockState replacement(BlockState state) {
        var target = lookup.get(state);
        return target == null ? state : target;
    }
    static boolean retired(BlockState state) {
        return lookup.containsKey(state);
    }
    public static List<Block> rainbowBlocks() {
        List<Block> list = new ArrayList<>();
        for (Cluster c : catalog.clusters().values()) if (c.rainbow()) {
            list.add(clusters.get(c.id()).get());
            buds.get(c.id()).forEach(b -> list.add(b.get()));
        }
        for (Mother m : catalog.mothers().values()) if (m.rainbow()) list.add(rocks.get(m.id()).get());
        return list;
    }
    public static Map<Block,Integer> fixedBlockColors() {
        Map<Block,Integer> colors = new LinkedHashMap<>();
        for (Cluster c : catalog.clusters().values()) if (c.color() != null) {
            int rgb = Integer.parseInt(c.color().substring(1),16);
            colors.put(clusters.get(c.id()).get(), rgb);
            buds.get(c.id()).forEach(b -> colors.put(b.get(), rgb));
        }
        for (Mother m : catalog.mothers().values()) if (m.color() != null)
            colors.put(rocks.get(m.id()).get(),Integer.parseInt(m.color().substring(1),16));
        return colors;
    }
    /** A random tick must not request or wait on a neighboring chunk. */
    @Nullable
    static BlockState loadedState(ServerLevel level, BlockPos origin, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos)) return null;
        long key = ChunkPos.asLong(pos);
        if (key == ChunkPos.asLong(origin)) return level.getBlockState(pos);
        var chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(key), ChunkPos.getZ(key));
        return chunk == null ? null : chunk.getBlockState(pos);
    }

    static class MotherBlock extends BuddingAmethystBlock {
        final Mother definition;

        MotherBlock(Mother m) {
            super(BlockBehaviour.Properties.ofFullCopy(Blocks.BUDDING_AMETHYST).randomTicks().requiresCorrectToolForDrops());
            definition = m;
        }

        @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (random.nextInt(definition.chance()) != 0) return;
            Direction face = Direction.getRandom(random);
            var target = pos.relative(face);
            var old = loadedState(level, pos, target);
            if (old == null) return;
            Block grown;
            if (canClusterGrowAtState(old)) {
                var normal = matureBlock(definition.cluster());
                var selected = InfusionRecipe.select(level, pos, target, this, normal, random);
                if (selected == normal) selected = DepthGrowthRecipe.select(level, pos, this, normal, random);
                grown = selected == normal ? buds.get(definition.cluster()).getFirst().get()
                        : stageBlock((Mature) selected, 0);
            } else if (old.getBlock() instanceof Bud bud && old.getValue(AmethystClusterBlock.FACING) == face) {
                // An existing bud keeps its selected type, even if its other parent was removed.
                grown = bud.next();
            } else return;
            var result = grown.defaultBlockState().setValue(AmethystClusterBlock.FACING, face)
                    .setValue(AmethystClusterBlock.WATERLOGGED, old.getFluidState().getType() == Fluids.WATER);
            if (!result.canSurvive(level, target) || !level.setBlockAndUpdate(target, result)) return;
            if (definition.decayTo() != null && !(grown instanceof Bud) && random.nextInt(definition.decayChance()) == 0) {
                BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(definition.decayTo()))
                        .ifPresent(b -> level.setBlockAndUpdate(pos, b.defaultBlockState()));
            }
        }
    }
}
