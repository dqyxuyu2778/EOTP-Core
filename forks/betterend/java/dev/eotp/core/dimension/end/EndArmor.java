package dev.eotp.core.dimension.end;

import dev.eotp.core.dimension.ForkContent;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import static net.minecraft.world.item.ArmorItem.Type.*;

public final class EndArmor {
    private static final ForkContent.RegistryGroup<ArmorMaterial> MATERIALS=ForkContent.create(Registries.ARMOR_MATERIAL);
    private static final ForkContent.RegistryGroup<Attribute> ATTRIBUTES=ForkContent.create(Registries.ATTRIBUTE);
    private static final Holder<Attribute> BLINDNESS=ATTRIBUTES.register("betterend/generic.blindness_resistance",
            ()->new RangedAttribute("attribute.betterend.betterend/blindness_resistance",0,0,1).setSyncable(true));
    private static final List<ArmorItem.Type> SLOTS=List.of(HELMET,CHESTPLATE,LEGGINGS,BOOTS);
    private static final String PREFIX="betterend/";
    public static class Crystalite extends ArmorItem {
        Crystalite(Holder<ArmorMaterial> material,Type type,Properties settings) {super(material,type,settings);}
        @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flag) {
            super.appendHoverText(stack,context,lines,flag);
            if (getType()==BOOTS || getType()==CHESTPLATE)
                lines.add(Component.translatable("tooltip.betterend.betterend/crystalite_"+(getType()==BOOTS?"boots":"chest"))
                        .withStyle(net.minecraft.ChatFormatting.DARK_AQUA,net.minecraft.ChatFormatting.ITALIC));
        }
    }
    private static void set(String metal,int durability,int boots,int legs,int chest,int head,int body,int enchantability,
                            Holder<SoundEvent> sound,float toughness,float knockback) {
        var defenses=Map.of(BOOTS,boots,LEGGINGS,legs,CHESTPLATE,chest,HELMET,head,BODY,body);
        boolean crystal=metal.equals("crystalite");
        var layer=new ArmorMaterial.Layer(ResourceLocation.parse("betterend:"+PREFIX+metal));
        var mat=MATERIALS.register(PREFIX+metal,()->new ArmorMaterial(defenses,enchantability,sound,
                ()->Ingredient.of(BuiltInRegistries.ITEM.getOptional(ForkContent.basic(PREFIX+(crystal?"terminite":metal)+"_ingot")).orElseThrow()),
                List.of(layer),toughness,knockback));
        for(var type:SLOTS) ForkContent.ITEMS.register(PREFIX+metal+"_"+type.getName(),()->{
            var settings=new Item.Properties().durability(type.getDurability(durability));
            if(metal.equals("aeternium")) settings.fireResistant();
            if(!crystal)return new ArmorItem(mat,type,settings);
            var slot=EquipmentSlotGroup.bySlot(type.getSlot());
            var modifiers=ItemAttributeModifiers.builder();
            add(modifiers,slot,Attributes.ARMOR,"armor",defenses.get(type)/1.25F);
            add(modifiers,slot,Attributes.ARMOR_TOUGHNESS,"toughness",toughness/1.25F);
            if(type==HELMET)add(modifiers,slot,BLINDNESS,"blindness_resistance",1);
            if(type==LEGGINGS)add(modifiers,slot,Attributes.MAX_HEALTH,"max_health",4);
            return new Crystalite(mat,type,settings.rarity(Rarity.RARE).attributes(modifiers.build()));
        });
        if(crystal || metal.equals("aeternium")){
            String name=crystal?"elytra_crystalite":"elytra_armored";
            ForkContent.ITEMS.register(PREFIX+name,()->{
                var mods=ItemAttributeModifiers.builder();
                add(mods,EquipmentSlotGroup.CHEST,Attributes.ARMOR,"armor",chest/(crystal?1.2F:1.15F));
                add(mods,EquipmentSlotGroup.CHEST,Attributes.ARMOR_TOUGHNESS,"toughness",toughness/(crystal?1.25F:1.15F));
                add(mods,EquipmentSlotGroup.CHEST,Attributes.KNOCKBACK_RESISTANCE,"knockback_resistance",.5F);
                var properties=new Item.Properties().attributes(mods.build());
                if(!crystal)properties.fireResistant();
                return new Wings(mat,name,crystal?650:900,crystal,properties);
            });
        }
    }
    public static class Wings extends ArmorItem {
        public final String texture;
        public final boolean crystal;
        Wings(Holder<ArmorMaterial> mat,String name,int durability, boolean crystal,Item.Properties properties) {
            super(mat,CHESTPLATE,properties.rarity(Rarity.EPIC).durability(durability));
            this.texture="textures/entity/betterend/"+name+".png";
            this.crystal=crystal;
        }
        @Override public boolean isValidRepairItem(ItemStack stack,ItemStack material) {
            return super.isValidRepairItem(stack,material) || (crystal
                    ? BuiltInRegistries.ITEM.getKey(material.getItem()).equals(ResourceLocation.parse("betterend:betterend/basic/enchanted_membrane"))
                    : material.is(Items.PHANTOM_MEMBRANE));
        }
        @Override public boolean canElytraFly(ItemStack stack,LivingEntity entity){return ElytraItem.isFlyEnabled(stack);}
        @Override public boolean elytraFlightTick(ItemStack stack,LivingEntity entity,int ticks){
            return Items.ELYTRA.elytraFlightTick(stack,entity,ticks);
        }
    }
    private static void add(ItemAttributeModifiers.Builder modifiers,EquipmentSlotGroup slot,Holder<Attribute> attr,String name,double amount){
        modifiers.add(attr,new AttributeModifier(ResourceLocation.parse("betterend:"+PREFIX+name+"_"+slot.name().toLowerCase(Locale.ROOT)),amount,AttributeModifier.Operation.ADD_VALUE),slot);
    }
    private static void attributes(EntityAttributeModificationEvent event){
        for(var type:event.getTypes())event.add(type,BLINDNESS);
    }
    private static void blindness(MobEffectEvent.Applicable event){
        var entity=event.getEntity();
        if(event.getEffectInstance().is(MobEffects.BLINDNESS) && entity.getAttributes().hasAttribute(BLINDNESS) && entity.getAttributeValue(BLINDNESS)>0)
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }
    private static void tick(EntityTickEvent.Post event){
        if(!(event.getEntity() instanceof LivingEntity owner) || owner.level().isClientSide())return;
        boolean chest=owner.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof Crystalite;
        if(chest) effect(owner,MobEffects.DIG_SPEED);
        if((owner.tickCount & 63)!=0 || !(owner.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof Crystalite))return;
        effect(owner,MobEffects.MOVEMENT_SPEED);
        if(chest && owner.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof Crystalite && owner.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof Crystalite)
            effect(owner,MobEffects.REGENERATION);
    }
    private static void effect(LivingEntity owner,Holder<MobEffect> effect){owner.addEffect(new MobEffectInstance(effect,80,0,true,false,true));}
    public static void register(IEventBus bus) {
        MATERIALS.register(bus);ATTRIBUTES.register(bus);bus.addListener(EndArmor::attributes);
        NeoForge.EVENT_BUS.addListener(EndArmor::blindness);NeoForge.EVENT_BUS.addListener(EndArmor::tick);
        set("thallasium",15,1,4,5,2,12,17,SoundEvents.ARMOR_EQUIP_IRON,0,0);
        set("terminite",33,3,6,7,3,14,26,SoundEvents.ARMOR_EQUIP_IRON,1,.05F);
        set("aeternium",40,4,7,9,4,18,40,SoundEvents.ARMOR_EQUIP_NETHERITE,3.5F,.2F);
        set("crystalite",38,3,6,8,3,24,30,SoundEvents.ARMOR_EQUIP_DIAMOND,1.2F,.1F);
    }
}
