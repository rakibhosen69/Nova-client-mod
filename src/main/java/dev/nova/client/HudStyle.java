package dev.nova.client;

import java.util.*;

/** Position and look of each text HUD module, saved in the existing options map. */
public final class HudStyle {
    public static final List<String> TEXT = List.of("FPS", "CPS", "Coordinates", "Ping", "Clock", "Direction", "Speed",
            "Combo Counter", "Memory", "Server TPS", "Saturation", "Day Counter");
    public static final String[] COLOR_NAMES = {"White", "Gold", "Green", "Aqua", "Red"};
    private static final int[] COLORS = {0xFFFFFFFF, 0xFFF0B45A, 0xFF55FF55, 0xFF55FFFF, 0xFFFF5555};

    public static final List<String> ALL = new ArrayList<>(TEXT);
    static { ALL.add("Armor HUD"); ALL.add("Keystrokes"); }

    public static float size(String n) { return get(n + ".size", 100) / 100f; }
    public static int opacity(String n) { return get(n + ".op", 100); }
    /** Applies the module's opacity to an ARGB colour. */
    public static int fade(String n, int argb) { return ((argb >>> 24) * opacity(n) / 100) << 24 | (argb & 0xFFFFFF); }
    public static void step(String key, int def, int step, int min, int max) {
        int v = get(key, def) + step;
        NovaConfig.OPT.put(key, v > max ? min : v);
        NovaConfig.save();
    }

    public static int get(String key, int def) { return NovaConfig.OPT.getOrDefault(key, def); }
    public static int color(String n) {
        int c = get(n + ".rainbow", 0) == 1 ? 0xFF000000 | java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 3000 / 3000f, 0.7f, 1f)
                : COLORS[Math.floorMod(get(n + ".color", 0), COLORS.length)];
        return fade(n, c);
    }
    public static void cycle(String key, int count) { NovaConfig.OPT.put(key, (get(key, 0) + 1) % count); NovaConfig.save(); }
}
