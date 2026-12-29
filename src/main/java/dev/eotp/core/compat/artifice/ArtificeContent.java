package dev.eotp.core.compat.artifice;

import appeng.api.features.GridLinkables;
import appeng.api.features.IGridLinkableHandler;
import appeng.items.tools.powered.WirelessTerminalItem;
import com.mojang.serialization.Codec;
import dev.eotp.core.EOTPCore;
import io.redspace.irons_artifice.data.ComponentType;
import io.redspace.irons_artifice.modifier.ModifierItem;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.*;

public final class ArtificeContent {
    private static final DeferredRegister<DataComponentType<?>> DATA = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, EOTPCore.MOD_ID);
    public static final DeferredHolder<DataComponentType<?>,DataComponentType<Integer>> ENERGY = DATA.register("artifice_energy", () -> DataComponentType.<Integer>builder().persistent(Codec.intRange(0, EnergyMagazineItem.CAPACITY)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final ComponentType<Boolean> ECHO = new ComponentType<>(EOTPCore.id("echo_round"), () -> false);
    public static DeferredItem<EnergyMagazineItem> ENERGY_MAGAZINE;
    public static DeferredItem<ModifierItem> ECHO_ROUND;

    public static void register(IEventBus bus) {
        ENERGY_MAGAZINE = EOTPCore.ITEMS.register("energy_magazine", () -> new EnergyMagazineItem(new Item.Properties().stacksTo(1)));
        ECHO_ROUND = EOTPCore.ITEMS.register("echo_round", () -> new ModifierItem(new Item.Properties().stacksTo(1), components -> components.set(ECHO, true)));
        DATA.register(bus);
        WeaponAccessories.register(bus);
        MagicBulletGun.register(bus);
        bus.addListener((RegisterCapabilitiesEvent e) -> e.registerItem(Capabilities.EnergyStorage.ITEM, (stack, context) -> new MagazineEnergyStorage(stack), ENERGY_MAGAZINE.get()));
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> GridLinkables.register(ENERGY_MAGAZINE.get(), new IGridLinkableHandler() {
            public boolean canLink(ItemStack stack) { return stack.is(ENERGY_MAGAZINE.get()); }
            public void link(ItemStack stack, GlobalPos pos) { WirelessTerminalItem.LINKABLE_HANDLER.link(stack, pos); }
            public void unlink(ItemStack stack) { WirelessTerminalItem.LINKABLE_HANDLER.unlink(stack); }
        })));
        NeoForge.EVENT_BUS.addListener(ArtificeEvents::playerTick);
        NeoForge.EVENT_BUS.addListener(ArtificeEvents::damage);
        NeoForge.EVENT_BUS.addListener(NativeWeaponEffects::damage);
        NeoForge.EVENT_BUS.addListener(NativeWeaponEffects::tick);
        NeoForge.EVENT_BUS.addListener(ArtificeEvents::tooltip);
    }
    public static void display(CreativeModeTab.Output output) {
        if (ENERGY_MAGAZINE != null) { output.accept(ENERGY_MAGAZINE.get()); output.accept(ECHO_ROUND.get()); output.accept(MagicBulletGun.ITEM.get()); output.accept(MagicBulletGun.GATLING.get()); output.accept(MagicBulletGun.TRINITY_REVOLVER.get()); WeaponAccessories.ITEMS.values().forEach(i->output.accept(i.get())); }
    }
}
