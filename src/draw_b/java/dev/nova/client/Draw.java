package dev.nova.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.RenderLayer;

public final class Draw {
    public static void image(DrawContext c, String name, int x, int y, int w, int h) {
        Identifier id = Identifier.of("novaclient", "textures/" + name + ".png");
        c.drawTexture(RenderLayer::getGuiTextured, id, x, y, 0f, 0f, w, h, w, h);
    }
    public static void push(DrawContext c, int x, int y, float s) { c.getMatrices().push(); c.getMatrices().translate(x, y, 0); c.getMatrices().scale(s, s, 1); }
    public static void pop(DrawContext c) { c.getMatrices().pop(); }
}
