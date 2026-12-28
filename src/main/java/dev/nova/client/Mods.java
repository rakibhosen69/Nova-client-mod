package dev.nova.client;

import java.util.*;

/** The list of modules shown in the menu. */
public final class Mods {
    public enum Cat { HUD, RENDER, UTILITY }

    public static final class M {
        public final String name;
        public final Cat cat;
        public final boolean defOn;
        public final String[] opts;

        M(String name, Cat cat, boolean defOn, String... opts) {
            this.name = name; this.cat = cat; this.defOn = defOn; this.opts = opts.length == 0 ? null : opts;
        }

        public boolean on() { return NovaConfig.ENABLED.getOrDefault(name, defOn); }
        public int opt() { return opts == null ? 0 : Math.min(NovaConfig.OPT.getOrDefault(name, 0), opts.length - 1); }
        public String optText() { return opts == null ? null : opts[opt()]; }

        public void cycle() {
            if (opts == null) return;
            NovaConfig.OPT.put(name, (opt() + 1) % opts.length);
            NovaConfig.save();
        }

        public void toggle() {
            NovaConfig.ENABLED.put(name, !on());
            NovaConfig.save();
            Notify.push(name + (on() ? " enabled" : " disabled"));
        }
    }

    public static final List<M> ALL = new ArrayList<>();

    private static void add(String n, Cat c, boolean d, String... o) { ALL.add(new M(n, c, d, o)); }

    static {
        add("FPS", Cat.HUD, true);            add("CPS", Cat.HUD, true);
        add("Coordinates", Cat.HUD, false);   add("Keystrokes", Cat.HUD, false);
        add("Armor HUD", Cat.HUD, false);     add("Potion HUD", Cat.HUD, false);
        add("Ping", Cat.HUD, false);          add("Clock", Cat.HUD, false, "24 hour", "12 hour");
        add("Direction", Cat.HUD, false);     add("Speed", Cat.HUD, false);
        add("Combo Counter", Cat.HUD, false); add("Memory", Cat.HUD, false);
        add("Server TPS", Cat.HUD, false);    add("Saturation", Cat.HUD, false);
        add("Day Counter", Cat.HUD, false);

        add("Fullbright", Cat.RENDER, false); add("Zoom", Cat.RENDER, false);
        add("Freelook", Cat.RENDER, false);   add("Hitbox", Cat.RENDER, false);
        add("Waypoints", Cat.RENDER, false);  add("Crosshair", Cat.RENDER, false, "Cross", "Dot", "Gap cross");
        add("Damage Indicator", Cat.RENDER, false);
        add("Time Changer", Cat.RENDER, false, "Day", "Noon", "Sunset", "Night", "Midnight");
        add("TNT Timer", Cat.RENDER, false);  add("No Hurt Cam", Cat.RENDER, false);
        add("Low Fire", Cat.RENDER, false);   add("No Boss Bar", Cat.RENDER, false);

        add("Toggle Sprint", Cat.UTILITY, false); add("Toggle Sneak", Cat.UTILITY, false);
        add("Auto GG", Cat.UTILITY, false);       add("Shulker Preview", Cat.UTILITY, true);
        add("Notifications", Cat.UTILITY, true);  add("Skin Changer", Cat.UTILITY, true);
    }

    public static boolean on(String n) { for (M m : ALL) if (m.name.equals(n)) return m.on(); return false; }
    public static int opt(String n) { for (M m : ALL) if (m.name.equals(n)) return m.opt(); return 0; }
}
