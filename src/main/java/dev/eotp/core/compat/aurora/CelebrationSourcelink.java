package dev.eotp.core.compat.aurora;

import com.hollingsworth.arsnouveau.common.block.VitalicSourcelinkBlock;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.sourcelink.SourcelinkShapes;
import dev.eotp.core.integration.resonance.SourceResonance;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import velrondevs.botania.api.BotaniaCapabilities;
import velrondevs.botania.api.internal.ManaBurst;
import velrondevs.botania.api.mana.ManaReceiver;
import velrondevs.botania.api.mana.ManaTrigger;
import velrondevs.botania.common.item.lens.LensItem;
import velrondevs.botania.registry.BotaniaItems;

/** A directional Botania burst target with an Ars special-source output. */
public final class CelebrationSourcelink extends VitalicSourcelinkBlock {
    public static final String ID = "celebration_sourcelink";
    public static final DeferredBlock<CelebrationSourcelink> BLOCK =
            EOTPCore.BLOCKS.register(ID, CelebrationSourcelink::new);
    private static final DeferredItem<BlockItem> ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(BLOCK);
    private static final Supplier<BlockEntityType<Tile>> TYPE = EOTPCore.ENTITIES.register(ID,
            () -> BlockEntityType.Builder.of(Tile::new, BLOCK.get()).build(null));

    static void register(IEventBus bus) {
        bus.addListener((RegisterCapabilitiesEvent event) -> {
            var type = TYPE.get();
            event.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY, type, (tile, side) -> tile.getSourceStorage());
            // Normal spreaders need a receiver to aim. Only the trigger sees the actual lens and burst.
            event.registerBlockEntity(BotaniaCapabilities.MANA_RECEIVER, type, (tile, side) -> tile);
            event.registerBlockEntity(BotaniaCapabilities.MANA_TRIGGER, type, (tile, context) -> tile);
        });
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(ITEM.get());
        });
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SourcelinkShapes.CELEBRATION;
    }

    @Override public Tile newBlockEntity(BlockPos pos, BlockState state) {
        return new Tile(pos, state);
    }

    public static final class Tile extends AuroraLink.Tile implements ManaReceiver, ManaTrigger {
        Tile(BlockPos pos, BlockState state) {
            super(TYPE.get(), pos, state, SpecialSource.CELEBRATION);
        }

        private AuroraTank tank() { return (AuroraTank) getSourceStorage(); }

        @Override public Level getManaReceiverLevel() { return level; }
        @Override public BlockPos getManaReceiverPos() { return worldPosition; }
        @Override public int getCurrentMana() { return 0; }
        @Override public boolean canReceiveManaFromBursts() { return true; }
        @Override public boolean isFull() {
            return isRemoved() || isDisabled || !CelebrationPulse.hasRoom(tank());
        }
        @Override public void receiveMana(int amount) {
            // Unlabelled mana (sparks, pools, API calls) can never be converted into source.
        }

        @Override public void onBurstCollision(ManaBurst burst) {
            if (!(level instanceof ServerLevel) || isRemoved() || isDisabled) return;
            ItemStack lens = CelebrationPulse.accept(burst, worldPosition, tank(), BotaniaItems.lensFirework);
            if (lens.isEmpty()) return;
            setChanged();
            SourceResonance.produced(this);

            // CelebratoryLens suppresses fireworks at ManaReceivers. Replay only that specific
            // lens with its native colour and owner. Botania handles the other lens and disposal.
            var entity = burst.entity();
            var face = Direction.getNearest(-entity.getDeltaMovement().x, -entity.getDeltaMovement().y,
                    -entity.getDeltaMovement().z);
            var hit = new BlockHitResult(entity.position(), face, worldPosition, false);
            LensItem.getLens(lens).collideBurst(burst, hit, false, true, lens);
        }

        @Override public void tick() {
            if (level instanceof ServerLevel server && !isDisabled && server.getGameTime() % 100 == 0
                    && tank().specialAmount() > 0) {
                sendToNearest(server, tank());
            }
        }
    }
}
