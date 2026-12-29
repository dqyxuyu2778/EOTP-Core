package dev.eotp.core.dimension.end;

import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.SimpleTier;

public final class EndTools {
    private static Tier tier(String metal, Tier base, int uses, float speed, float damage, int enchanting) {
        var incorrect = metal.equals("aeternium") ? TagKey.create(Registries.BLOCK, ResourceLocation.parse("betterend:betterend/incorrect_for_aeternium_tool")) : base.getIncorrectBlocksForDrops();
        return new SimpleTier(incorrect,uses,speed,damage,enchanting,()->Ingredient.of(BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("betterend:betterend/basic/"+metal+"_ingot")).orElseThrow()));
    }
    private static Item.Properties properties(boolean fire) {
        return fire ? new Item.Properties().fireResistant() : new Item.Properties();
    }
    private static void hammer(String name,Tier tier,float damage,float speed,float knockback,boolean fire) {
        ForkContent.ITEMS.register("betterend/"+name+"_hammer",()->new EndHammerItem(tier,damage,speed,knockback,properties(fire)));
    }
    private static void set(String name,Tier tier,boolean fire){
        String id="betterend/"+name+"_";
        ForkContent.ITEMS.register(id+"pickaxe",()->new PickaxeItem(tier,properties(fire).attributes(PickaxeItem.createAttributes(tier,1,-2.8F))){
            @Override public float getDestroySpeed(ItemStack stack,BlockState state){
                float speed=super.getDestroySpeed(stack,state);
                return state.is(Blocks.END_STONE) && tier.getSpeed()>Tiers.IRON.getSpeed()?speed*3:speed;
            }
        });
        ForkContent.ITEMS.register(id+"axe",()->new AxeItem(tier,properties(fire).attributes(AxeItem.createAttributes(tier,fire?5:6,-3F))));
        ForkContent.ITEMS.register(id+"shovel",()->new ShovelItem(tier,properties(fire).attributes(ShovelItem.createAttributes(tier,1.5F,-3F))));
        ForkContent.ITEMS.register(id+"hoe",()->new HoeItem(tier,properties(fire).attributes(HoeItem.createAttributes(tier,-3,0))));
        ForkContent.ITEMS.register(id+"sword",()->new SwordItem(tier,properties(fire).attributes(SwordItem.createAttributes(tier,3,-2.4F))));
        hammer(name,tier,fire?6:5,fire?-3:-3.2F,.3F,fire);
    }
    public static void register(){
        set("thallasium",tier("thallasium",Tiers.IRON,320,7,1.5F,12),false);
        set("terminite",tier("terminite",Tiers.DIAMOND,1230,8.5F,3,14),false);
        set("aeternium",tier("aeternium",Tiers.NETHERITE,2196,10,4.5F,18),true);
        hammer("iron",Tiers.IRON,5,-3.2F,.2F,false);
        hammer("golden",Tiers.GOLD,4.5F,-3.4F,.3F,false);
        hammer("diamond",Tiers.DIAMOND,5.5F,-3.1F,.2F,false);
        hammer("netherite",Tiers.NETHERITE,5,-3F,.2F,true);
    }
}
