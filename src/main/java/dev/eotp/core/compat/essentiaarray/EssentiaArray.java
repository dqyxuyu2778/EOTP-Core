package dev.eotp.core.compat.essentiaarray;

import appeng.api.AECapabilities;
import cn.dancingsnow.neoecoae.multiblock.definition.MultiBlockDefinition;
import cn.dancingsnow.neoecoae.multiblock.calculator.NEClusterCalculator;
import cn.dancingsnow.neoecoae.multiblock.placement.PlannedBlock;
import com.google.gson.JsonParser;
import dev.eotp.core.EOTPCore;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

public final class EssentiaArray {
    public enum Part { CASING, CONTROLLER, ME_PORT, CAPACITOR, VENT, STABILIZER, DRIVE }
    public enum Tier {
        I(8,10,20,1012), II(64,16,31,2219);
        public final Map<Part,DeferredBlock<? extends ArrayBlock<?>>> blocks = new EnumMap<>(Part.class);
        private List<PlannedBlock> plan;
        public final int driveSlots, radius, height;
        private final int size;
        final BlockPos controller;
        final List<BlockPos> aperture;
        Tier(int driveSlots, int radius, int height, int size) {
            this.radius=radius;
            this.height=height;
            this.size=size;
            controller=new BlockPos(0,0,2*radius);
            // The spherical throat is rotationally symmetric about the vertical axis.
            // Only this cavity has to be clear. Gaps in the exterior are usable space.
            int clear=radius==10 ? 6 : 10;
            var air=new ArrayList<BlockPos>();
            for(int y=-1;y<=height-2;y++) for(int x=-clear;x<=clear;x++) for(int z=-clear;z<=clear;z++) {
                double dy=y+1.5-height*.5;
                if(x*x+z*z+dy*dy<=clear*clear) air.add(new BlockPos(x,y,z));
            }
            aperture=List.copyOf(air);
            this.driveSlots = driveSlots;
        }
        public BlockState state(Part part){return blocks.get(part).get().defaultBlockState();}
        public synchronized List<PlannedBlock> plan(){
            if(plan!=null)return plan;
            var builder=MultiBlockDefinition.builder(blocks.get(Part.CONTROLLER)).expandMin(1).expandMax(1);
            try(var reader=new InputStreamReader(Objects.requireNonNull(EssentiaArray.class.getResourceAsStream(
                    "/data/eotp_core/essentia_array/layout_"+name().toLowerCase(Locale.ROOT)+".json")),StandardCharsets.UTF_8)){
                for(var value:JsonParser.parseReader(reader).getAsJsonArray()){
                    var row=value.getAsJsonArray();
                    var part=Part.valueOf(row.get(3).getAsString().toUpperCase(Locale.ROOT));
                    builder.setBlock(new BlockPos(row.get(0).getAsInt(),row.get(1).getAsInt(),row.get(2).getAsInt()),
                            state(part).setValue(ArrayBlock.SKIN,row.get(4).getAsInt()));
                }
            }catch(java.io.IOException e){throw new IllegalStateException(e);}
            // JEI uses the Core category, so keep this definition out of ECO's global recipe list.
            var list=builder.create(definition -> {}).requirements(1);
            if(list.size()!=size) throw new IllegalStateException("Invalid nexus layout "+name());
            return plan=List.copyOf(list);
        }
    }
    public static Supplier<BlockEntityType<ArrayPort>> PORT;
    static Supplier<BlockEntityType<ArrayDrive>> DRIVE;
    static Supplier<BlockEntityType<ArrayCapacitor>> CAPACITOR;
    public static void register(IEventBus bus){
        NexusMenu.register(bus);
        ArrayDriveMenu.register();
        for (Tier tier : Tier.values()) {
            String suffix = tier.name().toLowerCase(Locale.ROOT);
            var oldMatrix = EOTPCore.id("essentia_array_matrix_" + suffix);
            var drive = EOTPCore.id("essentia_array_drive_" + suffix);
            EOTPCore.BLOCKS.addAlias(oldMatrix, drive);
            EOTPCore.ITEMS.addAlias(oldMatrix, drive);
        }
        EOTPCore.ENTITIES.addAlias(EOTPCore.id("essentia_array_matrix"), EOTPCore.id("arcane_array_drive"));
        RiftCells.register();
        for (var part : Part.values()) {
            if (part == Part.ME_PORT) {
                PORT = registerPart(part, "essentia_array_port", ArrayPort.class, ArrayPort::new,
                        (level,pos,state,port) -> port.tickServer());
            } else if (part == Part.CAPACITOR) {
                CAPACITOR = registerPart(part, "essentia_array_capacitor", ArrayCapacitor.class, ArrayCapacitor::new, null);
            } else if (part == Part.DRIVE) {
                DRIVE = registerPart(part, "arcane_array_drive", ArrayDrive.class, ArrayDrive::new, null);
            } else {
                registerPart(part, "essentia_array_" + part.name().toLowerCase(Locale.ROOT),
                        ArrayMember.StructurePart.class, (pos,state) -> new ArrayMember.StructurePart(
                                ((ArrayBlock<?>)state.getBlock()).getBlockEntityType(),pos,state), null);
            }
        }
        bus.addListener((RegisterCapabilitiesEvent e) -> e.registerBlockEntity(
                net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK, CAPACITOR.get(), (unit,side) -> unit));
        bus.addListener((RegisterCapabilitiesEvent e) -> e.registerBlockEntity(
                AECapabilities.IN_WORLD_GRID_NODE_HOST, PORT.get(), (port,side) -> port));
    }

