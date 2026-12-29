package dev.eotp.core.integration.mining.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Old survey notes can contain a depleted volume or a one-off pressure estimate. */
@Pseudo
@Mixin(targets = "flaxbeard.immersivepetroleum.common.items.SurveyResultItem", remap = false)
abstract class ReservoirSurveyMixin {
    @ModifyConstant(method = "appendHoverText", constant = @Constant(stringValue = "desc.immersivepetroleum.info.survey_result.amount"))
    private String eotp$amountKey(String key) {
        return "jei.eotp_core.reservoir.infinite";
    }

    @ModifyConstant(method = "appendHoverText", constant = @Constant(stringValue = "desc.immersivepetroleum.info.survey_result.expected"))
    private String eotp$flowKey(String key) {
        return "jei.eotp_core.reservoir.extraction";
    }
}
