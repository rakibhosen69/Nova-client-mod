package dev.nova.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** Drag the enabled text modules around. */
public class HudEditScreen extends NovaScreen {
    private final Screen parent;
    private String drag;
    private int dx, dy;
    private boolean prev = true;

    public HudEditScreen(Screen parent) { super("Edit HUD"); this.parent = parent; }

    @Override protected void init() { super.init(); prev = true; drag = null; }
    @Override public void close() { NovaConfig.save(); client.setScreen(parent); }
    @Override public void renderBackground(DrawContext c, int mx, int my, float d) {
        if (client.world == null) backdrop(c);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        if (!click(mx, my)) return;
        renderBackground(c, mx, my, delta);
        boolean down = mouseDown();
        int auto = 4;
        for (String n : HudStyle.ALL) {
            if (!Mods.on(n)) continue;
            boolean armor = n.equals("Armor HUD"), keys = n.equals("Keystrokes");
            float z = HudStyle.size(n);
            int bw = armor ? 48 : keys ? 58 : textRenderer.getWidth(n), bh = armor ? 72 : keys ? 74 : 9;
            int x = HudStyle.get(n + ".x", armor ? width - 56 : 6);
            int y = HudStyle.get(n + ".y", armor ? height - 80 : keys ? height - 86 : auto);
            if (!armor && !keys) auto += 13;
            if (down && !prev && drag == null && mx >= x && mx < x + bw * z && my >= y && my < y + bh * z) {
                drag = n; dx = mx - x; dy = my - y;
            }
            if (down && n.equals(drag)) {
                x = Math.max(0, Math.min(width - (int) (bw * z), mx - dx));
                y = Math.max(0, Math.min(height - (int) (bh * z), my - dy));
                NovaConfig.OPT.put(n + ".x", x);
                NovaConfig.OPT.put(n + ".y", y);
            }
            Draw.push(c, x, y, z);
            c.fill(-3, -2, bw + 3, bh + 1, 0xAA000000);
            c.drawTextWithShadow(textRenderer, n, 0, 0, HudStyle.color(n));
            Draw.pop(c);
        }
        if (!down) drag = null;
        prev = down;
        button(c, width / 2 - 92, height - 28, 90, 20, SOFT, "Reset", WHITE, mx, my, () -> {
            for (String n : HudStyle.ALL) { NovaConfig.OPT.remove(n + ".x"); NovaConfig.OPT.remove(n + ".y"); }
        });
        button(c, width / 2 + 2, height - 28, 90, 20, GOLD, "Done", INK, mx, my, this::close);
    }
}
