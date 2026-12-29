package dev.eotp.core.compat.aurora;

import com.hollingsworth.arsnouveau.common.block.VitalicSourcelinkBlock;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.iafenvoy.iceandfire.api.DragonBreathReceiver;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.sourcelink.SourcelinkShapes;
import dev.eotp.core.integration.resonance.SourceResonance;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.*;

public final class DragonSourcelink extends VitalicSourcelinkBlock {
    public static final String ID="dragon_breath_sourcelink";
    private static final DeferredBlock<DragonSourcelink> BLOCK=EOTPCore.BLOCKS.register(ID,DragonSourcelink::new);
    private static final DeferredItem<BlockItem> ITEM=EOTPCore.ITEMS.registerSimpleBlockItem(BLOCK);
    private static final Supplier<BlockEntityType<Tile>> TYPE=EOTPCore.ENTITIES.register(ID,
            () -> BlockEntityType.Builder.of(Tile::new,BLOCK.get()).build(null));

    static void register(IEventBus bus) {
        bus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY,
                TYPE.get(),(tile,side) -> tile.getSourceStorage()));
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey()==CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(ITEM.get());
        });
    }
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SourcelinkShapes.DRAGON_BREATH;
    }

    @Override public Tile newBlockEntity(BlockPos pos,BlockState state) { return new Tile(pos,state); }

    /** One cooldown per link, shared by all dragon species and all samples of the same stream. */
    static final class Pulse {
        private long nextTick;
        int onContact(long tick, int space) {
            if (space <= 0 || tick < nextTick) return 0;
            nextTick = tick + 20;
            return Math.min(50, space);
        }
        void save(CompoundTag tag) {
            if (nextTick > 0) tag.putLong("NextBreathPulse", nextTick);
        }
        void load(CompoundTag tag) { nextTick = tag.getLong("NextBreathPulse"); }
    }

    /** Use the standard special source tank and transfer order. No passive production. */
    public static final class Tile extends AuroraLink.Tile implements DragonBreathReceiver {
        private final Pulse pulse = new Pulse();
        Tile(BlockPos pos,BlockState state) { super(TYPE.get(),pos,state,SpecialSource.DRAGON); }
        private AuroraTank tank() { return (AuroraTank)getSourceStorage(); }
        private boolean accepting() {
            return !isRemoved() && !isDisabled && level instanceof ServerLevel
                    && tank().receive(SpecialSource.DRAGON,1,true)==1;
        }
        @Override public boolean wantsBreath(DragonBaseEntity dragon) {
            return dragon.level()==level && accepting();
        }
        @Override public void onBreathContact(DragonBaseEntity dragon) {
            if (!wantsBreath(dragon)) return;
            AuroraTank tank = tank();
            int amount = pulse.onContact(level.getGameTime(), tank.physicalCapacity() - tank.specialAmount());
            if (amount > 0 && tank.receive(SpecialSource.DRAGON, amount, false) > 0) {
                setChanged();
                SourceResonance.produced(this);
            }
        }
        @Override public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            pulse.save(tag);
        }
        @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            pulse.load(tag);
        }
        @Override public void tick() {
            if (!(level instanceof ServerLevel server) || isDisabled) return;
            if (accepting()) DragonBreathReceiver.request(this);
            if (server.getGameTime()%100==0 && tank().specialAmount()>0) sendToNearest(server,tank());
        }
    }
}
