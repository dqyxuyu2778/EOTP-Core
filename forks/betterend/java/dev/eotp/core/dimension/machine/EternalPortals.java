package dev.eotp.core.dimension.machine;

import dev.eotp.core.dimension.ForkContent;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.registries.*;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import java.util.Set;
import java.util.function.Supplier;

public final class EternalPortals {
    public static final DeferredBlock<EndPortalBlock> PORTAL=ForkContent.BLOCKS.register("betterend/end_portal_block", EndPortalBlock::new);
    static final DeferredBlock<EternalPedestal> PEDESTAL=ForkContent.BLOCKS.register("betterend/eternal_pedestal", EternalPedestal::new);
    public static final Supplier<BlockEntityType<EternalPedestalEntity>> ENTITY=ForkContent.ENTITIES.register("betterend/eternal_pedestal",
        ()->BlockEntityType.Builder.of(EternalPedestalEntity::new,PEDESTAL.get()).build(null));
    private static final ForkContent.RegistryGroup<PoiType> POINTS=ForkContent.create(Registries.POINT_OF_INTEREST_TYPE);
    static final DeferredHolder<PoiType,PoiType> PORTAL_POI=POINTS.register("betterend/eternal_portal",()->new PoiType(Set.copyOf(PORTAL.get().getStateDefinition().getPossibleStates()),0,1));
    private static final ForkContent.RegistryGroup<net.minecraft.advancements.CriterionTrigger<?>> TRIGGERS=ForkContent.create(Registries.TRIGGER_TYPE);
    static final Supplier<PlayerTrigger> INFUSION=TRIGGERS.register("betterend/infusion_finished",PlayerTrigger::new);
    static final Supplier<PlayerTrigger> TRAVEL=TRIGGERS.register("betterend/portal_travel",PlayerTrigger::new);
    static final Supplier<PlayerTrigger> ACTIVATE=TRIGGERS.register("betterend/portal_on",PlayerTrigger::new);
    public static Block frame(){return BuiltInRegistries.BLOCK.getOptional(ForkContent.id("betterend/flavolite_runed_eternal")).orElseThrow();}
    public static void register(IEventBus bus){POINTS.register(bus);TRIGGERS.register(bus);
        ForkContent.ITEMS.register("betterend/umbrella_cluster_juice",()->new net.minecraft.world.item.Item(
            new net.minecraft.world.item.Item.Properties().stacksTo(1).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(5).saturationModifier(0.7f).usingConvertsTo(net.minecraft.world.item.Items.GLASS_BOTTLE).build())) {
            @Override public net.minecraft.world.item.UseAnim getUseAnimation(net.minecraft.world.item.ItemStack stack){return net.minecraft.world.item.UseAnim.DRINK;}
            @Override public net.minecraft.world.item.ItemStack finishUsingItem(net.minecraft.world.item.ItemStack stack,net.minecraft.world.level.Level level,net.minecraft.world.entity.LivingEntity user){
                var result=super.finishUsingItem(stack,level,user);
                if(!level.isClientSide)user.removeAllEffects();
                return result;
            }
        });
        ForkContent.ITEMS.registerSimpleBlockItem(PEDESTAL);}
}
