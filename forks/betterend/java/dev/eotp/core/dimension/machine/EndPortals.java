package dev.eotp.core.dimension.machine;


import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import net.neoforged.fml.loading.FMLPaths;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.File;

public class EndPortals {

    public final static ResourceLocation OVERWORLD_ID = Level.OVERWORLD.location();

    private static final PortalInfo[] portals = readPortals();

    private static PortalInfo[] readPortals() {
        var file = FMLPaths.CONFIGDIR.get().resolve("eotp_core/betterend/portals.json");
        try {
            if (!java.nio.file.Files.exists(file)) {
                java.nio.file.Files.createDirectories(file.getParent());
                var defaults = new JsonObject();
                var values = new JsonArray();
                values.add(makeDefault().toJson());
                defaults.add("portals",values);
                java.nio.file.Files.writeString(file,new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(defaults));
            }
            try (var reader = java.nio.file.Files.newBufferedReader(file)) {
                var entries = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("portals");
                if (entries == null || entries.isEmpty()) return new PortalInfo[]{makeDefault()};
                PortalInfo[] result = new PortalInfo[entries.size()];
                for (int i=0;i<result.length;i++) result[i]=new PortalInfo(entries.get(i).getAsJsonObject());
                return result;
            }
        } catch (java.io.IOException | RuntimeException exception) {
            com.mojang.logging.LogUtils.getLogger().error("Unable to read {}. Using the default eternal portal destination.",file,exception);
            return new PortalInfo[]{makeDefault()};
        }
    }

    public static int getCount() {
        return Math.max(portals.length - 1, 1);
    }

    public static ServerLevel getWorld(MinecraftServer server, int portalId) {
        if (portalId < 0 || portalId >= portals.length) {
            return server.overworld();
        }
        return portals[portalId].getWorld(server);
    }

    public static ResourceLocation getWorldId(int portalId) {
        if (portalId < 0 || portalId >= portals.length) {
            return OVERWORLD_ID;
        }
        return portals[portalId].dimension;
    }

    public static int getPortalIdByItem(ResourceLocation item) {
        for (int i = 0; i < portals.length; i++) {
            if (portals[i].item.equals(item)) {
                return i;
            }
        }
        return 0;
    }

    public static int getPortalIdByWorld(ResourceLocation world) {
        for (int i = 0; i < portals.length; i++) {
            if (portals[i].dimension.equals(world)) {
                return i;
            }
        }
        return 0;
    }

    public static int getColor(int state) {
        if (state < 0 || state >= portals.length) {
            return portals[0].color;
        }
        return portals[state].color;
    }

    public static boolean isAvailableItem(ResourceLocation item) {
        for (PortalInfo portal : portals) {
            if (portal.item.equals(item)) {
                return true;
            }
        }
        return false;
    }

    private static PortalInfo makeDefault() {
        return new PortalInfo(
                ResourceLocation.withDefaultNamespace("overworld"),
                ResourceLocation.parse("betterend:betterend/basic/eternal_crystal"),
                255,
                255,
                255
        );
    }

    private static class PortalInfo {
        private final ResourceLocation dimension;
        private final ResourceLocation item;
        private final int color;

        PortalInfo(JsonObject obj) {
            this(
                    ResourceLocation.parse(net.minecraft.util.GsonHelper.getAsString(obj, "dimension", "minecraft:overworld")),
                    ResourceLocation.parse(net.minecraft.util.GsonHelper.getAsString(obj, "item", "betterend:betterend/basic/eternal_crystal")),
                    net.minecraft.util.GsonHelper.getAsInt(obj, "colorRed", 255),
                    net.minecraft.util.GsonHelper.getAsInt(obj, "colorGreen", 255),
                    net.minecraft.util.GsonHelper.getAsInt(obj, "colorBlue", 255)
            );
        }

        PortalInfo(ResourceLocation dimension, ResourceLocation item, int r, int g, int b) {
            this.dimension = dimension;
            this.item = item;
            this.color = net.minecraft.util.FastColor.ARGB32.color(255,r,g,b);
        }

        ServerLevel getWorld(MinecraftServer server) {
            var world = server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, dimension));
            if (world != null) return world;
            return server.overworld();
        }

        JsonObject toJson() {
            JsonObject obj = new JsonObject();
            obj.addProperty("dimension", dimension.toString());
            obj.addProperty("item", item.toString());
            obj.addProperty("colorRed", (color >> 16) & 255);
            obj.addProperty("colorGreen", (color >> 8) & 255);
            obj.addProperty("colorBlue", color & 255);
            return obj;
        }
    }
}
