package dev.nova.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;

public class NovaTitleScreen extends NovaScreen {
    private static final String[][] SERVERS = {{"MazerClub", "mazerclub.net"}, {"Hypixel", "mc.hypixel.net"},
            {"CubeCraft", "play.cubecraft.net"}, {"Wynncraft", "play.wynncraft.com"}, {"MCC Island", "play.mccisland.net"}};
    private boolean soon, list;
    private long opened;

    public NovaTitleScreen() { super("Nova Client"); }

    @Override protected void init() { super.init(); opened = System.currentTimeMillis(); }
    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public void renderBackground(DrawContext c, int mx, int my, float d) { backdrop(c); }

    private void join(String name, String address) {
        ConnectScreen.connect(this, client, ServerAddress.parse(address),
                new ServerInfo(name, address, ServerInfo.ServerType.OTHER), false, null);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        if (!click(mx, my)) return;
        backdrop(c);
        if (list) {
            int x = width / 2 - 140, top = height / 2 - 100;
            c.fill(x, top, x + 280, top + 200, 0xF010161E);
            c.drawCenteredTextWithShadow(textRenderer, Compat.label("Popular servers"), width / 2, top + 7, WHITE);
            for (int i = 0; i < SERVERS.length; i++) {
                String[] sv = SERVERS[i];
                int y = top + 22 + i * 30;
                Draw.image(c, "server" + i, x + 8, y, 46, 26);
                c.drawTextWithShadow(textRenderer, Compat.label(sv[0]), x + 62, y + 3, WHITE);
                c.drawTextWithShadow(textRenderer, Compat.label(sv[1]), x + 62, y + 15, 0xFF8A9099);
                button(c, x + 222, y + 3, 50, 20, GOLD, "Play", INK, mx, my, () -> join(sv[0], sv[1]));
            }
            button(c, x + 90, top + 176, 100, 20, SOFT, "Close", WHITE, mx, my, () -> list = false);
            return;
        }
        float k = Math.min(1f, (System.currentTimeMillis() - opened) / 400f);
        int x = width / 2 - 100, y = height / 2 - 30 + (int) ((1 - k) * (1 - k) * 20);
        Draw.image(c, "logo", width / 2 - 22, y - 66, 44, 44);
        c.drawCenteredTextWithShadow(textRenderer, Compat.label("N O V A   C L I E N T"), width / 2, y - 16, WHITE);
        button(c, x, y, 200, 22, DARK, "Singleplayer", WHITE, mx, my, () -> client.setScreen(new SelectWorldScreen(this)));
        button(c, x, y + 26, 200, 22, DARK, "Multiplayer", WHITE, mx, my, () -> client.setScreen(new MultiplayerScreen(this)));
        button(c, x, y + 52, 98, 22, DARK, "Discover", WHITE, mx, my, () -> list = true);
        button(c, x + 102, y + 52, 98, 22, DARK, soon ? "Coming soon" : "Cosmetics", WHITE, mx, my, () -> soon = !soon);
        button(c, 8, 8, 70, 20, DARK, "Edit HUD", WHITE, mx, my, () -> client.setScreen(new HudEditScreen(this)));
        c.drawTextWithShadow(textRenderer, client.getSession().getUsername(), 8, height - 14, WHITE);
        button(c, width - 128, 8, 50, 20, DARK, "Mods", WHITE, mx, my, () -> client.setScreen(new NovaMenuScreen(this)));
        button(c, width - 74, 8, 66, 20, DARK, "Settings", WHITE, mx, my, () -> client.setScreen(new OptionsScreen(this, client.options)));
        button(c, width / 2 - 55, height - 30, 110, 22, DARK, "Quit Game", WHITE, mx, my, client::scheduleStop);
    }
}
