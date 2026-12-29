package dev.eotp.core.optical.focus;

import dev.eotp.core.optical.LensBeam;
import java.util.List;
import net.lpcamors.optical.blocks.optical_source.BeamHelper.BeamProperties;
import net.lpcamors.optical.blocks.optical_source.BeamHelper.BeamType;
import net.lpcamors.optical.recipes.FocusingRecipeParams.BeamTypeCondition;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;

/** A snapshot of one focuser's current ray, owned by the two-slot lookup input only. */
public final class FocusInput extends RecipeWrapper {
    private final BeamType band;
    private final List<String> attributes;

    public FocusInput(IItemHandler items, BeamProperties beam) {
        super(items);
        band = beam == null ? null : beam.beamType();
        attributes = beam == null ? List.of() : LensBeam.attributes(beam);
    }

    public static boolean hasAttributes(RecipeWrapper input) {
        return input instanceof FocusInput ray && !ray.attributes.isEmpty();
    }

    public static boolean allows(RecipeWrapper input, List<String> required,
                                 BeamTypeCondition condition) {
        if (required.isEmpty()) return true;
        return input instanceof FocusInput ray && ray.band != null
                && condition.test(ray.band) && ray.attributes.containsAll(required);
    }
}
