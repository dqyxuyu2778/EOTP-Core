package dev.eotp.core.dimension.machine;

import com.mojang.serialization.MapCodec;
import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Common furnace logic adapted from BetterNether BlockNetherFurnace and BlockEntityFurnace. */
public final class PortFurnace extends AbstractFurnaceBlock {
    private static final MapCodec<PortFurnace> CODEC = simpleCodec(PortFurnace::new);
    private static final List<DeferredBlock<PortFurnace>> VARIANTS = new ArrayList<>();
    private static final Supplier<BlockEntityType<Entity>> TYPE = ForkContent.ENTITIES.register("dimension_furnace",
        () -> BlockEntityType.Builder.of(Entity::new, VARIANTS.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));

    private static final DeferredBlock<PortFurnace> FORGE = ForkContent.BLOCKS.register("betternether/cincinnasite_forge", () ->
            new PortFurnace(Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops().lightLevel(state -> state.getValue(LIT) ? 13 : 0)));

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.FUNCTIONAL_BLOCKS)
                VARIANTS.forEach(block -> event.accept(block.get()));
        });
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) ->
            event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, TYPE.get(),
                (be, side) -> side == null ? new net.neoforged.neoforge.items.wrapper.InvWrapper(be)
                                          : new net.neoforged.neoforge.items.wrapper.SidedInvWrapper(be, side)));
        VARIANTS.add(FORGE);
        ForkContent.ITEMS.registerSimpleBlockItem(FORGE);
        for (String stone : List.of("azure_jadestone","end_stone","flavolite","sandy_jadestone",
                "sulphuric_rock","umbralith","violecite","virid_jadestone")) {
            variant("betterend/" + stone, Blocks.END_STONE);
        }
        variant("betternether/basalt", Blocks.BASALT);
        variant("betternether/blackstone", Blocks.BLACKSTONE);
        variant("betternether/netherrack", Blocks.NETHERRACK);
    }

    public static final int FORGE_SPEED = 2;
    public static Block forge() { return FORGE.get(); }
    public static List<Block> variants() { return VARIANTS.stream().<Block>map(DeferredBlock::get).toList(); }

    private static void variant(String name, Block stone) {
        var block = ForkContent.BLOCKS.register(name + "_furnace", () -> new PortFurnace(Properties.ofFullCopy(stone)
                .requiresCorrectToolForDrops().lightLevel(state -> state.getValue(LIT) ? 13 : 0)));
        VARIANTS.add(block);
        ForkContent.ITEMS.registerSimpleBlockItem(block);
    }

    private PortFurnace(Properties properties) { super(properties); }
    @Override protected MapCodec<PortFurnace> codec() { return CODEC; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Entity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createFurnaceTicker(level, type, TYPE.get());
    }

    @Override protected void openContainer(Level level, BlockPos pos, Player player) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof Entity be
                && be.canOpen(player) && server.openMenu(be).isPresent()) player.awardStat(Stats.INTERACT_WITH_FURNACE);
    }

    @Override
    public void animateTick(BlockState state, Level world, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) {
            double d = (double) pos.getX() + 0.5D;
            double e = pos.getY();
            double f = (double) pos.getZ() + 0.5D;
            if (random.nextDouble() < 0.1D) {
                world.playLocalSound(d, e, f, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0F, 1.0F, false);
            }
            Direction direction = state.getValue(FACING);
            Direction.Axis axis = direction.getAxis();
            double h = random.nextDouble() * 0.6D - 0.3D;
            double i = axis == Direction.Axis.X ? (double) direction.getStepX() * 0.52D : h;
            double j = random.nextDouble() * 6.0D / 16.0D;
            double k = axis == Direction.Axis.Z ? (double) direction.getStepZ() * 0.52D : h;
            world.addParticle(ParticleTypes.SMOKE, d + i, e + j, f + k, 0.0D, 0.0D, 0.0D);
            world.addParticle(ParticleTypes.FLAME, d + i, e + j, f + k, 0.0D, 0.0D, 0.0D);
        }
    }

    public static final class Entity extends AbstractFurnaceBlockEntity {
        Entity(BlockPos pos, BlockState state) { super(TYPE.get(), pos, state, RecipeType.SMELTING); }
        public boolean isForge() {return getBlockState().is(FORGE.get());}
        @Override protected int getBurnDuration(ItemStack fuel) {
            int duration = super.getBurnDuration(fuel);
            return isForge() ? duration / FORGE_SPEED : duration;
        }
        @Override public void awardUsedRecipesAndPopExperience(ServerPlayer player) {
            if(isForge())dev.eotp.core.dimension.nether.NetherProgress.FORGE.get().trigger(player);
            super.awardUsedRecipesAndPopExperience(player);
        }
        float fraction(int index) { return (float)dataAccess.get(index) / Math.max(1, dataAccess.get(index + 1)); }
        @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
        @Override protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return new FurnaceMenus.Ordinary(id, inv, this, dataAccess);
        }
    }
}
