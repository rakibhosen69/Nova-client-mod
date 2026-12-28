package dev.nova.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.*;

/** Right Shift menu: tabs, search, cards, per-module settings. */
public class NovaMenuScreen extends NovaScreen {
    private final Screen parent;
    private static Mods.Cat tab = Mods.Cat.HUD;
    private int page, px, py;
    private String query = "";
    private Mods.M picked;
    private TextFieldWidget search;
    private boolean keyWas = true;

    public NovaMenuScreen() { this(null); }
    public NovaMenuScreen(Screen parent) { super("Nova Client"); this.parent = parent; }

    @Override protected void init() {
        super.init();
        keyWas = true;
        px = width / 2 - 160; py = height / 2 - 115;
        search = new TextFieldWidget(textRenderer, px + 210, py + 8, 80, 16, Text.literal("Search"));
        search.setText(query);
        search.setChangedListener(s -> { query = s; page = 0; });
        addDrawableChild(search);
    }

    @Override public void close() { client.setScreen(parent); }

    @Override public void renderBackground(DrawContext c, int mx, int my, float d) {
        if (client.world == null) backdrop(c);
        c.fill(px, py, px + 320, py + 230, 0xEE141A22);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        boolean key = Features.physical(client, NovaClient.MENU);
        if (key && !keyWas && !search.isFocused()) { close(); return; }
        keyWas = key;
        search.visible = picked == null;
        if (!click(mx, my)) return;
        super.render(c, mx, my, delta);
        c.drawTextWithShadow(textRenderer, "\u25C6 Nova Client", px + 10, py + 12, GOLD);
        if (picked != null) { settings(c, mx, my); return; }

        button(c, px + 130, py + 8, 72, 16, SOFT, "Edit HUD", WHITE, mx, my, () -> client.setScreen(new HudEditScreen(this)));
        button(c, px + 294, py + 8, 16, 16, SOFT, "x", WHITE, mx, my, this::close);
        int tx = px + 10;
        for (Mods.Cat cat : Mods.Cat.values()) {
            button(c, tx, py + 30, 70, 18, cat == tab ? GOLD : SOFT, cat.name(), cat == tab ? INK : WHITE, mx, my, () -> { tab = cat; page = 0; });
            tx += 74;
        }
        List<Mods.M> list = new ArrayList<>();
        String q = query.toLowerCase(Locale.ROOT);
        for (Mods.M m : Mods.ALL) if (m.cat == tab && m.name.toLowerCase(Locale.ROOT).contains(q)) list.add(m);
        int pages = Math.max(1, (list.size() + 8) / 9);
        page = Math.min(page, pages - 1);
        for (int i = page * 9; i < Math.min(list.size(), page * 9 + 9); i++) {
            Mods.M m = list.get(i);
            int x = px + 10 + (i % 3) * 101, y = py + 54 + (i % 9 / 3) * 50;
            boolean skin = m.name.equals("Skin Changer"), on = skin ? NovaConfig.skinEnabled : m.on();
            button(c, x, y, 98, 28, SOFT, m.name, WHITE, mx, my, () -> picked = m);
            button(c, x, y + 29, 98, 16, on ? GOLD : 0xFF10141A, on ? "ON" : "OFF", on ? INK : 0xFFC3C9D1, mx, my, () -> {
                if (skin) { NovaConfig.skinEnabled = !on; NovaConfig.save(); } else m.toggle();
            });
        }
        button(c, px + 10, py + 208, 20, 16, SOFT, "<", WHITE, mx, my, () -> page = (page + pages - 1) % pages);
        button(c, px + 60, py + 208, 20, 16, SOFT, ">", WHITE, mx, my, () -> page = (page + 1) % pages);
        c.drawTextWithShadow(textRenderer, (page + 1) + "/" + pages, px + 36, py + 212, WHITE);
        c.drawTextWithShadow(textRenderer, "Click a name for settings", px + 96, py + 212, 0xFF8A9099);
    }

    private void settings(DrawContext c, int mx, int my) {
        String n = picked.name;
        c.drawTextWithShadow(textRenderer, n + " settings", px + 70, py + 40, WHITE);
        int x = px + 70, y = py + 58;
        if (HudStyle.ALL.contains(n)) {
            x = px + 10;
            button(c, x, y, 148, 20, SOFT, "Size: " + HudStyle.get(n + ".size", 100) + "%", WHITE, mx, my, () -> HudStyle.step(n + ".size", 100, 25, 50, 200));
            button(c, x + 152, y, 148, 20, SOFT, "Opacity: " + HudStyle.opacity(n) + "%", WHITE, mx, my, () -> HudStyle.step(n + ".op", 100, 20, 20, 100));
            if (!n.equals("Armor HUD")) {
                button(c, x, y + 24, 148, 20, SOFT, "Color: " + HudStyle.COLOR_NAMES[Math.floorMod(HudStyle.get(n + ".color", 0), 5)], HudStyle.color(n) | 0xFF000000, mx, my, () -> HudStyle.cycle(n + ".color", 5));
                button(c, x + 152, y + 24, 148, 20, SOFT, "Rainbow: " + (HudStyle.get(n + ".rainbow", 0) == 1 ? "ON" : "OFF"), WHITE, mx, my, () -> HudStyle.cycle(n + ".rainbow", 2));
            }
            if (HudStyle.TEXT.contains(n)) {
                button(c, x, y + 48, 148, 20, SOFT, "Background: " + (HudStyle.get(n + ".nobg", 0) == 0 ? "ON" : "OFF"), WHITE, mx, my, () -> HudStyle.cycle(n + ".nobg", 2));
                button(c, x + 152, y + 48, 148, 20, SOFT, "Text shadow: " + (HudStyle.get(n + ".flat", 0) == 0 ? "ON" : "OFF"), WHITE, mx, my, () -> HudStyle.cycle(n + ".flat", 2));
            }
            x = px + 70;
            y += 72;
        }
        if (picked.optText() != null) { button(c, x, y, 180, 20, SOFT, "Mode: " + picked.optText(), WHITE, mx, my, picked::cycle); y += 24; }
        if (n.equals("Skin Changer")) button(c, x, y, 180, 20, SOFT, "Choose skin", WHITE, mx, my, () -> client.setScreen(new SkinScreen(this)));
        if (n.equals("Waypoints")) button(c, x, y, 180, 20, SOFT, "Add waypoint here", WHITE, mx, my, () -> Features.addWaypoint(client));
        button(c, x, py + 196, 180, 20, GOLD, "Done", INK, mx, my, () -> picked = null);
    }
}
