package dev.eotp.core.compat.laserio;

import com.direwolf20.laserio.common.containers.CardItemContainer;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.laserio.LaserEndpoints.Family;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

/** Loaded from the EOTPCore constructor only if LaserIO is present. */
public final class LaserCards {
    private LaserCards() {}

    static final DeferredHolder<MenuType<?>, MenuType<CardItemContainer>> MENU =
        EOTPCore.MENUS.register("laser_resource_card", () -> IMenuTypeExtension.create(ArcaneCardMenu::new));
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
        DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, EOTPCore.MOD_ID);
    static final DeferredHolder<DataComponentType<?>, DataComponentType<CardRule>> RULE =
        COMPONENTS.register("laser_card_rule", () -> DataComponentType.<CardRule>builder()
            .persistent(CardRule.CODEC).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CardRule.Cargo>> CARGO =
        COMPONENTS.register("laser_card_cargo", () -> DataComponentType.<CardRule.Cargo>builder()
            .persistent(CardRule.Cargo.CODEC).build());

    public static final List<DeferredItem<ArcaneCard>> CARDS = new ArrayList<>();

    public static void register(IEventBus bus) {
        registerCard("ars_nouveau", "laser_source_card", Family.SOURCE);
        registerCard("thaumaturge", "laser_essentia_card", Family.ESSENTIA);
        registerCard("astralsorcery", "laser_lumen_card", Family.LUMEN);
        COMPONENTS.register(bus);
        bus.addListener(LaserCards::tabs);
        bus.addListener(LaserCards::payload);
        if (FMLEnvironment.dist == Dist.CLIENT) LaserClient.register(bus);
    }

    private static void registerCard(String mod, String path, Family family) {
        if (ModList.get().isLoaded(mod))
            CARDS.add(EOTPCore.ITEMS.register(path, () -> new ArcaneCard(family)));
    }

    private static void tabs(BuildCreativeModeTabContentsEvent event) {
        ResourceLocation tab = event.getTabKey().location();
        if (tab.equals(ResourceLocation.fromNamespaceAndPath("laserio", "laserio")) ||
            tab.equals(EOTPCore.id("main"))) CARDS.forEach(card -> event.accept(card.get()));
    }

    private static void payload(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(EditCard.TYPE, EditCard.STREAM_CODEC, EditCard::handle);
    }
}