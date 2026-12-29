package dev.eotp.core.dimension.nether;

import dev.eotp.core.dimension.ForkContent;
import net.minecraft.world.food.Foods;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.neoforged.neoforge.registries.DeferredBlock;
import java.util.function.Supplier;

public final class CityFurnishings {
    static final DeferredBlock<BlockChestOfDrawers> DRAWERS = ForkContent.BLOCKS.register("betternether/chest_of_drawers",BlockChestOfDrawers::new);
    static final Supplier<BlockEntityType<BlockEntityChestOfDrawers>> ENTITY = ForkContent.ENTITIES.register("betternether/chest_of_drawers",
        () -> BlockEntityType.Builder.of(BlockEntityChestOfDrawers::new,DRAWERS.get()).build(null));
    static final DeferredBlock<BlockStalagnateBowl> BOWL = ForkContent.BLOCKS.register("betternether/stalagnate_bowl",()->new BlockStalagnateBowl(Blocks.CRIMSON_PLANKS));

    public static void register() {
        ForkContent.ITEMS.registerSimpleBlockItem(DRAWERS);
        for (var shape : FoodShape.values()) {
            String suffix = shape == FoodShape.NONE ? "" : "_" + shape.getSerializedName();
            ForkContent.ITEMS.register("betternether/stalagnate_bowl" + suffix,
                () -> new ItemBowlFood(switch(shape) { case NONE -> null; case WART -> Foods.COOKED_CHICKEN; case APPLE -> Foods.APPLE; case MUSHROOM -> Foods.MUSHROOM_STEW; }, shape));
        }
        medicine("agave_medicine",40,2);
        medicine("herbal_medicine",10,5);
        block("cincinnasite_frame", BlockCincinnasiteFrame::new);
        block("cincinnasite_bars", () -> new IronBarsBlock(NetherTempleBlocks.metal().noOcclusion()) {});
        block("cincinnasite_plate", () -> new PressurePlateBlock(BlockSetType.GOLD, NetherTempleBlocks.metal().noCollission()) {});
        for (String id : new String[]{"bone_reed_door","bone_cincinnasite_door"})
            block(id, () -> new DoorBlock(BlockSetType.CRIMSON, Block.Properties.ofFullCopy(Blocks.BONE_BLOCK).noOcclusion()) {});
    }
    private static void medicine(String name,int ticks,int amplifier) {
        ForkContent.ITEMS.register("betternether/"+name,()->new net.minecraft.world.item.Item(new net.minecraft.world.item.Item.Properties()
            .stacksTo(16).food(new net.minecraft.world.food.FoodProperties.Builder()
                .effect(()->new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION,ticks,amplifier),1)
                .usingConvertsTo(FoodShape.NONE.getItem()).build())));
    }
    private static void block(String id, Supplier<Block> supplier) {
        ForkContent.ITEMS.registerSimpleBlockItem(ForkContent.BLOCKS.register("betternether/" + id,supplier));
    }
}
