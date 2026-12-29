package dev.eotp.core;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class CoreClientConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ALTAR_FORMATION_EFFECTS;
    static {
        var builder=new ModConfigSpec.Builder();
        builder.push("revelationAltar");
        ALTAR_FORMATION_EFFECTS=builder.comment("Show floating lights and their ambient effects on completed Holystone Ritual Altar pillars.",
                "Disable to display the original mineral blocks. Recipe beams and the revelation cinematic still play.")
                .define("formationEffects",true);
        builder.pop();
        SPEC=builder.build();
    }
    private CoreClientConfig() {}
}