    private static <T extends ArrayMember<T>> Supplier<BlockEntityType<T>> registerPart(
            Part part, String entityId, Class<T> entityClass, BlockEntityType.BlockEntitySupplier<T> factory,
            net.minecraft.world.level.block.entity.BlockEntityTicker<T> serverTicker) {
        var blocks = new ArrayList<DeferredBlock<ArrayBlock<T>>>();
        for (var tier : Tier.values()) {
            String id = "essentia_array_" + part.name().toLowerCase(Locale.ROOT) + "_" + tier.name().toLowerCase(Locale.ROOT);
            var block = EOTPCore.BLOCKS.register(id, () -> new ArrayBlock<T>(tier,part));
            blocks.add(block);
            tier.blocks.put(part,block);
            EOTPCore.ITEMS.register(id, () -> new appeng.block.AEBaseBlockItem(block.get(),
                    new Item.Properties().stacksTo(part == Part.ME_PORT || part == Part.DRIVE ? 1 : 64)));
        }
        return EOTPCore.ENTITIES.register(entityId, () -> {
            var type = BlockEntityType.Builder.of(factory,blocks.stream().map(Supplier::get).toArray(Block[]::new)).build(null);
            blocks.forEach(holder -> holder.get().setBlockEntity(entityClass,type,null,serverTicker));
            return type;
        });
    }
    static boolean matchesSlot(BlockState actual, BlockState expected) {
        if (actual.is(expected.getBlock())) return true;
        if (!(actual.getBlock() instanceof ArrayBlock<?> drive) || drive.part != Part.DRIVE) return false;
        if (!(expected.getBlock() instanceof ArrayBlock<?> slot) || slot.tier != drive.tier) return false;
        return slot.part != Part.CONTROLLER && slot.part != Part.ME_PORT;
    }
    static boolean matches(Level level,BlockPos port,Tier tier,Rotation rotation){
        var front=rotation.rotate(Direction.SOUTH);
        var controller=port.offset(tier.controller.rotate(rotation));
        if(!level.isLoaded(controller)||!level.getBlockState(controller).is(tier.blocks.get(Part.CONTROLLER).get()) || level.getBlockState(controller).getValue(ArrayBlock.FACING)!=front)
            return false;
        for(var part:tier.plan()){
            var pos=port.offset(part.relativePos().rotate(rotation));
            if(!level.isLoaded(pos)||!NEClusterCalculator.validateBlock(level,pos,state->matchesSlot(state,part.targetState())))return false;
            if (!(level.getBlockEntity(pos) instanceof ArrayMember<?> member) || member.isRemoved()) return false;
            if (member.getCluster()!=null && !member.getCluster().port.equals(port)) return false;
        }
        var center=port.offset(new BlockPos(0,0,tier.radius).rotate(rotation));
        var cursor=new BlockPos.MutableBlockPos();
        for(var offset:tier.aperture){
            cursor.setWithOffset(center,offset);
            if(!level.isLoaded(cursor)||!level.getBlockState(cursor).isAir())return false;
        }
        return true;
    }
}
