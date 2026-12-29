package dev.eotp.core.dimension.end;
import dev.eotp.core.dimension.ForkContent;

import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.entity.living.EnderManAngerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.*;

public final class PortEnchantments {
    private static final ForkContent.RegistryGroup<MobEffect> EFFECTS=ForkContent.create(Registries.MOB_EFFECT);
    private static final ForkContent.RegistryGroup<Potion> POTIONS=ForkContent.create(Registries.POTION);
    private static final ForkContent.RegistryGroup<DataComponentType<?>> EFFECT_TYPES=ForkContent.create(Registries.ENCHANTMENT_EFFECT_COMPONENT_TYPE);
    private static final DeferredHolder<MobEffect,MobEffect> VEIL=EFFECTS.register("betterend/end_veil",()->new MobEffect(MobEffectCategory.BENEFICIAL,0x0D554A){});
    private static final DeferredHolder<Potion,Potion> POTION=POTIONS.register("betterend/end_veil",()->new Potion("betterend_end_veil",new MobEffectInstance(VEIL,3600)));
    private static final DeferredHolder<Potion,Potion> LONG_POTION=POTIONS.register("betterend/long_end_veil",()->new Potion("betterend_long_end_veil",new MobEffectInstance(VEIL,9600)));
    private static final Supplier<DataComponentType<Unit>> VEIL_EFFECT=EFFECT_TYPES.register("betterend/end_veil",()->DataComponentType.<Unit>builder().persistent(Unit.CODEC).build());
    private static final TagKey<Block> OBSIDIAN=TagKey.create(Registries.BLOCK,id("betternether/obsidian_breaker_mineable"));
    private static ResourceLocation id(String path){return ForkContent.id(path);}
    public static int level(Player player,String path,ItemStack stack){
        return player.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(ResourceKey.create(Registries.ENCHANTMENT,id(path)))
                .map(holder->EnchantmentHelper.getItemEnchantmentLevel(holder,stack)).orElse(0);
    }
    private static void gaze(EnderManAngerEvent event){
        var player=event.getPlayer();
        if(player.hasEffect(VEIL)||EnchantmentHelper.has(player.getItemBySlot(EquipmentSlot.HEAD),VEIL_EFFECT.get()))event.setCanceled(true);
    }
    private static void speed(PlayerEvent.BreakSpeed event){
        if(!event.getState().is(OBSIDIAN))return;
        var player=event.getEntity();int n=level(player,"betternether/obsidian_breaker",player.getMainHandItem());
        if(n>0)event.setNewSpeed(event.getNewSpeed()*(1+(n<=3?6*n:n*n+9)));
    }
    private static void blastDrops(net.neoforged.neoforge.event.level.BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof Player player) || level(player,"betternether/ruby_fire",event.getTool()) == 0) return;
        var world = event.getLevel();
        var silk = world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        if (EnchantmentHelper.getItemEnchantmentLevel(silk,event.getTool()) > 0) return;
        int experience = event.getDroppedExperience();
        for (var drop : event.getDrops()) {
            var stack = drop.getItem();
            if (stack.getItem() instanceof net.minecraft.world.item.BlockItem item &&
                    item.getBlock().defaultBlockState().is(net.minecraft.tags.BlockTags.create(ResourceLocation.parse("c:obsidians")))) continue;
            var input = new net.minecraft.world.item.crafting.SingleRecipeInput(stack);
            var recipe = world.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.BLASTING,input,world);
            if (recipe.isEmpty()) continue;
            var blasting = recipe.get().value();
            var result = blasting.assemble(input,world.registryAccess());
            if (result.isEmpty()) continue;
            drop.setItem(result.copyWithCount(result.getCount()*stack.getCount()));
            experience += (int)blasting.getExperience();
        }
        event.setDroppedExperience(experience);
    }
    private static void brewing(RegisterBrewingRecipesEvent event){
        BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("betterend:betterend/basic/ender_dust")).ifPresent(item->event.getBuilder().addMix(Potions.AWKWARD,item,POTION));
        event.getBuilder().addMix(POTION,Items.REDSTONE,LONG_POTION);
    }
    public static void register(IEventBus bus){
        EFFECTS.register(bus);POTIONS.register(bus);EFFECT_TYPES.register(bus);
        NeoForge.EVENT_BUS.addListener(PortEnchantments::gaze);
        NeoForge.EVENT_BUS.addListener(PortEnchantments::speed);
        NeoForge.EVENT_BUS.addListener(PortEnchantments::blastDrops);
        NeoForge.EVENT_BUS.addListener(PortEnchantments::brewing);
    }
}
