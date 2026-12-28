package dev.nova.client;

import com.google.gson.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Constructor;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;
import java.util.function.Supplier;

/**
 * Looks up skins (player name or PNG link) and applies them to the local player.
 * Image work uses plain Java (ImageIO), so it behaves the same on every Minecraft version.
 */
public final class SkinManager {
    public static final Identifier ACTIVE = Identifier.of("novaclient", "active_skin");
    public static final Identifier PREVIEW = Identifier.of("novaclient", "preview_skin");
    private static boolean hasActive = false;
    public static BufferedImage activeImg;
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    public static final class Fetched {
        public final String name;
        public final BufferedImage img; // always 64x64
        public boolean slim;
        Fetched(String name, BufferedImage img, boolean slim) { this.name = name; this.img = img; this.slim = slim; }
    }

    public static SkinTextures override(SkinTextures o) {
        if (!hasActive || !NovaConfig.skinEnabled) return null;
        return Compat.skin(o, ACTIVE, NovaConfig.skinSlim);
    }

    public static boolean hasActive() { return hasActive; }

    // ---------- network (call OFF the render thread) ----------
    private static byte[] getBytes(String url) throws Exception {
        HttpRequest r = HttpRequest.newBuilder(URI.create(url)).header("User-Agent", "NovaClient/2.0").build();
        HttpResponse<byte[]> res = HTTP.send(r, HttpResponse.BodyHandlers.ofByteArray());
        if (res.statusCode() == 404 || res.statusCode() == 204) throw new Exception("Player not found");
        if (res.statusCode() != 200) throw new Exception("HTTP " + res.statusCode());
        return res.body();
    }

    private static JsonObject getJson(String url) throws Exception {
        return JsonParser.parseString(new String(getBytes(url), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    public static Fetched fetch(String query) throws Exception {
        query = query.trim();
        if (query.startsWith("http://") || query.startsWith("https://")) {
            return new Fetched("custom skin", normalize(ImageIO.read(new ByteArrayInputStream(getBytes(query)))), false);
        }
        String enc = URLEncoder.encode(query, StandardCharsets.UTF_8);
        JsonObject prof = getJson("https://api.mojang.com/users/profiles/minecraft/" + enc);
        String id = prof.get("id").getAsString();
        JsonObject sess = getJson("https://sessionserver.mojang.com/session/minecraft/profile/" + id);
        for (JsonElement p : sess.getAsJsonArray("properties")) {
            JsonObject po = p.getAsJsonObject();
            if (!po.get("name").getAsString().equals("textures")) continue;
            String json = new String(Base64.getDecoder().decode(po.get("value").getAsString()), StandardCharsets.UTF_8);
            JsonObject skin = JsonParser.parseString(json).getAsJsonObject()
                    .getAsJsonObject("textures").getAsJsonObject("SKIN");
            boolean slim = skin.has("metadata") && skin.getAsJsonObject("metadata").has("model")
                    && skin.getAsJsonObject("metadata").get("model").getAsString().equals("slim");
            BufferedImage img = normalize(ImageIO.read(new ByteArrayInputStream(getBytes(skin.get("url").getAsString()))));
            return new Fetched(prof.get("name").getAsString(), img, slim);
        }
        throw new Exception("That player has no skin");
    }

    // ---------- image helpers (plain Java) ----------
    /** Turns any 64x64 or old 64x32 skin into a 64x64 ARGB image. */
    static BufferedImage normalize(BufferedImage src) throws Exception {
        if (src == null || src.getWidth() != 64 || (src.getHeight() != 64 && src.getHeight() != 32))
            throw new Exception("Unsupported skin size");
        BufferedImage out = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 64; x++) for (int y = 0; y < src.getHeight(); y++) out.setRGB(x, y, src.getRGB(x, y));
        if (src.getHeight() == 32) {
            for (int x = 0; x < 64; x++) for (int y = 0; y < 32; y++) {          // old skins have no transparency
                boolean hatLayer = x >= 32 && y < 16;
                if (!hatLayer) out.setRGB(x, y, out.getRGB(x, y) | 0xFF000000);
            }
            flip(out, 4, 16, 20, 48, 4, 4);  flip(out, 8, 16, 24, 48, 4, 4);   // left leg from right leg
            flip(out, 8, 20, 16, 52, 4, 12); flip(out, 4, 20, 20, 52, 4, 12);
            flip(out, 0, 20, 24, 52, 4, 12); flip(out, 12, 20, 28, 52, 4, 12);
            flip(out, 44, 16, 36, 48, 4, 4); flip(out, 48, 16, 40, 48, 4, 4);  // left arm from right arm
            flip(out, 48, 20, 32, 52, 4, 12); flip(out, 44, 20, 36, 52, 4, 12);
            flip(out, 40, 20, 40, 52, 4, 12); flip(out, 52, 20, 44, 52, 4, 12);
        }
        return out;
    }

    private static void flip(BufferedImage im, int sx, int sy, int dx, int dy, int w, int h) {
        for (int i = 0; i < w; i++) for (int j = 0; j < h; j++) im.setRGB(dx + (w - 1 - i), dy + j, im.getRGB(sx + i, sy + j));
    }

    private static byte[] png(BufferedImage img) throws Exception {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        ImageIO.write(img, "png", b);
        return b.toByteArray();
    }

    // ---------- textures (call ON the render thread) ----------
    private static AbstractTexture makeTexture(NativeImage img) throws Exception {
        for (Constructor<?> c : NativeImageBackedTexture.class.getConstructors()) {   // constructor changed in some versions
            Class<?>[] p = c.getParameterTypes();
            if (p.length == 1 && p[0] == NativeImage.class) return (AbstractTexture) c.newInstance(img);
        }
        for (Constructor<?> c : NativeImageBackedTexture.class.getConstructors()) {
            Class<?>[] p = c.getParameterTypes();
            if (p.length == 2 && p[1] == NativeImage.class) {
                if (p[0] == String.class) return (AbstractTexture) c.newInstance("novaclient", img);
                if (p[0] == Supplier.class) return (AbstractTexture) c.newInstance((Supplier<String>) () -> "novaclient", img);
            }
        }
        throw new IllegalStateException("No usable NativeImageBackedTexture constructor");
    }

    private static void register(Identifier id, BufferedImage img) throws Exception {
        NativeImage ni = NativeImage.read(new ByteArrayInputStream(png(img)));
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, makeTexture(ni));
    }

    public static void preview(Fetched f) throws Exception { register(PREVIEW, f.img); }

    public static void apply(Fetched f) throws Exception {
        register(ACTIVE, f.img);
        activeImg = f.img;
        Files.write(NovaConfig.skinFile(), png(f.img));
        hasActive = true;
        NovaConfig.skinEnabled = true;
        NovaConfig.skinSlim = f.slim;
        NovaConfig.save();
    }

    public static void reset() {
        NovaConfig.skinEnabled = false;
        NovaConfig.save();
    }

    public static void loadSaved() {
        try {
            if (!Files.exists(NovaConfig.skinFile())) return;
            BufferedImage img = normalize(ImageIO.read(NovaConfig.skinFile().toFile()));
            register(ACTIVE, img);
            activeImg = img;
            hasActive = true;
        } catch (Exception ignored) { }
    }
}
