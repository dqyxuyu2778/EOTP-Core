package dev.eotp.core.compat.aurora;

import net.minecraft.server.level.ServerLevel;
import com.hollingsworth.arsnouveau.common.block.VitalicSourcelinkBlock;
import com.hollingsworth.arsnouveau.common.block.tile.SourcelinkTile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.chunk.LevelChunk;
import com.hollingsworth.arsnouveau.common.capability.SourceStorage;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.mojang.serialization.Codec;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.sourcelink.SourcelinkShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.*;
import java.util.function.Supplier;

public final class AuroraLink extends VitalicSourcelinkBlock {
    public static final ResourceLocation DIMENSION = ResourceLocation.fromNamespaceAndPath("theaurorian","the_aurorian");
    public static final String ID = "aurorian_sourcelink";
    public static final SourceProperty AURORA = new SourceProperty("eotp_aurora", false);
    public static final DeferredBlock<AuroraLink> BLOCK = EOTPCore.BLOCKS.register(ID, () -> new AuroraLink());
    public static final DeferredItem<BlockItem> ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(BLOCK);
    public static final Supplier<BlockEntityType<Tile>> TYPE = EOTPCore.ENTITIES.register(ID,
        () -> BlockEntityType.Builder.of(Tile::new,BLOCK.get()).build(null));
    private final SpecialSource kind;
    public AuroraLink() { this(SpecialSource.AURORIAN); }
    private AuroraLink(SpecialSource kind) { this.kind = kind; }
    public static final DeferredBlock<AuroraLink> DISTILLATION = EOTPCore.BLOCKS.register("distillation_sourcelink",
        () -> new AuroraLink(SpecialSource.STEAM));
    public static final DeferredItem<BlockItem> DISTILLATION_ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(DISTILLATION);
    public static final Supplier<BlockEntityType<Tile>> DISTILLATION_TYPE = EOTPCore.ENTITIES.register("distillation_sourcelink",
        () -> BlockEntityType.Builder.of((pos,state) -> new Tile(pos,state,SpecialSource.STEAM), DISTILLATION.get()).build(null));
    public static final DeferredBlock<AuroraLink> FERMENTATION = EOTPCore.BLOCKS.register("fermentation_sourcelink",
        () -> new AuroraLink(SpecialSource.FERMENTATION));
    public static final DeferredItem<BlockItem> FERMENTATION_ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(FERMENTATION);
    public static final Supplier<BlockEntityType<Tile>> FERMENTATION_TYPE = EOTPCore.ENTITIES.register("fermentation_sourcelink",
        () -> BlockEntityType.Builder.of((pos,state) -> new Tile(pos,state,SpecialSource.FERMENTATION), FERMENTATION.get()).build(null));
    public static final DeferredBlock<AuroraLink> RADIATION = EOTPCore.BLOCKS.register("radiation_sourcelink",
        () -> new AuroraLink(SpecialSource.RADIATION));
    public static final DeferredItem<BlockItem> RADIATION_ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(RADIATION);
    public static final Supplier<BlockEntityType<Tile>> RADIATION_TYPE = EOTPCore.ENTITIES.register("radiation_sourcelink",
        () -> BlockEntityType.Builder.of((pos,state) -> new Tile(pos,state,SpecialSource.RADIATION), RADIATION.get()).build(null));
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE,EOTPCore.MOD_ID);
    public static final Supplier<DataComponentType<Long>> AMOUNT = COMPONENTS.register("aurorian_source",
        () -> DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static final Supplier<DataComponentType<Long>> STEAM_AMOUNT = COMPONENTS.register("steam_source",
        () -> DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static final Supplier<DataComponentType<Long>> DRAGON_AMOUNT = COMPONENTS.register("dragon_breath_source",
        () -> DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static final Supplier<DataComponentType<Long>> BUBBLE_AMOUNT = COMPONENTS.register("bubble_source",
        () -> DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static final Supplier<DataComponentType<Long>> FERMENTATION_AMOUNT = COMPONENTS.register("fermentation_source",
        () -> DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static final Supplier<DataComponentType<Long>> CELEBRATION_AMOUNT = COMPONENTS.register("celebration_source",
        () -> DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static final Supplier<DataComponentType<Long>> RADIATION_AMOUNT = COMPONENTS.register("radiation_source",
        () -> DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static final Supplier<DataComponentType<Long>> CREEPONIA_AMOUNT = COMPONENTS.register("creeponia_source",
        () -> DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static void register(IEventBus bus) {
        SpecialSources.attach(bus);
        FluidImbuement.register(bus);
        SourceEnchanting.register(bus);
        BubbleSourcelink.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("botania")) CelebrationSourcelink.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("iceandfire")) {
            try {
                Class.forName("com.iafenvoy.iceandfire.api.DragonBreathReceiver",false,AuroraLink.class.getClassLoader());
        DragonSourcelink.register(bus);
            } catch (ClassNotFoundException absent) {
                // Original CE releases do not offer a directed breath receiver.
            }
        }
        COMPONENTS.register(bus);
        bus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY, TYPE.get(), (tile,side)->tile.getSourceStorage()));
        bus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY, DISTILLATION_TYPE.get(), (tile,side)->tile.getSourceStorage()));
        bus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY, FERMENTATION_TYPE.get(), (tile,side)->tile.getSourceStorage()));
        bus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY, RADIATION_TYPE.get(), (tile,side)->tile.getSourceStorage()));
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            CreativeSourceJars.addToTab(event);
            if (event.getTabKey()==CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                event.accept(ITEM.get());
                event.accept(DISTILLATION_ITEM.get());
                event.accept(FERMENTATION_ITEM.get());
                event.accept(RADIATION_ITEM.get());
            }
        });
    }
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (kind == SpecialSource.STEAM) return SourcelinkShapes.DISTILLATION;
        if (kind == SpecialSource.FERMENTATION) return SourcelinkShapes.FERMENTATION;
        if (kind == SpecialSource.RADIATION) return SourcelinkShapes.RADIATION;
        return SourcelinkShapes.AURORIAN;
    }

    @Override public Tile newBlockEntity(BlockPos pos,BlockState state) { return new Tile(pos,state,kind); }

    public static class Tile extends SourcelinkTile {
        private final SpecialSource kind;
        public Tile(BlockPos pos, BlockState state) { this(pos, state, SpecialSource.AURORIAN); }
        private Tile(BlockPos pos, BlockState state, SpecialSource kind) {
            this(kind == SpecialSource.STEAM ? DISTILLATION_TYPE.get()
                    : kind == SpecialSource.FERMENTATION ? FERMENTATION_TYPE.get()
                    : kind == SpecialSource.RADIATION ? RADIATION_TYPE.get() : TYPE.get(),pos,state,kind);
        }
        protected Tile(BlockEntityType<?> type,BlockPos pos,BlockState state,SpecialSource kind) {
            super(type,pos,state);
            this.kind = kind;
        }
        @Override protected SourceStorage createDefaultStorage() { return new AuroraTank(this,true); }
        @Override public boolean usesEventQueue() { return false; }
        @Override public void tick() {
            if (level==null || level.isClientSide || isDisabled) return;
            var tank=(AuroraTank)getSourceStorage();
            long now=level.getGameTime();
            if (NearbyProduction.due(now, tank.specialAmount(), tank.physicalCapacity())) {
                boolean active = kind == SpecialSource.STEAM ? DistillationTowers.runningNear((ServerLevel)level,worldPosition)
                        : kind == SpecialSource.RADIATION ? ChunkRadiation.active((ServerLevel)level,worldPosition)
                        : kind == SpecialSource.FERMENTATION ? FermentingBarrels.runningNear((ServerLevel)level,worldPosition)
                        : kind == SpecialSource.AURORIAN && level.dimension().location().equals(DIMENSION);
                int amount = kind == SpecialSource.AURORIAN ? 10
                        : kind == SpecialSource.RADIATION ? ChunkRadiation.YIELD : NearbyProduction.AMOUNT;
                if (active && tank.receive(kind, amount, false) > 0)
                    dev.eotp.core.integration.resonance.SourceResonance.produced(this);
            }
            if (now % 100 == 0 && tank.specialAmount() > 0) sendToNearest((ServerLevel) level, tank);
        }

        protected final void sendToNearest(ServerLevel world, AuroraTank tank) {
            int offered = tank.extract(kind, getTransferRate(), true);
            if (offered <= 0) return;

            // Same order and 5-block range as Ars SourceUtil.canGiveSource. It only returns
            // ordinary SourceJarTiles, so ask the native Ars capability about typed ports here.
            // An 11 x 11 footprint touches at most two chunks on each axis.
            var chunks = new LevelChunk[4];
            int checked = 0;
            for (var pos : BlockPos.withinManhattan(worldPosition, 5, 5, 5)) {
                if (world.isOutsideBuildHeight(pos) || pos.equals(worldPosition)) continue;
                int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
                int slot = (cx & 1) | ((cz & 1) << 1);
                if ((checked & (1 << slot)) == 0) {
                    checked |= 1 << slot;
                    if (world.hasChunk(cx, cz)) chunks[slot] = world.getChunkSource().getChunkNow(cx, cz);
                }
                var chunk = chunks[slot];
                if (chunk == null) continue;
                var state = chunk.getBlockState(pos);
                if (!state.hasBlockEntity()) continue;
                var be = chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
                if (be == null) continue;
                var cap = world.getCapability(CapabilityRegistry.SOURCE_CAPABILITY, pos, state, be, null);
                if (!(cap instanceof SpecialSourcePort target) || !target.acceptsExternalSpecial()) continue;
                int moved = target.receive(kind, offered, false);
                if (moved > 0) {
                    tank.extract(kind, moved, false);
                    kind.showTransfer(world, worldPosition, pos.immutable());
                    return;
                }
            }
        }
    }
}
