package dev.eotp.core.integration.stardust;

import dev.eotp.core.EOTPCore;
import hellfirepvp.astralsorcery.common.lib.RegistriesAS;
import hellfirepvp.astralsorcery.common.lumen.ILumenHandler;
import hellfirepvp.astralsorcery.common.lumen.Lumen;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Loaded only when Astral Sorcery and its native lumen registry are present. */
public final class Resonance {
    private static final String ID = "crystal_resonance_generator";
    private static final DeferredRegister<Lumen> LUMINA = DeferredRegister.create(RegistriesAS.KEY_LUMEN, EOTPCore.MOD_ID);
    public static final DeferredHolder<Lumen, StardustLumen> STARDUST = LUMINA.register("stardust_lumen", StardustLumen::new);
    static final DeferredBlock<ResonatorBlock> MACHINE = EOTPCore.BLOCKS.register(ID, ResonatorBlock::new);
    public static final DeferredItem<BlockItem> ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(MACHINE);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ResonatorEntity>> TYPE =
            EOTPCore.ENTITIES.register(ID, () -> BlockEntityType.Builder.of(ResonatorEntity::new, MACHINE.get()).build(null));

    private Resonance() {}

    public static void register(IEventBus bus) {
        LUMINA.register(bus);
        bus.addListener((RegisterCapabilitiesEvent e) -> e.registerBlockEntity(
                ILumenHandler.BLOCK, TYPE.get(), (be, side) -> be.output()));
    }
}
