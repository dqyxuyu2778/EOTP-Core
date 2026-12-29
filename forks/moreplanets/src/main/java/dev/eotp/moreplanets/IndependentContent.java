package dev.eotp.moreplanets;

import com.st0x0ef.stellaris.common.data.planets.StellarisData;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

/**
 * Native adaptation of More Planets' DarkEnergyRecipeData, TileEntityDarkEnergyCore,
 * AlienDefenderBeacon and ItemSpaceWarperCore (SteveKunG, MIT). No GC power grid.
 */
public final class IndependentContent {
    private IndependentContent() {}
    private static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MorePlanets.MOD_ID);
    public static final DeferredBlock<Block> CORE = MorePlanets.BLOCKS.register("dark_energy_core", CoreBlock::new);
    public static final DeferredBlock<Block> BEACON = MorePlanets.BLOCKS.register("alien_defender_beacon", BeaconBlock::new);
    public static final Supplier<BlockEntityType<Core>> CORE_TYPE = TYPES.register("dark_energy_core",
            () -> BlockEntityType.Builder.of(Core::new, CORE.get()).build(null));
    public static final Supplier<BlockEntityType<Beacon>> BEACON_TYPE = TYPES.register("alien_defender_beacon",
            () -> BlockEntityType.Builder.of(Beacon::new, BEACON.get()).build(null));

    public static void register(IEventBus bus) {
        MorePlanets.CONTENT.put("dark_energy_core", CORE);
        MorePlanets.CONTENT.put("alien_defender_beacon", BEACON);
        MorePlanets.ITEMS.register("dark_energy_core", () -> new BlockItem(CORE.get(),new Item.Properties().rarity(Rarity.EPIC)) {
            @Override public void appendHoverText(ItemStack item, TooltipContext context, List<Component> lines, TooltipFlag flag) {
                super.appendHoverText(item,context,lines,flag);
                lines.add(Component.translatable("gui.moreplanets.core_guide"));
            }
        });
        MorePlanets.ITEMS.registerSimpleBlockItem(BEACON);
        MorePlanets.ITEMS.register("space_warper_core", WarpCore::new);
        TYPES.register(bus);
    }

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MorePlanets.MOD_ID,path);
    }

    /** JEI and the server consume the same two formulas. The timer applies to the whole input stack. */
    public record Transform(Item base, Item additive, int parts, Item result, int ticks) {
        public int duration(int count) { return ticks + (count > 1 ? count * 20 : 0); }
        private static Item material(String path) {
            return BuiltInRegistries.ITEM.getOptional(id(path)).orElseThrow();
        }
        private static final class Formulas {
            static final Item PART = material("alien_miner_part");
            static final List<Transform> ALL = List.of(
                    new Transform(Items.ENDER_PEARL, PART, 4, material("dark_energy_pearl"), 120),
                    new Transform(Items.IRON_INGOT, PART, 2, material("glowing_iron_ingot"), 80));
        }
        public static List<Transform> all() { return Formulas.ALL; }
    }

    public static final class CoreBlock extends SlimeBlock implements EntityBlock {
        private static final VoxelShape SHAPE = Block.box(0,0,0,16,9.956,16);
        CoreBlock() {
            super(BlockBehaviour.Properties.of().strength(0.5F,0).friction(0.8F).sound(PlanetSounds.CORE).noOcclusion());
        }
        @Override protected VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx) { return SHAPE; }
        @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new Core(pos,state); }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
            if (level.isClientSide || type != CORE_TYPE.get()) return null;
            return (world,pos,block,be) -> ((Core)be).tick((ServerLevel)world);
        }
    }

    public static final class Core extends BlockEntity {
        private final AABB intake;
        private int remaining;
        int remainingTicks() { return remaining; }
        private int count;
        private String output = "";
        public Core(BlockPos pos,BlockState state) {
            super(CORE_TYPE.get(),pos,state);
            intake = new AABB(pos).expandTowards(0,0.5,0);
        }
        private void tick(ServerLevel world) {
            if (remaining == 0 && (world.getGameTime()+worldPosition.asLong())%4 != 0) return;
            var drops = world.getEntitiesOfClass(ItemEntity.class,intake,e -> e.isAlive() && !e.getItem().isEmpty());
            if (drops.size() >= 2) {
                drops.sort(Comparator.comparingInt(Entity::getId));
                for (var formula : Transform.all()) {
                    for (var main : drops) {
                        if (!main.getItem().is(formula.base())) continue;
                        int quantity = main.getItem().getCount();
                        int needed = quantity * formula.parts();
                        int available = 0;
                        for (var e : drops) if (e.getItem().is(formula.additive())) available += e.getItem().getCount();
                        if (available < needed || quantity > formula.result().getDefaultMaxStackSize()) continue;
                        String product = BuiltInRegistries.ITEM.getKey(formula.result()).toString();
                        if (remaining <= 0 || quantity != count || !product.equals(output)) {
                            count = quantity;
                            output = product;
                            remaining = formula.duration(quantity);
                        }
                        if ((remaining & 3) == 0) {
                            world.sendParticles(ParticleTypes.SMOKE,main.getX(),main.getY()+0.25,main.getZ(),4,0.12,0.05,0.12,0.01);
                        }
                        if (--remaining == 0) {
                            // Both ingredients were checked in this server tick. Preserve excess and item components.
                            for (var e : drops) {
                                if (!e.getItem().is(formula.additive())) continue;
                                int used = Math.min(needed,e.getItem().getCount());
                                var rest = e.getItem().copyWithCount(e.getItem().getCount()-used);
                                if (rest.isEmpty()) e.discard(); else e.setItem(rest);
                                needed -= used;
                                if (needed == 0) break;
                            }
                            main.setItem(new ItemStack(formula.result(),quantity));
                            world.playSound(null,worldPosition,SoundEvents.ZOMBIE_INFECT,SoundSource.BLOCKS,0.25F,
                                    1+(world.random.nextFloat()-world.random.nextFloat())*0.2F);
                            world.sendParticles(ParticleTypes.LARGE_SMOKE,main.getX(),main.getY()+0.25,main.getZ(),24,0.18,0.1,0.18,0.02);
                            reset();
                        }
                        setChanged();
                        return;
                    }
                }
            }
            if (remaining > 0) { reset(); setChanged(); }
        }
        private void reset() { remaining = 0; count = 0; output = ""; }
        @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider provider) {
            super.saveAdditional(tag,provider);
            tag.putInt("ProduceTime",remaining);
            tag.putInt("InputCount",count);
            tag.putString("Product",output);
        }
        @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider provider) {
            super.loadAdditional(tag,provider);
            remaining = Math.max(0,tag.getInt("ProduceTime"));
            count = tag.getInt("InputCount");
            output = tag.getString("Product");
        }
    }

    public static final class BeaconBlock extends Block implements EntityBlock {
        private static final VoxelShape SHAPE = Block.box(0,0,0,16,2,16);
        BeaconBlock() { super(BlockBehaviour.Properties.of().strength(-1,1000000).noOcclusion()); }
        @Override protected VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx) { return SHAPE; }
        @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new Beacon(pos,state); }
        @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack) {
            if (!level.isClientSide && placer instanceof Player player && !player.isCreative()
                    && level.getBlockEntity(pos) instanceof Beacon beacon) {
                beacon.arm(level);
            }
        }
        @Override protected void tick(BlockState state,ServerLevel world,BlockPos pos,net.minecraft.util.RandomSource random) {
            if (world.getBlockEntity(pos) instanceof Beacon beacon && beacon.armed) {
                // Upstream placeholder, never armed by a ruin marker or a creative placement.
                var mob=EntityType.CREEPER.create(world);
                if (mob != null) {
                    mob.moveTo(pos.getX()+0.5,pos.getY()+0.5,pos.getZ()+0.5,0,0);
                    if (world.addFreshEntity(mob)) world.removeBlock(pos,false);
                }
            }
        }
    }

    public static final class Beacon extends BlockEntity {
        private boolean armed;
        public Beacon(BlockPos pos,BlockState state) { super(BEACON_TYPE.get(),pos,state); }
        void arm(Level world) {
            armed = true;
            setChanged();
            world.scheduleTick(worldPosition,getBlockState().getBlock(),1);
        }
        @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider provider) {
            super.saveAdditional(tag,provider);
            tag.putBoolean("CreativeSpawn",!armed);
        }
        @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider provider) {
            super.loadAdditional(tag,provider);
            armed = tag.contains("CreativeSpawn") && !tag.getBoolean("CreativeSpawn");
        }
    }

    /** Coordinate recording is independent of the GC warp pad. Never teleport on use. */
    private static final class WarpCore extends Item {
        WarpCore() { super(new Properties().stacksTo(1)); }
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
            var stack=player.getItemInHand(hand);
            if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
            if (level instanceof ServerLevel) {
                var dim=level.dimension().location();
                if (!level.dimension().equals(Level.OVERWORLD) && StellarisData.getPlanets().stream()
                        .noneMatch(p -> p.dimension().equals(dim) || p.orbit().filter(dim::equals).isPresent())) {
                    player.displayClientMessage(Component.translatable("gui.moreplanets.warp_denied"),true);
                    return InteractionResultHolder.fail(stack);
                }
                BlockPos pos=player.blockPosition();
                CustomData.update(DataComponents.CUSTOM_DATA,stack,t -> {
                    t.putString("DimensionID",dim.toString());
                    t.putInt("X",pos.getX()); t.putInt("Y",pos.getY()); t.putInt("Z",pos.getZ());
                    t.putFloat("Yaw",player.getYRot()); t.putFloat("Pitch",player.getXRot());
                });
                player.displayClientMessage(Component.translatable("gui.moreplanets.warp_saved"),true);
            }
            return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
        }
        @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flag) {
            var t=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
            if (t.contains("DimensionID")) {
                lines.add(Component.translatable("gui.moreplanets.warp_pos",t.getInt("X"),t.getInt("Y"),t.getInt("Z")));
                lines.add(Component.translatable("gui.moreplanets.warp_dimension",t.getString("DimensionID")));
            } else lines.add(Component.translatable("gui.moreplanets.warp_help"));
        }
    }
}
