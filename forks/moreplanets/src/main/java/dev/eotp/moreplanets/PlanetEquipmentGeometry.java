package dev.eotp.moreplanets;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Small authored model parts, in native Minecraft model pixels and parent-local coordinates. */
final class PlanetEquipmentGeometry {
    record Box(String parent, String name, int u, int v, float x, float y, float z, int w, int h, int d) {}
    static final Map<String, List<Box>> PARTS = read();

    private static Map<String, List<Box>> read() {
        var stream = PlanetEquipmentGeometry.class.getResourceAsStream("/assets/moreplanets/geometry/equipment.json");
        try (var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, new TypeToken<Map<String, List<Box>>>() {}.getType());
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot read More Planets equipment geometry", e);
        }
    }

    static void attach(PartDefinition root, String key) {
        for (Box b : PARTS.get(key)) {
            var parent = b.parent.isEmpty() ? root : root.getChild(b.parent);
            parent.addOrReplaceChild(b.name, CubeListBuilder.create().texOffs(b.u, b.v)
                    .addBox(b.x,b.y,b.z,b.w,b.h,b.d), PartPose.ZERO);
        }
    }
    private PlanetEquipmentGeometry() {}
}
