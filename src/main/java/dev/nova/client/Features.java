package dev.nova.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.*;

/** All per-tick logic of the modules (the drawing is in Hud). */
public final class Features {
    public static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    public static double speed, tps = 20;
    public static int combo;

    private static final boolean[] DOWN = new boolean[2];
    private static double lx, lz;
    private static long lastHit, lastGg, prevT = Long.MIN_VALUE, syncT;
    private static int prevHurt, syncN, savedFov = -1;
    private static boolean sneakState, sneakWas, zoomOn, fbOn, hitboxOn;
    private static final long[] TIMES = {1000, 6000, 12500, 14000, 18000};
    private static final int ZOOM_FOV = 30;

    static boolean physical(MinecraftClient mc, KeyBinding kb) {
        InputUtil.Key k = InputUtil.fromTranslationKey(kb.getBoundKeyTranslationKey());
        long w = mc.getWindow().getHandle();
        return switch (k.getCategory()) {
            case KEYSYM -> GLFW.glfwGetKey(w, k.getCode()) == GLFW.GLFW_PRESS;
            case MOUSE -> GLFW.glfwGetMouseButton(w, k.getCode()) == GLFW.GLFW_PRESS;
            default -> false;
        };
    }

    public static void onAttack() { combo++; lastHit = System.currentTimeMillis(); }

    public static void addWaypoint(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        String dim = mc.world.getRegistryKey().getValue().toString();
        NovaConfig.WAYPOINTS.add(new NovaConfig.Waypoint("WP " + (NovaConfig.WAYPOINTS.size() + 1), dim,
                mc.player.getX(), mc.player.getY(), mc.player.getZ()));
        NovaConfig.save();
        Notify.push("Waypoint added");
    }

    public static void clearWaypoints() {
        NovaConfig.WAYPOINTS.clear();
        NovaConfig.save();
        Notify.push("Waypoints cleared");
    }

    public static void onMessage(String raw) {
        if (!Mods.on("Auto GG")) return;
        String s = raw.toLowerCase(Locale.ROOT);
        boolean win = s.contains("winner") || s.contains("you won") || s.contains("victory") || s.contains("has won the game")
                || s.contains("game over") || s.contains("1st killer") || s.contains("you have won");
        long now = System.currentTimeMillis();
        if (!win || now - lastGg < 15000) return;
        lastGg = now;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.networkHandler.sendChatMessage("gg");
            Notify.push("Auto GG sent");
        }
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) {
            if (zoomOn && savedFov > 0) mc.options.getFov().setValue(savedFov); // don't leave FOV stuck after leaving a world
            zoomOn = false; Freelook.active = false; return;
        }
        long now = System.currentTimeMillis(), win = mc.getWindow().getHandle();

        // click counter (CPS)
        if (mc.currentScreen == null) {
            for (int b = 0; b < 2; b++) {
                boolean d = GLFW.glfwGetMouseButton(win, b) == GLFW.GLFW_PRESS;
                if (d && !DOWN[b]) (b == 0 ? LEFT : RIGHT).addLast(now);
                DOWN[b] = d;
            }
        }
        while (!LEFT.isEmpty() && now - LEFT.peekFirst() > 1000) LEFT.pollFirst();
        while (!RIGHT.isEmpty() && now - RIGHT.peekFirst() > 1000) RIGHT.pollFirst();

        // speed (blocks per second, smoothed)
        double dx = mc.player.getX() - lx, dz = mc.player.getZ() - lz;
        lx = mc.player.getX(); lz = mc.player.getZ();
        speed = speed * 0.8 + Math.sqrt(dx * dx + dz * dz) * 20 * 0.2;

        // combo: resets when you get hurt or stop hitting for 3 seconds
        int hurt = mc.player.hurtTime;
        if (hurt > 0 && prevHurt == 0) combo = 0;
        prevHurt = hurt;
        if (combo > 0 && now - lastHit > 3000) combo = 0;

        // server TPS estimate from the world time the server sends every second
        long t = mc.world.getTime();
        syncN++;
        if (prevT == Long.MIN_VALUE) syncT = t;
        else if (t != prevT + 1) {
            tps = MathHelper.clamp(20.0 * (t - syncT) / Math.max(syncN, 1), 0, 20);
            syncT = t; syncN = 0;
        } else if (syncN > 60) { tps = 20; syncT = t; syncN = 0; }
        prevT = t;

        // toggle sprint
        if (Mods.on("Toggle Sprint") && mc.options.forwardKey.isPressed() && !mc.player.isSneaking()
                && !mc.player.horizontalCollision && mc.player.getHungerManager().getFoodLevel() > 6) {
            mc.player.setSprinting(true);
        }

        // toggle sneak
        if (Mods.on("Toggle Sneak")) {
            boolean phys = physical(mc, mc.options.sneakKey);
            if (phys && !sneakWas && mc.currentScreen == null) sneakState = !sneakState;
            sneakWas = phys;
            if (sneakState) mc.options.sneakKey.setPressed(true);
        } else sneakState = false;

        // fullbright (client side night vision)
        if (Mods.on("Fullbright")) {
            StatusEffectInstance cur = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (cur == null || cur.getDuration() < 400)
                mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1000, 0, false, false, false));
            fbOn = true;
        } else if (fbOn) {
            mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            fbOn = false;
        }

        // zoom (hold the key)
        boolean z = Mods.on("Zoom") && NovaClient.ZOOM.isPressed() && mc.currentScreen == null;
        if (z && !zoomOn) { savedFov = mc.options.getFov().getValue(); zoomOn = true; }
        if (z) mc.options.getFov().setValue(ZOOM_FOV);
        if (!z && zoomOn) { if (savedFov > 0) mc.options.getFov().setValue(savedFov); zoomOn = false; }

        // freelook (hold the key)
        boolean f = Mods.on("Freelook") && NovaClient.FREELOOK.isPressed() && mc.currentScreen == null;
        if (f && !Freelook.active) { Freelook.yaw = mc.player.getYaw(); Freelook.pitch = mc.player.getPitch(); }
        Freelook.active = f;

        // time changer
               if (Mods.on("Time Changer")) mc.world.getLevelProperties().setTimeOfDay(TIMES[Math.min(Mods.opt("Time Changer"), TIMES.length - 1)]);
        // hitboxes
        boolean hb = Mods.on("Hitbox");
        if (hb != hitboxOn) {
            try { Compat.setHitboxes(hb); } catch (Throwable ignored) { }
            hitboxOn = hb;
        }

        // waypoint keys
        while (NovaClient.WP_ADD.wasPressed()) if (Mods.on("Waypoints")) addWaypoint(mc);
        while (NovaClient.WP_CLEAR.wasPressed()) if (Mods.on("Waypoints")) clearWaypoints();
    }
}
