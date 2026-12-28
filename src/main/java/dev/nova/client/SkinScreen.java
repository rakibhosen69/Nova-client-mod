package dev.nova.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.awt.image.BufferedImage;
import java.util.concurrent.CompletableFuture;

/** Skin changer: search any player name (or paste a PNG link), preview it, apply it. */
public class SkinScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget field;
    private ButtonWidget slimBtn;
    private String status = "Type any player name, then press Search";
    private SkinManager.Fetched found;
    private boolean searching, enterWas = true;
    private int x0, y0;

    public SkinScreen(Screen parent) {
        super(Text.literal("Skin Changer"));
        this.parent = parent;
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    protected void init() {
        x0 = width / 2 - 150;
        y0 = height / 2 - 100;
        field = new TextFieldWidget(textRenderer, x0 + 10, y0 + 28, 220, 20, Text.literal("Search"));
        field.setMaxLength(256);
        field.setSuggestion("Player name or skin PNG link");
        field.setChangedListener(s -> field.setSuggestion(s.isEmpty() ? "Player name or skin PNG link" : ""));
        addDrawableChild(field);
        setInitialFocus(field);
        addDrawableChild(ButtonWidget.builder(Text.literal("Search"), b -> search()).dimensions(x0 + 236, y0 + 28, 54, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Apply skin"), b -> apply()).dimensions(x0 + 140, y0 + 80, 150, 20).build());
        slimBtn = addDrawableChild(ButtonWidget.builder(Text.literal(slimText()), b -> {
            if (found != null) found.slim = !found.slim;
            else NovaConfig.skinSlim = !NovaConfig.skinSlim;
            NovaConfig.save();
            b.setMessage(Text.literal(slimText()));
        }).dimensions(x0 + 140, y0 + 106, 150, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Remove custom skin"), b -> {
            SkinManager.reset();
            status = "Custom skin removed";
        }).dimensions(x0 + 140, y0 + 132, 150, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> close()).dimensions(x0 + 140, y0 + 158, 150, 20).build());
    }

    private String slimText() {
        boolean s = found != null ? found.slim : NovaConfig.skinSlim;
        return "Arms: " + (s ? "Slim" : "Classic");
    }

    private void search() {
        String q = field.getText().trim();
        if (q.isEmpty() || searching) return;
        searching = true;
        status = "Searching...";
        CompletableFuture.supplyAsync(() -> {
            try { return SkinManager.fetch(q); } catch (Exception e) { throw new RuntimeException(e.getMessage()); }
        }).whenComplete((f, ex) -> client.execute(() -> {
            searching = false;
            if (ex != null) {
                String m = String.valueOf(ex.getMessage());
                status = "Not found: " + m.replace("java.lang.Exception: ", "");
                return;
            }
            try {
                SkinManager.preview(f);
                found = f;
                slimBtn.setMessage(Text.literal(slimText()));
                status = "Found: " + f.name + "  (press Apply)";
            } catch (Exception e) {
                status = "Bad skin image";
            }
        }));
    }

    private void apply() {
        if (found == null) { status = "Search a skin first"; return; }
        try {
            SkinManager.apply(found);
            status = "Applied! (only you can see it)";
        } catch (Exception e) {
            status = "Couldn't apply skin";
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(0, 0, width, height, 0xA0000000);
        ctx.fill(x0 - 1, y0 - 1, x0 + 301, y0 + 191, 0xFF2A2E35);
        ctx.fill(x0, y0, x0 + 300, y0 + 190, 0xF0101216);
        ctx.fill(x0 + 10, y0 + 70, x0 + 120, y0 + 180, 0xFF181B20);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long win = MinecraftClient.getInstance().getWindow().getHandle();
        boolean enter = GLFW.glfwGetKey(win, GLFW.GLFW_KEY_ENTER) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(win, GLFW.GLFW_KEY_KP_ENTER) == GLFW.GLFW_PRESS;
        if (enter && !enterWas && field.isFocused()) search();
        enterWas = enter;

        super.render(ctx, mx, my, delta);
        ctx.drawTextWithShadow(textRenderer, "\u25C6", x0 + 10, y0 + 10, 0xFFE8801F);
        ctx.drawTextWithShadow(textRenderer, "SKIN CHANGER", x0 + 22, y0 + 10, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, status, x0 + 10, y0 + 54, 0xFF8A9099);
        BufferedImage img = found != null ? found.img : (NovaConfig.skinEnabled ? SkinManager.activeImg : null);
        if (img != null) figure(ctx, img, x0 + 39, y0 + 76, 3);
    }

    /** Front view of a skin (head, body, arms, legs), drawn pixel by pixel from the 64x64 image. */
    private void figure(DrawContext c, BufferedImage im, int x, int y, int s) {
        int[][] parts = { // source x,y,w,h  ->  position in the figure (in skin pixels)
                {8, 8, 8, 8, 4, 0}, {20, 20, 8, 12, 4, 8}, {44, 20, 4, 12, 0, 8}, {36, 52, 4, 12, 12, 8},
                {4, 20, 4, 12, 4, 20}, {20, 52, 4, 12, 8, 20}, {40, 8, 8, 8, 4, 0}}; // last one = hat layer
        for (int[] p : parts) {
            for (int i = 0; i < p[2]; i++) for (int j = 0; j < p[3]; j++) {
                int argb = im.getRGB(p[0] + i, p[1] + j);
                if ((argb >>> 24) == 0) continue;
                int px = x + (p[4] + i) * s, py = y + (p[5] + j) * s;
                c.fill(px, py, px + s, py + s, argb);
            }
        }
    }

    @Override
    public void close() { client.setScreen(parent); }
}
