package dev.eotp.core.fluid;

import com.google.gson.JsonParser;
import dev.eotp.core.EOTPCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.registries.*;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Only missing fluids selected by the pack audit are registered. */
public final class CoreFluids {
    private static final DeferredRegister<FluidType> TYPES=DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES,EOTPCore.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS=DeferredRegister.create(Registries.FLUID,EOTPCore.MOD_ID);
    public static final List<Entry> ENTRIES=new ArrayList<>();
    public static void register(IEventBus bus){
        try(var stream=Objects.requireNonNull(CoreFluids.class.getResourceAsStream("/eotp_fluids.json"));var reader=new InputStreamReader(stream,StandardCharsets.UTF_8)){
            for(var element:JsonParser.parseReader(reader).getAsJsonArray()){
                var data=element.getAsJsonObject();ENTRIES.add(new Entry(data.get("id").getAsString(),data.get("kind").getAsString().equals("metal"),data.get("color").getAsInt(),data.get("sourceItem").getAsString()));
            }
        }catch(Exception e){throw new IllegalStateException("Cannot read audited EOTP fluid definitions",e);}
        TYPES.register(bus);FLUIDS.register(bus);
    }
    public static final class Entry {
        public final String id;
        public final boolean metal;
        public int color;
        public final String sourceItem;
        public final DeferredHolder<FluidType,FluidType> type;
        public final DeferredHolder<Fluid,BaseFlowingFluid.Source> source;
        public final DeferredHolder<Fluid,BaseFlowingFluid.Flowing> flowing;
        public final DeferredBlock<LiquidBlock> block;
        public final DeferredItem<BucketItem> bucket;
        private Entry(String id,boolean metal,int color,String sourceItem){
            this.sourceItem=sourceItem;this.id=id;this.metal=metal;this.color=0xFF000000|color;
            type=TYPES.register(id,()->new FluidType(FluidType.Properties.create().descriptionId("fluid.eotp_core."+id)
                .density(metal?3000:1000).viscosity(metal?6000:1000).temperature(metal?1500:300).lightLevel(metal?10:0)
                .canConvertToSource(false).canHydrate(false).canExtinguish(!metal).canSwim(!metal).canDrown(!metal)
                .sound(SoundActions.BUCKET_FILL,metal?SoundEvents.BUCKET_FILL_LAVA:SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY,metal?SoundEvents.BUCKET_EMPTY_LAVA:SoundEvents.BUCKET_EMPTY)){});
            source=FLUIDS.register(id,()->new BaseFlowingFluid.Source(properties()));
            flowing=FLUIDS.register("flowing_"+id,()->new BaseFlowingFluid.Flowing(properties()));
            block=EOTPCore.BLOCKS.register(id,()->new LiquidBlock(source.get(),BlockBehaviour.Properties.ofFullCopy(metal?Blocks.LAVA:Blocks.WATER).noLootTable()));
            bucket=metal?EOTPCore.ITEMS.register(id+"_bucket",()->new BucketItem(source.get(),new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET).fireResistant())):null;
        }
        private BaseFlowingFluid.Properties properties(){var p=new BaseFlowingFluid.Properties(type,source,flowing);if(bucket!=null)p.bucket(bucket);return p.block(block).slopeFindDistance(metal?2:4).levelDecreasePerBlock(metal?2:1).tickRate(metal?30:5).explosionResistance(100);}
    }
}
