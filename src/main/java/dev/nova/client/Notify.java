package dev.nova.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.*;

/** Small pop-up messages at the top of the screen. */
public final class Notify {
    private record N(String text, long until) { }
    private static final List<N> LIST = new ArrayList<>();

    public static void push(String s) {
        if (!Mods.on("Notifications")) return;
        LIST.add(new N(s, System.currentTimeMillis() + 2500));
        if (LIST.size() > 4) LIST.remove(0);
    }

    public static void render(DrawContext ctx, int w) {
        long now = System.currentTimeMillis();
        LIST.removeIf(n -> n.until() < now);
        int y = 16;
        for (N n : LIST) {
            int tw = MinecraftClient.getInstance().textRenderer.getWidth(n.text());
            ctx.fill(w / 2 - tw / 2 - 5, y - 3, w / 2 + tw / 2 + 5, y + 11, 0xAA101216);
            ctx.fill(w / 2 - tw / 2 - 5, y - 3, w / 2 - tw / 2 - 3, y + 11, 0xFFE8801F);
            ctx.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, Text.literal(n.text()), w / 2, y, 0xFFFFFFFF);
            y += 16;
        }
    }
}
