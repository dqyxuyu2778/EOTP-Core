package dev.eotp.core.compat.sourcelink;

import com.aetherteam.aether.data.resources.registries.AetherDataMaps;
import com.aetherteam.aether.item.AetherItems;
import com.hollingsworth.arsnouveau.common.block.VolcanicSourcelinkBlock;
import com.hollingsworth.arsnouveau.common.block.tile.VolcanicSourcelinkTile;
import com.hollingsworth.arsnouveau.common.capability.SourceStorage;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import dev.eotp.core.EOTPCore;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import java.util.function.Supplier;

public final class AmbrosiumSourcelink extends VolcanicSourcelinkBlock {
    private static final String ID = "ambrosium_sourcelink";
    public static final DeferredBlock<AmbrosiumSourcelink> BLOCK = EOTPCore.BLOCKS.register(ID, AmbrosiumSourcelink::new);
    private static final DeferredItem<BlockItem> ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(BLOCK);
    private static final Supplier<BlockEntityType<Tile>> TYPE = EOTPCore.ENTITIES.register(ID,
            () -> BlockEntityType.Builder.of(Tile::new, BLOCK.get()).build(null));

    public static void register(IEventBus bus) {
        bus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(
                CapabilityRegistry.SOURCE_CAPABILITY, TYPE.get(), (tile, side) -> tile.getSourceStorage()));
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(ITEM.get());
        });
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SourcelinkShapes.AMBROSIUM;
    }

    @Override public Tile newBlockEntity(BlockPos pos, BlockState state) { return new Tile(pos, state); }

    public static BlockEntityType<?> tileType() { return TYPE.get(); }

    public static final class Tile extends VolcanicSourcelinkTile {
        Tile(BlockPos pos, BlockState state) { super(pos, state); }

        @Override protected SourceStorage createDefaultStorage() {
            SourceStorage storage = super.createDefaultStorage();
            // Hold a full hellfire fuel block in one absorption. Keep native source export rates.
            storage.setMaxSource(100_000);
            return storage;
        }

        private static int burnTime(ItemStack item) {
            var entry = item.getItemHolder().getData(AetherDataMaps.ALTAR_FUEL);
            return entry == null ? 0 : entry.burnTime();
        }

        @Override public int getSourceValue(ItemStack item) {
            int amount = sourceFor(item);
            return amount <= getMaxSource() - getSource() ? amount : 0;
        }

        /** Shared by the live link and the currently displayed JEI fuel. */
        public static int sourceFor(ItemStack item) {
            int ticks = burnTime(item);
            if (ticks <= 0) return 0;
            var shard = AetherItems.AMBROSIUM_SHARD.get().getDefaultInstance();
            int referenceTicks = burnTime(shard);
            if (referenceTicks <= 0) return 0;
            // Use the volcanic link's integer yield for one shard as the calibration point.
            int referenceSource = shard.getBurnTime(RecipeType.SMELTING) / 12;
            long yield = (long) ticks * referenceSource / referenceTicks;
            return yield > 0 && yield <= Integer.MAX_VALUE ? (int) yield : 0;
        }

        // This link uses altar fuel. Volcanic environmental block conversions are independent of source transfer.
        @Override public void doRandomAction() {}
    }
}
