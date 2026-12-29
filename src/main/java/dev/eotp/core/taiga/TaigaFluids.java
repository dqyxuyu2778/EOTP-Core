package dev.eotp.core.taiga;

import com.google.gson.JsonArray;
import dev.eotp.core.EOTPCore;
import java.util.*;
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

/** Separate registry entries so existing Core fluids and machine behavior stay unchanged. */
public final class TaigaFluids {
    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, EOTPCore.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, EOTPCore.MOD_ID);
    public static final List<Entry> ENTRIES = new ArrayList<>();
    private TaigaFluids() {}
    public static void register(IEventBus bus, JsonArray definitions) {
        for (var element : definitions) {
            var data = element.getAsJsonObject();
            ENTRIES.add(new Entry(data.get("id").getAsString(), data.get("temperature").getAsInt(),
                data.get("viscosity").getAsInt(), data.get("light").getAsInt()));
        }
        TYPES.register(bus);
        FLUIDS.register(bus);
    }
    public static final class Entry {
        public final String material, id;
        public final DeferredHolder<FluidType, FluidType> type;
        public final DeferredHolder<Fluid, BaseFlowingFluid.Source> source;
        public final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flowing;
        public final DeferredBlock<LiquidBlock> block;
        public final DeferredItem<BucketItem> bucket;
        private Entry(String material, int temperature, int viscosity, int light) {
            this.material = material;
            this.id = "taiga_molten_" + material;
            type = TYPES.register(id, () -> new FluidType(FluidType.Properties.create()
                .descriptionId("fluid.eotp_core." + id).density(3000).viscosity(viscosity)
                .temperature(temperature).lightLevel(light).canConvertToSource(false)
                .canHydrate(false).canExtinguish(false).canSwim(false).canDrown(false)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)) {});
            source = FLUIDS.register(id, () -> new BaseFlowingFluid.Source(properties()));
            flowing = FLUIDS.register("flowing_" + id, () -> new BaseFlowingFluid.Flowing(properties()));
            block = EOTPCore.BLOCKS.register(id, () -> new LiquidBlock(source.get(),
                BlockBehaviour.Properties.ofFullCopy(Blocks.LAVA).noLootTable()));
            bucket = EOTPCore.ITEMS.register(id + "_bucket", () -> new BucketItem(source.get(),
                new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET).fireResistant()));
        }
        private BaseFlowingFluid.Properties properties() {
            return new BaseFlowingFluid.Properties(type, source, flowing).bucket(bucket).block(block)
                .slopeFindDistance(2).levelDecreasePerBlock(2).tickRate(30).explosionResistance(100);
        }
    }
}
