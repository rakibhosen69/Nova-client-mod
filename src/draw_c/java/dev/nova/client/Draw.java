package dev.nova.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import net.minecraft.client.gl.RenderPipelines;

public final class Draw {
    public static void image(DrawContext c, String name, int x, int y, int w, int h) {
        Identifier id = Identifier.of("novaclient", "textures/" + name + ".png");
        c.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, w, h);
    }
    public static void push(DrawContext c, int x, int y, float s) { c.getMatrices().pushMatrix(); c.getMatrices().translate((float) x, (float) y); c.getMatrices().scale(s, s); }
    public static void pop(DrawContext c) { c.getMatrices().popMatrix(); }
}
