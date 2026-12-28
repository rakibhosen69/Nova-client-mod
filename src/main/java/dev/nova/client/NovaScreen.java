package dev.nova.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import org.lwjgl.glfw.GLFW;
import java.util.*;

/** Shared buttons. Clicks are read from GLFW so one code works on all 1.21.x versions. */
public abstract class NovaScreen extends Screen {
    private record Hit(int x, int y, int w, int h, Runnable run) {
        boolean in(int mx, int my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }
    protected static final int DARK = 0xD20A0E14, GOLD = 0xFFF0B45A, WHITE = 0xFFFFFFFF, INK = 0xFF0C1A17, SOFT = 0xFF2A323F;
    private final List<Hit> hits = new ArrayList<>();
    private boolean was = true;

    protected NovaScreen(String title) { super(Text.literal(title)); }

    @Override protected void init() { was = true; hits.clear(); }
    @Override public boolean shouldPause() { return false; }

    protected boolean mouseDown() {
        return GLFW.glfwGetMouseButton(MinecraftClient.getInstance().getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
    }

    /** Call first in render(). Returns false if a click moved to another screen. */
    protected boolean click(int mx, int my) {
        boolean down = mouseDown();
        if (down && !was) for (Hit h : hits) if (h.in(mx, my)) { client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1f)); h.run().run(); break; }
        was = down;
        hits.clear();
        return client != null && client.currentScreen == this;
    }

    protected void button(DrawContext c, int x, int y, int w, int h, int color, String label, int text, int mx, int my, Runnable run) {
        Hit hit = new Hit(x, y, w, h, run);
        c.fill(x, y, x + w, y + h, color);
        if (hit.in(mx, my)) c.fill(x, y, x + w, y + h, 0x30FFFFFF);
        c.drawCenteredTextWithShadow(textRenderer, Compat.label(label), x + w / 2, y + (h - 8) / 2, text);
        hits.add(hit);
    }

    /** Slowly panning wallpaper. */
    protected void backdrop(DrawContext c) {
        int w = Math.max((int) (width * 1.3f), (int) (height * 1.3f * 16 / 9)), h = w * 9 / 16;
        double t = System.currentTimeMillis() % 60000 / 60000.0 * Math.PI * 2;
        Draw.image(c, "bg", (int) ((width - w) / 2 + Math.sin(t) * (w - width) / 2), (height - h) / 2, w, h);
        c.fill(0, 0, width, height, 0x40000000);
    }
}
