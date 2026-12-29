package dev.eotp.core.compat.sourcelink.mixin;

import com.hollingsworth.arsnouveau.common.block.tile.*;
import dev.eotp.core.integration.resonance.SourceResonance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// Observe only the producer call sites. Taps, jar transfers and capability simulations also use
// source storage, but never enter these calls. Godly/ambrosium variants inherit their parent tick.
@Mixin(value=SourcelinkTile.class, remap=false)
abstract class SourcelinkTileProductionMixin {
    @Redirect(method="getManaEvent", at=@At(value="INVOKE",
            target="Lcom/hollingsworth/arsnouveau/common/block/tile/SourcelinkTile;addSource(I)I"), require=1)
    private int eotp$production(SourcelinkTile tile, int amount) {
        return SourceResonance.produce(tile, amount);
    }
}

@Mixin(value=VolcanicSourcelinkTile.class, remap=false)
abstract class VolcanicSourcelinkTileProductionMixin {
    @Redirect(method="tick", at=@At(value="INVOKE",
            target="Lcom/hollingsworth/arsnouveau/common/block/tile/VolcanicSourcelinkTile;addSource(I)I"), require=2)
    private int eotp$production(VolcanicSourcelinkTile tile, int amount) {
        return SourceResonance.produce(tile, amount);
    }
}

@Mixin(value=MycelialSourcelinkTile.class, remap=false)
abstract class MycelialSourcelinkTileProductionMixin {
    @Redirect(method="tick", at=@At(value="INVOKE",
            target="Lcom/hollingsworth/arsnouveau/common/block/tile/MycelialSourcelinkTile;addSource(I)I"), require=2)
    private int eotp$production(MycelialSourcelinkTile tile, int amount) {
        return SourceResonance.produce(tile, amount);
    }
}

@Mixin(value=AlchemicalSourcelinkTile.class, remap=false)
abstract class AlchemicalSourcelinkTileProductionMixin {
    @Redirect(method="tick", at=@At(value="INVOKE",
            target="Lcom/hollingsworth/arsnouveau/common/block/tile/AlchemicalSourcelinkTile;addSource(I)I"), require=1)
    private int eotp$production(AlchemicalSourcelinkTile tile, int amount) {
        return SourceResonance.produce(tile, amount);
    }
}

@Mixin(value=VitalicSourcelinkTile.class, remap=false)
abstract class VitalicSourcelinkTileProductionMixin {
    @Redirect(method="tick", at=@At(value="INVOKE",
            target="Lcom/hollingsworth/arsnouveau/common/block/tile/VitalicSourcelinkTile;addSource(I)I"), require=1)
    private int eotp$production(VitalicSourcelinkTile tile, int amount) {
        return SourceResonance.produce(tile, amount);
    }
}
