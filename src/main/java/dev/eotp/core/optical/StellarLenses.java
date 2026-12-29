package dev.eotp.core.optical;

import dev.eotp.core.EOTPCore;
import hellfirepvp.astralsorcery.common.component.AttunedConstellationComponent;
import hellfirepvp.astralsorcery.common.item.base.AttuneableItem;
import hellfirepvp.astralsorcery.common.lib.DataComponentsAS;
import hellfirepvp.astralsorcery.common.lib.RegistriesAS;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.registries.DeferredItem;

/** Both Astral Sorcery and AppliedAS swap the carrier and write their own constellation
 * component. Do not implement a second ritual or a player-only conversion event. */
public final class StellarLenses {
    private StellarLenses() {}
    public static final DeferredItem<Blank> BLANK = EOTPCore.ITEMS.register("blank_resonance_lens", Blank::new);
    public static final DeferredItem<Attuned> RESULT = EOTPCore.ITEMS.register("constellation_lens", Attuned::new);

    static void register(IEventBus bus) {
        if (FMLEnvironment.dist == Dist.CLIENT) dev.eotp.core.optical.client.StarLensClient.register(bus);
    }
    static void list(CreativeModeTab.Output out) {
        out.accept(BLANK.get());
        for (var star : LensStar.ALL) {
            ItemStack stack = stack(star);
            if (!stack.isEmpty()) out.accept(stack);
        }
    }
    public static ItemStack stack(LensStar star) {
        var type = RegistriesAS.REGISTRY_CONSTELLATIONS.get(star.key());
        if (type == null) return ItemStack.EMPTY;
        ItemStack lens = new ItemStack(RESULT.get());
        lens.set(DataComponentsAS.ATTUNED_CONSTELLATION, new AttunedConstellationComponent(type));
        return lens;
    }
    public static LensStar read(ItemStack stack) {
        var data = stack.get(DataComponentsAS.ATTUNED_CONSTELLATION);
        if (data == null) return null;
        var type = data.getConstellation().orElse(null);
        return type == null ? null : LensStar.ofKey(RegistriesAS.REGISTRY_CONSTELLATIONS.getKey(type));
    }
    public static final class Blank extends Item implements AttuneableItem {
        // The native altar converts the entire ItemEntity. Keep the unit of work one lens.
        private Blank() { super(new Properties().stacksTo(1)); }
        @Override public Item getAttunedItem() { return RESULT.get(); }
    }
    public static final class Attuned extends Item implements MountedLens {
        private Attuned() { super(new Properties().stacksTo(1)); }
        @Override public LensCatalog.Lens definition(ItemStack stack) {
            var star = read(stack);
            return star == null ? null : star.lens();
        }
        @Override public Component getName(ItemStack stack) {
            var star = read(stack);
            return star == null ? super.getName(stack) : Component.translatableWithFallback(
                    getDescriptionId() + "." + star.key().getPath(), star.lens().en());
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tips, TooltipFlag flag) {
            var star = read(stack);
            if (star == null) return;
            var lens = star.lens();
            tips.add(Component.translatable("beam_attribute." + lens.attribute().replace(':','.')).withColor(lens.color()));
            tips.add(Component.translatable("tooltip.eotp_core.optical_lens").withStyle(ChatFormatting.GRAY));
        }
    }
}
