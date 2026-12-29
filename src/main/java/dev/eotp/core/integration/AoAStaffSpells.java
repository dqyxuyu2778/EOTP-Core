package dev.eotp.core.integration;

import dev.eotp.core.EOTPCore;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.*;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import dev.eotp.core.integration.aoaspells.*;
import net.tslat.aoa3.content.item.weapon.staff.AoAStaff;

/** Iron owns casting, cost, targeting and damage. Only four noncombat interactions call the original item. */
public final class AoAStaffSpells {
    private AoAStaffSpells() {}
    private static final DeferredRegister<AbstractSpell> SPELLS=DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY,EOTPCore.MOD_ID);
    private static final List<DeferredHolder<AbstractSpell,StaffSpell>> ENTRIES=new ArrayList<>();
    private static final String[] STAFF_IDS={"amber_staff","aquatic_staff","atlantic_staff","baron_staff","candy_staff","celestial_staff","concussion_staff","coral_staff","destruction_staff","fire_staff","firefly_staff","firestorm_staff","fungal_staff","ghoul_staff","haunters_staff","joker_staff","lightning_staff","lightshine","lunar_staff","mecha_staff","meteor_staff","moonlight_staff","nature_staff","nightmare_staff","noxious_staff","poison_staff","power_staff","primordial_staff","rejuvenation_staff","rosidian_staff","runic_staff","show_staff","shyre_staff","striker_staff","sun_staff","surge_staff","tangle_staff","ultimatum_staff","underworld_staff","water_staff","wind_staff","wither_staff","wizards_staff"};
    public static void register(IEventBus bus){
        for(String name:STAFF_IDS)ENTRIES.add(SPELLS.register("aoa_"+name,()->new StaffSpell(name)));
        SPELLS.register(bus);
        dev.eotp.core.integration.aoaspells.AoAScrollProjectiles.register(bus);
    }
    public static void display(CreativeModeTab.Output output){
        for(var entry:ENTRIES){var scroll=new ItemStack(ItemRegistry.SCROLL.get());ISpellContainer.createScrollContainer(entry.get(),1,scroll);output.accept(scroll);}
    }
    public static final class StaffSpell extends AbstractSpell {
        private final ResourceLocation staffId,spellId;
        private final ScrollStyle style;
        private final DefaultConfig defaults=new DefaultConfig().setMinRarity(SpellRarity.COMMON)
                .setSchoolResource(EOTPCore.id("void")).setMaxLevel(10).setCooldownSeconds(1.2).build();
        StaffSpell(String name){
            style=Objects.requireNonNull(ScrollStyle.get(name),name);
            staffId=ResourceLocation.fromNamespaceAndPath("aoa3",name);
            spellId=EOTPCore.id("aoa_"+name);
            baseSpellPower=ScrollRules.BASE_POWER;
            spellPowerPerLevel=ScrollRules.POWER_PER_LEVEL;
            baseManaCost=10;
            manaCostPerLevel=2;
            castTime=0;
        }
        @Override public ResourceLocation getSpellResource(){return spellId;}
        @Override public DefaultConfig getDefaultConfig(){return defaults;}
        @Override public CastType getCastType(){return CastType.INSTANT;}
        @Override public SchoolType getSchoolType(){return dev.eotp.core.integration.voidschool.VoidContent.SCHOOL.get();}
        @Override public int getManaCost(int level){return SpellRegistry.MAGIC_MISSILE_SPELL.get().getManaCost(level);}
        @Override public boolean allowCrafting(){return false;}
        public ScrollStyle style(){return style;}
        public float damageUnit(int level,LivingEntity owner){return ScrollRules.unit(getSpellPower(level,owner));}

        // Only construction, plant growth, fungal conversion and chest access need these world interactions.
        private ItemStack utility(){return BuiltInRegistries.ITEM.get(staffId).getDefaultInstance();}
        @Override public boolean checkPreCastConditions(Level world,int lvl,LivingEntity owner,MagicData magic){
            if(!ScrollRules.interaction(style))return AoAScrollProjectiles.canCast(style,owner);
            var stack=utility();
            return stack.getItem() instanceof AoAStaff<?> item && item.checkPreconditions(owner,stack).isPresent();
        }
        @Override public void onCast(Level world,int lvl,LivingEntity owner,CastSource source,MagicData magic){
            if(world instanceof ServerLevel level){
                if(ScrollRules.interaction(style)){
                    var stack=utility();
                    if(stack.getItem() instanceof AoAStaff<?> item)interact(item,level,owner,stack);
                } else {
                    AoAScrollProjectiles.cast(this,level,owner,lvl);
                }
            }
            super.onCast(world,lvl,owner,source,magic);
        }
        private <T> void interact(AoAStaff<T> utility,ServerLevel level,LivingEntity owner,ItemStack stack){
            if(!ScrollRules.interaction(style))throw new IllegalStateException(style.spell);
            utility.checkPreconditions(owner,stack).ifPresent(args->{
                utility.cast(level,owner,stack,InteractionHand.MAIN_HAND,args);
                utility.doCastFx(level,stack,owner,args);
                AoAScrollProjectiles.interaction(level,style,owner,args);
            });
        }
        @Override public List<MutableComponent> getUniqueInfo(int level,LivingEntity owner){
            var lines=new ArrayList<MutableComponent>();
            float perHit=damageUnit(level,owner)*ScrollRules.fraction(style);
            if(perHit>0){
                String n=io.redspace.ironsspellbooks.api.util.Utils.stringTruncation(perHit,2);
                if(ScrollRules.count(style)>1)
                    lines.add(Component.translatable("tooltip.eotp_core.void_volley",ScrollRules.count(style),n));
                else lines.add(Component.translatable("ui.irons_spellbooks.damage",n));
            }
            lines.add(Component.translatable("tooltip.eotp_core.void_staff."+style.staff));
            lines.add(Component.translatable("tooltip.eotp_core.aoa_staff_source",Component.translatable("item.aoa3."+staffId.getPath())));
            return lines;
        }
    }
}
