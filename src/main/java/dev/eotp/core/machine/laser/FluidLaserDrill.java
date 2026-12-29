package dev.eotp.core.machine.laser;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import dev.eotp.core.EOTPCore;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.registries.*;

public final class FluidLaserDrill extends WallBlock implements EntityBlock, BlockUIMenuType.BlockUI {
    public static final DeferredBlock<FluidLaserDrill> PILLAR = EOTPCore.BLOCKS.register("knightmetal_pillar",
            () -> new FluidLaserDrill(Properties.ofFullCopy(Blocks.POLISHED_DEEPSLATE_WALL)
                    .strength(5, 6).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> PILLAR_ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(PILLAR);
    static final Supplier<BlockEntityType<DrillEntity>> ENTITY = EOTPCore.ENTITIES.register("knightmetal_pillar",
            () -> BlockEntityType.Builder.of(DrillEntity::new, PILLAR.get()).build(null));

    static final DeferredBlock<DrillPart> PART=EOTPCore.BLOCKS.register("fluid_laser_drill_part",
            ()->new DrillPart(Properties.of().strength(5,6).requiresCorrectToolForDrops().noOcclusion().dynamicShape()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    static final Supplier<BlockEntityType<DrillPart.Member>> MEMBER=EOTPCore.ENTITIES.register("fluid_laser_drill_part",
            ()->BlockEntityType.Builder.of(DrillPart.Member::new,PART.get()).build(null));

    private FluidLaserDrill(Properties properties) { super(properties); }
    public static Component title() { return Component.translatable("jei.eotp_core.fluid_laser_drill"); }
    public static void register(IEventBus bus) {
        LaserDrillRecipe.register(bus);
        bus.addListener((RegisterCapabilitiesEvent event)->{
            event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK,ENTITY.get(),(drill,side)->drill.isBound()?drill.battery:null);
            event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,MEMBER.get(),(member,side)->member.reservoir);
            event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK,MEMBER.get(),(member,side)->{
                var drill=member.owner();
                return drill!=null && drill.isBound()?drill.battery:null;
            });
        });
    }
    @Override protected void onRemove(BlockState old,Level level,BlockPos pos,BlockState next,boolean piston){
        if(!old.is(next.getBlock()) && level instanceof net.minecraft.server.level.ServerLevel world
                && level.getBlockEntity(pos) instanceof DrillEntity drill)drill.disassemble(world,pos);
        super.onRemove(old,level,pos,next,piston);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new DrillEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide && type == ENTITY.get()
                ? (world,pos,block,entity) -> ((DrillEntity)entity).work((net.minecraft.server.level.ServerLevel)world,pos)
                : null;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit) {
        var owner = LaserDrillStructure.owner(world,pos);
        if (owner == null) return super.useWithoutItem(state,world,pos,player,hit);
        if (player instanceof ServerPlayer server) BlockUIMenuType.openUI(server,owner.getBlockPos());
        return InteractionResult.sidedSuccess(world.isClientSide);
    }
    @Override public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) { return DrillUI.open(holder); }
}
