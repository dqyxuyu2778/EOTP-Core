package dev.eotp.core.dimension.nether;

import dev.eotp.core.dimension.ForkContent;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class NetherEquipment {
    private static final ForkContent.RegistryGroup<ArmorMaterial> ARMOR = ForkContent.create(Registries.ARMOR_MATERIAL);
    private static final String PREFIX = "betternether/";
    private static Ingredient repair(String set) {
        if (set.equals("cincinnasite_diamond")) return Ingredient.of(Items.DIAMOND);
        if (set.equals("flaming_ruby")) return Ingredient.of(Stream.of("gloomsculk_crystal","gloomsculk_geode_crystal")
                .flatMap(name -> BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("betternether:"+PREFIX+name)).stream())
                .map(ItemStack::new));
        String item = set.equals("cincinnasite") ? "cincinnasite_ingot" : "nether_ruby";
        return Ingredient.of(BuiltInRegistries.ITEM.getOptional(ForkContent.basic(PREFIX+item)).orElseThrow());
    }
    private static void tools(String set, Tiers vanilla, int uses, float speed, float bonus, int enchanting, float offset) {
        var tier = new SimpleTier(vanilla.getIncorrectBlocksForDrops(),uses,speed,bonus,enchanting,()->repair(set));
        boolean diamondUpgrade = set.equals("cincinnasite_diamond");
        String key = PREFIX+(diamondUpgrade?"cincinnasite":set)+"_";
        String suffix = diamondUpgrade?"_diamond":"";
        boolean iron = vanilla==Tiers.IRON;
        if (!set.equals("flaming_ruby")) {
            optionalTool(key+"hammer"+suffix, tier, iron?4:5, -2F, "draylar.magna.item.HammerItem", "vanilla-hammers", "vanilla_hammers");
            optionalTool(key+"excavator"+suffix, tier, iron?4:5, iron?-1.6F:-2F, "draylar.magna.item.ExcavatorItem", "vanillaexcavators", "vanilla_excavators");
        }
        int hoeDamage = iron?-2:vanilla==Tiers.DIAMOND?-3:-4;
        ForkContent.ITEMS.register(key+"pickaxe"+suffix,()->new PickaxeItem(tier,properties().attributes(DiggerItem.createAttributes(tier,1,-2.8F+offset))));
        ForkContent.ITEMS.register(key+"sword"+suffix,()->new SwordItem(tier,properties().attributes(SwordItem.createAttributes(tier,3,-2.4F+offset))));
        ForkContent.ITEMS.register(key+"shovel"+suffix,()->new ShovelItem(tier,properties().attributes(DiggerItem.createAttributes(tier,1.5F,-3F+offset))));
        ForkContent.ITEMS.register(key+"axe"+suffix,()->new AxeItem(tier,properties().attributes(DiggerItem.createAttributes(tier,iron?6:5,(iron?-3.1F:-3F)+offset))));
        ForkContent.ITEMS.register(key+"hoe"+suffix,()->new HoeItem(tier,properties().attributes(DiggerItem.createAttributes(tier,hoeDamage,(iron?-1:0)+offset))));
        if (iron) ForkContent.ITEMS.register(key+"shears",()->new ShearsItem(properties().durability(uses*3/4).component(net.minecraft.core.component.DataComponents.TOOL,ShearsItem.createToolProperties())));
    }
    private static void optionalTool(String name, Tier tier, int damage, float speed, String className, String... ids) {
        if (Stream.of(ids).noneMatch(net.neoforged.fml.ModList.get()::isLoaded)) return;
        try {
            var constructor=Class.forName(className, false, NetherEquipment.class.getClassLoader())
                    .asSubclass(Item.class).getConstructor(Tier.class,int.class,float.class,Item.Properties.class);
            ForkContent.ITEMS.register(name, () -> {
                try { return constructor.newInstance(tier,damage,speed,properties()); }
                catch (ReflectiveOperationException failure) { throw new IllegalStateException("Cannot create "+name,failure); }
            });
        } catch (ReflectiveOperationException incompatible) {
            com.mojang.logging.LogUtils.getLogger().warn("Skipping optional BetterNether tool {}: {}", name, incompatible.toString());
        }
    }
    private static Item.Properties properties() { return new Item.Properties().fireResistant(); }
    private static void armor(String set, int legs, int body, int animal, int enchanting, Holder<SoundEvent> sound,
                              float toughness, float resistance, int durability) {
        var layer = new ArmorMaterial.Layer(ResourceLocation.parse("betternether:"+PREFIX+set));
        var material = ARMOR.register(PREFIX+set,()->new ArmorMaterial(Map.of(ArmorItem.Type.BOOTS,3,
                ArmorItem.Type.LEGGINGS,legs,ArmorItem.Type.CHESTPLATE,body,ArmorItem.Type.HELMET,3,ArmorItem.Type.BODY,animal),
                enchanting,sound,()->repair(set),List.of(layer),toughness,resistance));
        for (var slot : List.of(ArmorItem.Type.HELMET,ArmorItem.Type.CHESTPLATE,ArmorItem.Type.LEGGINGS,ArmorItem.Type.BOOTS))
            ForkContent.ITEMS.register(PREFIX+set+"_"+slot.getName(),()->new ArmorItem(material,slot,properties().durability(slot.getDurability(durability))));
    }
    private static void template(String upgrade,String ingredient, List<ResourceLocation> base) {
        var key = "item.betternether.betternether/"+upgrade+"_upgrade_smithing_template";
        var addition = List.of(ResourceLocation.parse(ingredient));
        ForkContent.ITEMS.register(PREFIX+upgrade+"_upgrade_smithing_template",()->new SmithingTemplateItem(
                Component.translatable(key+".applies"),Component.translatable(key+".ingredient"),
                Component.translatable(key+".title"),Component.translatable(key+".base_slot"),
                Component.translatable(key+".addition_slot"),base,addition));
    }
    public static void register(IEventBus bus) {
        ARMOR.register(bus);
        tools("cincinnasite",Tiers.IRON,512,6.2F,2.5F,16,.2F);
        tools("cincinnasite_diamond",Tiers.DIAMOND,2061,8.2F,3.7F,14,.3F);
        tools("nether_ruby",Tiers.DIAMOND,2561,7.1F,3.1F,18,.2F);
        tools("flaming_ruby",Tiers.NETHERITE,2861,10.4F,6,32,.4F);
        armor("cincinnasite",5,6,12,20,SoundEvents.ARMOR_EQUIP_GOLD,1,.05F,16);
        armor("nether_ruby",5,7,18,25,SoundEvents.ARMOR_EQUIP_DIAMOND,1.4F,.2F,36);
        armor("flaming_ruby",6,8,30,30,SoundEvents.ARMOR_EQUIP_NETHERITE,2.6F,.3F,42);
        var armorAndTools=Stream.of("helmet","chestplate","leggings","boots","sword","pickaxe","axe","shovel","hoe")
                .map(s -> ResourceLocation.withDefaultNamespace("item/empty_"+(List.of("helmet","chestplate","leggings","boots").contains(s)?"armor_slot_":"slot_")+s)).toList();
        template("flaming_ruby","betternether:item/betternether/empty_slot_block",armorAndTools);
        template("cincinnasite_diamond","minecraft:item/empty_slot_ingot",List.of(ResourceLocation.withDefaultNamespace("item/empty_slot_diamond")));
        template("bowl","minecraft:item/empty_slot_ingot",List.of(ResourceLocation.parse("betternether:item/betternether/empty_slot_bowl")));
    }
}
