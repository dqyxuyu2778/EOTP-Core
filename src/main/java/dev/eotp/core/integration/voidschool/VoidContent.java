package dev.eotp.core.integration.voidschool;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.holy.AetherArtSpell;
import io.redspace.ironsspellbooks.api.events.ModifySpellLevelEvent;
import net.neoforged.neoforge.common.NeoForge;
import io.redspace.ironsspellbooks.api.registry.*;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.damage.ISSDamageTypes;
import io.redspace.ironsspellbooks.item.SpellBook;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.*;

public final class VoidContent {
    private VoidContent() {}
    private static final DeferredRegister<Attribute> ATTRIBUTES=DeferredRegister.create(Registries.ATTRIBUTE,EOTPCore.MOD_ID);
    private static final DeferredRegister<SchoolType> SCHOOLS=DeferredRegister.create(SchoolRegistry.SCHOOL_REGISTRY_KEY,EOTPCore.MOD_ID);
    private static final DeferredRegister<AbstractSpell> SPELLS=DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY,EOTPCore.MOD_ID);
    public static final DeferredHolder<AbstractSpell,AetherArtSpell> NEPTUNE=SPELLS.register("aether_art_neptune",()->new AetherArtSpell(AetherArtSpell.Art.NEPTUNE));
    public static final DeferredHolder<AbstractSpell,AetherArtSpell> VALKYRIE=SPELLS.register("aether_art_valkyrie",()->new AetherArtSpell(AetherArtSpell.Art.VALKYRIE));
    public static final DeferredHolder<AbstractSpell,AetherArtSpell> PHOENIX=SPELLS.register("aether_art_phoenix",()->new AetherArtSpell(AetherArtSpell.Art.PHOENIX));
    public static final DeferredHolder<AbstractSpell,dev.eotp.core.integration.holy.TrinityConvergenceSpell> TRINITY_CONVERGENCE = SPELLS.register("trinity_convergence",dev.eotp.core.integration.holy.TrinityConvergenceSpell::new);
    public static final DeferredHolder<AbstractSpell,dev.eotp.core.integration.holy.TrinitySoulSpell> TRINITY_SOUL =
            SPELLS.register("trinity_soul", dev.eotp.core.integration.holy.TrinitySoulSpell::new);
    public static final DeferredHolder<AbstractSpell,dev.eotp.core.integration.holy.TrinityMaterialSpell> TRINITY_MATERIAL =
            SPELLS.register("trinity_material",dev.eotp.core.integration.holy.TrinityMaterialSpell::new);
    public static final DeferredHolder<AbstractSpell,dev.eotp.core.integration.holy.PinkFeatherSpell> PINK_FEATHER_SPELL=SPELLS.register("pink_feather_missile",dev.eotp.core.integration.holy.PinkFeatherSpell::new);
    public static final DeferredHolder<AbstractSpell,dev.eotp.core.integration.holy.SpaceSlashSpell> SPACE_SLASH_SPELL =
            SPELLS.register("space_slash",dev.eotp.core.integration.holy.SpaceSlashSpell::new);
    public static final DeferredHolder<AbstractSpell,dev.eotp.core.integration.holy.GemCutSpell> GEM_CUT_SPELL=SPELLS.register("tourmaline_triple_cut",dev.eotp.core.integration.holy.GemCutSpell::new);
    public static final DeferredHolder<AbstractSpell,VoidArsenalSpell> ARSENAL_SPELL=SPELLS.register("void_arsenal",VoidArsenalSpell::new);
    public static final DeferredHolder<AbstractSpell, RuneTwinSpell> RUNE_TWIN_SPELL =
            SPELLS.register("void_rune_twin_blades", RuneTwinSpell::new);
    public static final DeferredHolder<AbstractSpell,FuriosoSpell> FURIOSO_SPELL=SPELLS.register("furioso_replica",FuriosoSpell::new);
    public static final DeferredHolder<AbstractSpell,AbyssStarfallSpell> STARFALL_SPELL=
            SPELLS.register("abyss_starfall",AbyssStarfallSpell::new);
    public static final DeferredHolder<AbstractSpell, NebulaFlareSpell> NEBULA_FLARE_SPELL =
            SPELLS.register("nebula_flare", NebulaFlareSpell::new);
    private static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> FLARES =
            DeferredRegister.create(Registries.ENTITY_TYPE, EOTPCore.MOD_ID);
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<NebulaFlareProjectile>> NEBULA_FLARE =
            FLARES.register("nebula_flare", () -> net.minecraft.world.entity.EntityType.Builder
                    .<NebulaFlareProjectile>of(NebulaFlareProjectile::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(NebulaFlareFlight.SIZE, NebulaFlareFlight.SIZE).clientTrackingRange(8)
                    .updateInterval(1).noSave().noSummon().build("eotp_core:nebula_flare"));
    public static final DeferredHolder<AbstractSpell,VoidRingSpell> RING_SPELL=SPELLS.register("void_ring",VoidRingSpell::new);
    public static final DeferredHolder<Attribute,Attribute> POWER=ATTRIBUTES.register("void_spell_power",()->new RangedAttribute("attribute.eotp_core.void_spell_power",1,0,100).setSyncable(true));
    public static final DeferredHolder<Attribute,Attribute> RESISTANCE=ATTRIBUTES.register("void_magic_resist",()->new RangedAttribute("attribute.eotp_core.void_magic_resist",1,0,100).setSyncable(true));
    public static final DeferredHolder<SchoolType,SchoolType> SCHOOL=SCHOOLS.register("void",()->new SchoolType(EOTPCore.id("void"),TagKey.create(Registries.ITEM,EOTPCore.id("void_focus")),
            Component.translatable("school.eotp_core.void").withStyle(Style.EMPTY.withColor(0x56c9e8)),POWER,RESISTANCE,SoundRegistry.ENDER_CAST,ISSDamageTypes.ENDER_MAGIC));
    public static final ResourceLocation AETHER_SCHOOL_ID = EOTPCore.id("aether");
    private static final DeferredHolder<Attribute, Attribute> AETHER_POWER = ATTRIBUTES.register("aether_spell_power",
            () -> new RangedAttribute("attribute.eotp_core.aether_spell_power", 1, 0, 100).setSyncable(true));
    private static final DeferredHolder<Attribute, Attribute> AETHER_RESISTANCE = ATTRIBUTES.register("aether_magic_resist",
            () -> new RangedAttribute("attribute.eotp_core.aether_magic_resist", 1, 0, 100).setSyncable(true));
    private static final DeferredHolder<Attribute, Attribute> AETHER_LEVEL_BONUS = ATTRIBUTES.register("aether_spell_level",
            () -> new RangedAttribute("attribute.eotp_core.aether_spell_level", 0, 0, 255).setSyncable(true));
    private static final DeferredHolder<SchoolType, SchoolType> AETHER_SCHOOL = SCHOOLS.register("aether",
            () -> new SchoolType(AETHER_SCHOOL_ID, TagKey.create(Registries.ITEM, EOTPCore.id("aether_focus")),
                    Component.translatable("school.eotp_core.aether").withStyle(Style.EMPTY.withColor(0x94C5E1)),
                    AETHER_POWER, AETHER_RESISTANCE, SoundRegistry.HOLY_CAST,
                    ResourceKey.create(Registries.DAMAGE_TYPE, EOTPCore.id("aether_magic"))));
    public static final DeferredItem<SpellBook> GRAVITITE_BOOK = EOTPCore.ITEMS.register("gravitite_spell_book",
            () -> aetherBook(0.20, 200, false));
    public static final DeferredItem<SpellBook> SOLAR_CODEX = EOTPCore.ITEMS.register("solar_codex",
            () -> aetherBook(0.40, 300, true));

    private static SpellBook aetherBook(double power, int mana, boolean boostsLevels) {
        SpellBook book = new SpellBook(12, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
        var modifiers = new java.util.ArrayList<AttributeContainer>();
        modifiers.add(new AttributeContainer(AETHER_POWER, power, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        modifiers.add(new AttributeContainer(AttributeRegistry.MAX_MANA, mana, AttributeModifier.Operation.ADD_VALUE));
        if (boostsLevels) {
            modifiers.add(new AttributeContainer(AETHER_LEVEL_BONUS, 1, AttributeModifier.Operation.ADD_VALUE));
        }
        book.withSpellbookAttributes(modifiers.toArray(AttributeContainer[]::new));
        return book;
    }

    private static void applyAetherLevel(ModifySpellLevelEvent event) {
        var caster = event.getEntity();
        if (caster == null || event.getSpell().getSchoolType() != AETHER_SCHOOL.get()) return;
        var attribute = caster.getAttribute(AETHER_LEVEL_BONUS);
        if (attribute != null) event.addLevels((int) attribute.getValue());
    }

    public static final DeferredItem<GreatTrinityItem> GREAT_TRINITY = EOTPCore.ITEMS.register("great_trinity",
            () -> new GreatTrinityItem(AETHER_POWER, AETHER_LEVEL_BONUS));
    public static final DeferredItem<VoidRingItem> RING=EOTPCore.ITEMS.register("void_ring",()->new VoidRingItem());
    public static final DeferredItem<SpellBook> BOOK=EOTPCore.ITEMS.register("void_spell_book",()->(SpellBook)new SpellBook(10,new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)).withSpellbookAttributes(
            new AttributeContainer(POWER,.2,AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            new AttributeContainer(AttributeRegistry.MAX_MANA,300,AttributeModifier.Operation.ADD_VALUE)));
    public static final DeferredHolder<MenuType<?>,MenuType<VoidRingMenu>> MENU=EOTPCore.MENUS.register("void_ring",()->IMenuTypeExtension.create((id,inventory,buf)->new VoidRingMenu(id,inventory,buf.readEnum(net.minecraft.world.InteractionHand.class))));
    public static void displaySpell(CreativeModeTab.Output output){
        output.accept(GREAT_TRINITY.get());
        for(var art:java.util.List.of(NEPTUNE,VALKYRIE,PHOENIX)){
            var scroll=new ItemStack(io.redspace.ironsspellbooks.registries.ItemRegistry.SCROLL.get());
            ISpellContainer.createScrollContainer(art.get(),1,scroll);
            output.accept(scroll);
        }
        var feather=new ItemStack(io.redspace.ironsspellbooks.registries.ItemRegistry.SCROLL.get());
        ISpellContainer.createScrollContainer(PINK_FEATHER_SPELL.get(),1,feather);output.accept(feather);
        var material = new ItemStack(io.redspace.ironsspellbooks.registries.ItemRegistry.SCROLL.get());
        ISpellContainer.createScrollContainer(TRINITY_MATERIAL.get(),1,material);
        output.accept(material);
        var convergence=new ItemStack(io.redspace.ironsspellbooks.registries.ItemRegistry.SCROLL.get());
        ISpellContainer.createScrollContainer(TRINITY_CONVERGENCE.get(),1,convergence);output.accept(convergence);
        var soul = new ItemStack(io.redspace.ironsspellbooks.registries.ItemRegistry.SCROLL.get());
        ISpellContainer.createScrollContainer(TRINITY_SOUL.get(),1,soul);
        output.accept(soul);
        var spaceSlash = new ItemStack(io.redspace.ironsspellbooks.registries.ItemRegistry.SCROLL.get());
        ISpellContainer.createScrollContainer(SPACE_SLASH_SPELL.get(),1,spaceSlash);
        output.accept(spaceSlash);
        var crystal=new ItemStack(io.redspace.ironsspellbooks.registries.ItemRegistry.SCROLL.get());
        ISpellContainer.createScrollContainer(GEM_CUT_SPELL.get(),1,crystal);output.accept(crystal);
        var scroll=new ItemStack(io.redspace.ironsspellbooks.registries.ItemRegistry.SCROLL.get());
        ISpellContainer.createScrollContainer(RING_SPELL.get(),1,scroll);output.accept(scroll);
        var nebulaFlare = new ItemStack(io.redspace.ironsspellbooks.registries.ItemRegistry.SCROLL.get());
        ISpellContainer.createScrollContainer(NEBULA_FLARE_SPELL.get(), 1, nebulaFlare);
        output.accept(nebulaFlare);
        var starfall=new ItemStack(io.redspace.ironsspellbooks.registries.ItemRegistry.SCROLL.get());
        ISpellContainer.createScrollContainer(STARFALL_SPELL.get(),1,starfall);output.accept(starfall);
        var arsenal=new ItemStack(io.redspace.ironsspellbooks.registries.ItemRegistry.SCROLL.get());
        ISpellContainer.createScrollContainer(ARSENAL_SPELL.get(),1,arsenal);output.accept(arsenal);
        var twinBlades = new ItemStack(io.redspace.ironsspellbooks.registries.ItemRegistry.SCROLL.get());
        ISpellContainer.createScrollContainer(RUNE_TWIN_SPELL.get(), 1, twinBlades);
        output.accept(twinBlades);
        var furioso=new ItemStack(io.redspace.ironsspellbooks.registries.ItemRegistry.SCROLL.get());
        ISpellContainer.createScrollContainer(FURIOSO_SPELL.get(),1,furioso);output.accept(furioso);
    }
    public static void register(IEventBus bus) {
        FLARES.register(bus);
        NeoForge.EVENT_BUS.addListener(VoidContent::applyAetherLevel);
        ATTRIBUTES.register(bus);SCHOOLS.register(bus);SPELLS.register(bus);VoidArsenalContent.register(bus);FuriosoContent.register(bus);
        bus.addListener((EntityAttributeModificationEvent event) -> {
            for (var type : event.getTypes()) {
                event.add(type, POWER);
                event.add(type, RESISTANCE);
                event.add(type, AETHER_POWER);
                event.add(type, AETHER_RESISTANCE);
                event.add(type, AETHER_LEVEL_BONUS);
            }
        });
    }
}
