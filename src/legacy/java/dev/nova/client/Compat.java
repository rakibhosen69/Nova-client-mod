package dev.nova.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;

/** Parts of the Minecraft API that differ between versions (this copy: 1.21 - 1.21.8). */
public final class Compat {
    private static final Identifier FONT = Identifier.of("novaclient", "inter");
    public static net.minecraft.text.Text label(String s) {
        return net.minecraft.text.Text.literal(s).styled(st -> st.withFont(FONT));
    }

    public static KeyBinding newKey(String name, int key) {
        return new KeyBinding(name, InputUtil.Type.KEYSYM, key, "key.categories.novaclient");
    }

    public static SkinTextures skin(SkinTextures o, Identifier id, boolean slim) {
        return new SkinTextures(id, null, o.capeTexture(), o.elytraTexture(),
                slim ? SkinTextures.Model.SLIM : SkinTextures.Model.WIDE, true);
    }

    public static void setHitboxes(boolean on) {
        MinecraftClient.getInstance().getEntityRenderDispatcher().setRenderHitboxes(on);
    }
}
