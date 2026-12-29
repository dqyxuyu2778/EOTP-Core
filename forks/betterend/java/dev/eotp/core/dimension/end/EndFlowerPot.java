package dev.eotp.core.dimension.end;
import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import com.google.common.collect.Lists;
import java.util.*;
public final class EndFlowerPot extends Block {
    static final IntegerProperty PLANT_ID=IntegerProperty.create("plant_id",0,46);
    static final IntegerProperty SOIL_ID=IntegerProperty.create("soil_id",0,12);
    static final IntegerProperty POT_LIGHT=IntegerProperty.create("pot_light",0,3);
    private static final VoxelShape SHAPE_EMPTY,SHAPE_FULL;
    private static Block[] plants,soils;
    private static final String[] DEFAULT_PLANT_IDS = new String[]{
            "twisted_umbrella_moss",
            "dragon_tree_sapling",
            "bolux_mushroom",
            "small_amaranita_mushroom",
            "crystal_grass",
            "creeping_moss",
            "pythadendron_sapling",
            "salteago",
            "murkweed",
            "chorus_grass",
            "tenanea_sapling",
            "lucernia_leaves",
            "neon_cactus",
            "amber_grass",
            "umbrella_moss",
            "flammalix",
            "lucernia_sapling",
            "lutebus",
            "small_jellyshroom",
            "blossom_berry_seed",
            "jungle_grass",
            "tenanea_leaves",
            "shadow_plant",
            "cave_grass",
            "aeridium",
            "dragon_tree_leaves",
            "blooming_cooksonia",
            "helix_tree_sapling",
            "mossy_glowshroom_sapling",
            "shadow_berry",
            "fracturn",
            "inflexia",
            "lacugrove_sapling",
            "vaiolush_fern",
            "orango",
            "end_lotus_flower",
            "chorus_mushroom_seed",
            "needlegrass",
            "amber_root_seed",
            "clawfern",
            "globulagus",
            "pythadendron_leaves",
            "bushy_grass",
            "lamellarium",
            "umbrella_tree_sapling",
            "lacugrove_leaves"
    };
    private static final String[] DEFAULT_SOIL_IDS = new String[]{
            "end_mycelium",
            "chorus_nylium",
            "shadow_grass",
            "sangnum",
            "pink_moss",
            "amber_moss",
            "jungle_moss",
            "rutiscus",
            "pallidium_full",
            "crystal_moss",
            "cave_moss",
            "end_moss"
    };

