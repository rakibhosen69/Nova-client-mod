package dev.nova.client;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.*;
import java.util.*;

public final class NovaConfig {
    public record Waypoint(String name, String dim, double x, double y, double z) { }

    public static final Map<String, Boolean> ENABLED = new HashMap<>();
    public static final Map<String, Integer> OPT = new HashMap<>();
    public static final List<Waypoint> WAYPOINTS = new ArrayList<>();
    public static boolean skinEnabled = true, skinSlim = false;
    static final Path DIR = FabricLoader.getInstance().getConfigDir();
    static final Path FILE = DIR.resolve("novaclient.json");

    public static Path skinFile() { return DIR.resolve("novaclient_skin.png"); }

    public static void load() {
        try {
            if (!Files.exists(FILE)) return;
            JsonObject o = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            if (o.has("enabled")) for (var e : o.getAsJsonObject("enabled").entrySet()) ENABLED.put(e.getKey(), e.getValue().getAsBoolean());
            if (o.has("options")) for (var e : o.getAsJsonObject("options").entrySet()) OPT.put(e.getKey(), e.getValue().getAsInt());
            if (o.has("waypoints")) for (JsonElement el : o.getAsJsonArray("waypoints")) {
                JsonObject w = el.getAsJsonObject();
                WAYPOINTS.add(new Waypoint(w.get("name").getAsString(), w.get("dim").getAsString(),
                        w.get("x").getAsDouble(), w.get("y").getAsDouble(), w.get("z").getAsDouble()));
            }
            if (o.has("skinEnabled")) skinEnabled = o.get("skinEnabled").getAsBoolean();
            if (o.has("skinSlim")) skinSlim = o.get("skinSlim").getAsBoolean();
        } catch (Exception ignored) { }
    }

    public static void save() {
        try {
            JsonObject o = new JsonObject(), en = new JsonObject(), op = new JsonObject();
            ENABLED.forEach(en::addProperty);
            OPT.forEach(op::addProperty);
            JsonArray wp = new JsonArray();
            for (Waypoint w : WAYPOINTS) {
                JsonObject j = new JsonObject();
                j.addProperty("name", w.name()); j.addProperty("dim", w.dim());
                j.addProperty("x", w.x()); j.addProperty("y", w.y()); j.addProperty("z", w.z());
                wp.add(j);
            }
            o.add("enabled", en); o.add("options", op); o.add("waypoints", wp);
            o.addProperty("skinEnabled", skinEnabled);
            o.addProperty("skinSlim", skinSlim);
            Files.writeString(FILE, new GsonBuilder().setPrettyPrinting().create().toJson(o));
        } catch (Exception ignored) { }
    }
}