    public EndFlowerPot(Block source) {
        super(BlockBehaviour.Properties.ofFullCopy(source).noOcclusion().lightLevel(state -> state.getValue(POT_LIGHT) * 5));
        this.registerDefaultState(
                this.defaultBlockState()
                    .setValue(PLANT_ID, 0)
                    .setValue(SOIL_ID, 0)
                    .setValue(POT_LIGHT, 0)
        );
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PLANT_ID, SOIL_ID, POT_LIGHT);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, Builder builder) {
        ensureInit();
        List<ItemStack> drop = Lists.newArrayList(new ItemStack(this));
        int soilID = state.getValue(SOIL_ID);
        int plantID = state.getValue(PLANT_ID);
        if (soilID > 0 && soilID <= soils.length && soils[soilID - 1] != null) {
            drop.add(new ItemStack(soils[soilID - 1]));
        }
        if (plantID > 0 && plantID <= plants.length && plants[plantID - 1] != null) {
            drop.add(new ItemStack(plants[plantID - 1]));
        }
        return drop;
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(
            BlockState state,
            Direction facing,
            BlockState neighborState,
            LevelAccessor world,
            BlockPos pos,
            BlockPos neighborPos
    ) {
        ensureInit();
        int plantID = state.getValue(PLANT_ID);
        if (plantID < 1 || plantID > plants.length || plants[plantID - 1] == null) {
            return state.getValue(POT_LIGHT) > 0 ? state.setValue(POT_LIGHT, 0) : state;
        }
        int light = plants[plantID - 1].defaultBlockState().getLightEmission() / 5;
        if (state.getValue(POT_LIGHT) != light) {
            state = state.setValue(POT_LIGHT, light);
        }
        return state;
    }

    private static Block[] resolve(String[] names){
        return Arrays.stream(names).map(name -> {
            for(String prefix:List.of("betterend/", "betterend/basic/")){
                var candidate=BuiltInRegistries.BLOCK.getOptional(ForkContent.id(prefix+name));
                if(candidate.isPresent())return candidate.get();
            }
            return null;
        }).toArray(Block[]::new);
    }
    private static synchronized void ensureInit(){if(plants==null){plants=resolve(DEFAULT_PLANT_IDS);soils=resolve(DEFAULT_SOIL_IDS);}}
    public static void register(){
        for(String name:List.of("endstone","flavolite","violecite","umbralith","sulphuric_rock","azure_jadestone","sandy_jadestone","virid_jadestone")){
            var block=ForkContent.BLOCKS.register("betterend/"+name+"_flower_pot",()->new EndFlowerPot(Blocks.END_STONE));
            ForkContent.ITEMS.registerSimpleBlockItem(block);
        }
    }
    private static boolean canPlant(int index,Block soil){
        String tag = switch(DEFAULT_PLANT_IDS[index]){
            case "twisted_umbrella_moss","umbrella_moss" -> "betterend:betterend/survives_on/jungle_moss_or_mycelium";
            case "dragon_tree_sapling","murkweed","shadow_berry","needlegrass" -> "betterend:betterend/survives_on/shadow_grass";
            case "bolux_mushroom","lucernia_sapling" -> "betterend:betterend/survives_on/rutiscus";
            case "small_amaranita_mushroom" -> "betterend:betterend/survives_on/end_bone";
            case "creeping_moss","mossy_glowshroom_sapling" -> "betterend:betterend/survives_on/moss_or_mycelium";
            case "pythadendron_sapling","chorus_grass","chorus_mushroom_seed" -> "betterend:betterend/survives_on/chorus_nylium";
            case "tenanea_sapling","blossom_berry_seed" -> "betterend:betterend/survives_on/pink_moss";
            case "flammalix" -> "betterend:betterend/survives_on/pallidium";
            case "helix_tree_sapling","amber_root_seed" -> "betterend:betterend/survives_on/amber_moss";
            case "lacugrove_sapling" -> "betterend:betterend/survives_on/moss_or_dust";
            case "umbrella_tree_sapling" -> "betterend:betterend/survives_on/jungle_moss";
            default -> null;
        };
        return tag==null || soil.defaultBlockState().is(TagKey.create(Registries.BLOCK,ResourceLocation.parse(tag)));
    }

    @Override
    public ItemInteractionResult useItemOn(
            ItemStack itemStack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit
    ) {
        if (level.isClientSide) {
            return ItemInteractionResult.CONSUME;
        }
        ensureInit();
        int soilID = state.getValue(SOIL_ID);
        if (soilID == 0 || soilID > soils.length || soils[soilID - 1] == null) {
            if (!(itemStack.getItem() instanceof BlockItem)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            Block block = ((BlockItem) itemStack.getItem()).getBlock();
            for (int i = 0; i < soils.length; i++) {
                if (block == soils[i]) {
                    level.setBlockAndUpdate(pos, state.setValue(SOIL_ID, i + 1));
                    if (!player.isCreative()) itemStack.shrink(1);
                    return ItemInteractionResult.SUCCESS;
                }
            }
            return ItemInteractionResult.FAIL;
        }
        int plantID = state.getValue(PLANT_ID);
        if (itemStack.isEmpty()) {
            if (plantID > 0 && plantID <= plants.length && plants[plantID - 1] != null) {
                level.setBlockAndUpdate(pos, state.setValue(PLANT_ID, 0).setValue(POT_LIGHT, 0));
                player.addItem(new ItemStack(plants[plantID - 1]));
                return ItemInteractionResult.SUCCESS;
            }
            if (soilID > 0 && soilID <= soils.length && soils[soilID - 1] != null) {
                level.setBlockAndUpdate(pos, state.setValue(SOIL_ID, 0));
                player.addItem(new ItemStack(soils[soilID - 1]));
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(itemStack.getItem() instanceof BlockItem item)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        for (int i = 0; i < plants.length; i++) {
            if (item.getBlock() == plants[i] && canPlant(i,soils[soilID - 1])) {
                int light = plants[i].defaultBlockState().getLightEmission() / 5;
                level.setBlockAndUpdate(pos, state.setValue(PLANT_ID, i + 1).setValue(POT_LIGHT, light));
                if (!player.isCreative()) itemStack.shrink(1);
                return ItemInteractionResult.SUCCESS;
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        if (state.getValue(PLANT_ID) > 0) {
            return SHAPE_FULL;
        }
        return SHAPE_EMPTY;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return SHAPE_EMPTY;
    }

    static {
        SHAPE_EMPTY = Shapes.or(Block.box(4, 1, 4, 12, 8, 12), Block.box(5, 0, 5, 11, 1, 11));
        SHAPE_FULL = Shapes.or(SHAPE_EMPTY, Block.box(3, 8, 3, 13, 16, 13));
    }
}
