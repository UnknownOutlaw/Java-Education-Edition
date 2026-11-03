package edu.chemistry.client.photo;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import edu.chemistry.EduMod;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.ResourceLocation;

/**
 * The pictures in your portfolio. Like Education, they're kept on your own computer, per world: in
 * {@code .minecraft/edu_portfolio/<world>/} as PNG files plus an index with their captions, in the order taken.
 */
public final class PortfolioStore {
    public static final class Photo {
        public final String id;
        public String caption;
        public final long time;

        Photo(String id, String caption, long time) {
            this.id = id;
            this.caption = caption;
            this.time = time;
        }
    }

    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();
    private static final Map<String, int[]> SIZES = new HashMap<>();
    /** pictures are loaded for screens at most this many pixels across (the file keeps its full size for export) */
    private static final int DISPLAY_MAX = 512;

    private final Path dir;
    private final List<Photo> photos = new ArrayList<>();

    private PortfolioStore(Path dir) {
        this.dir = dir;
        this.load();
    }

    /** the portfolio for the world you're playing in */
    public static PortfolioStore current() {
        Minecraft mc = Minecraft.getMinecraft();
        String key = "default";
        IntegratedServer sp = mc.getIntegratedServer();
        if (sp != null) {
            key = "world-" + sp.getFolderName();
        } else if (mc.getCurrentServerData() != null) {
            key = "server-" + mc.getCurrentServerData().serverIP;
        }
        key = key.replaceAll("[^A-Za-z0-9._-]", "_");
        return new PortfolioStore(mc.gameDir.toPath().resolve("edu_portfolio").resolve(key));
    }

    public List<Photo> photos() {
        return this.photos;
    }

    private Path index() {
        return this.dir.resolve("portfolio.json");
    }

    public Path file(String id) {
        return this.dir.resolve(id + ".png");
    }

    private void load() {
        this.photos.clear();
        try {
            if (!Files.exists(this.index())) return;
            String json = new String(Files.readAllBytes(this.index()), StandardCharsets.UTF_8);
            JsonArray a = new JsonParser().parse(json).getAsJsonArray();
            for (JsonElement e : a) {
                JsonObject o = e.getAsJsonObject();
                String id = o.get("id").getAsString();
                if (!Files.exists(this.file(id))) continue;
                this.photos.add(new Photo(id, o.has("caption") ? o.get("caption").getAsString() : "", o.has("time") ? o.get("time").getAsLong() : 0L));
            }
        } catch (IOException | RuntimeException e) {
            EduMod.LOG.warn("Couldn't read the portfolio in {}", this.dir, e);
        }
    }

    public void save() {
        JsonArray a = new JsonArray();
        for (Photo p : this.photos) {
            JsonObject o = new JsonObject();
            o.addProperty("id", p.id);
            o.addProperty("caption", p.caption);
            o.addProperty("time", p.time);
            a.add(o);
        }
        try {
            Files.createDirectories(this.dir);
            Files.write(this.index(), a.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            EduMod.LOG.warn("Couldn't save the portfolio in {}", this.dir, e);
        }
    }

    private static String newId() {
        return "photo-" + new SimpleDateFormat("yyyyMMdd-HHmmss-SSS").format(new Date());
    }

    /** Adds a picture. */
    public Photo add(BufferedImage image, String caption) {
        String id = newId();
        try {
            Files.createDirectories(this.dir);
            ImageIO.write(image, "png", this.file(id).toFile());
        } catch (IOException e) {
            EduMod.LOG.warn("Couldn't save a picture", e);
            return null;
        }
        Photo p = new Photo(id, caption, System.currentTimeMillis());
        this.photos.add(p);
        this.save();
        return p;
    }

    /** Adds a picture from PNG or JPEG bytes (a photo item being put into the portfolio). */
    public Photo add(byte[] bytes, String caption) {
        String id = newId();
        try {
            Files.createDirectories(this.dir);
            byte[] file;
            try {
                file = PhotoCodec.toPng(bytes);
            } catch (IOException e) {
                file = bytes;
            }
            Files.write(this.file(id), file);
        } catch (IOException e) {
            return null;
        }
        Photo p = new Photo(id, caption, System.currentTimeMillis());
        this.photos.add(p);
        this.save();
        return p;
    }

    public void remove(Photo p) {
        this.photos.remove(p);
        try {
            Files.deleteIfExists(this.file(p.id));
        } catch (IOException ignored) {
            // leave the file
        }
        ResourceLocation tex = TEXTURES.remove(this.dir + "/" + p.id);
        if (tex != null) Minecraft.getMinecraft().getTextureManager().deleteTexture(tex);
        this.save();
    }

    public byte[] bytes(Photo p) throws IOException {
        return Files.readAllBytes(this.file(p.id));
    }

    /** the picture as a texture for drawing in screens (loaded once) */
    public ResourceLocation texture(Photo p) {
        String key = this.dir + "/" + p.id;
        ResourceLocation tex = TEXTURES.get(key);
        if (tex != null) return tex;
        try {
            return register(key, Files.readAllBytes(this.file(p.id)));
        } catch (IOException e) {
            return null;
        }
    }

    public static int[] size(ResourceLocation tex) {
        int[] s = tex == null ? null : SIZES.get(tex.toString());
        return s == null ? new int[] {16, 9} : s;
    }

    /** registers picture bytes as a texture under {@code key} (reused if it already exists) */
    public static ResourceLocation register(String key, byte[] bytes) {
        ResourceLocation tex = TEXTURES.get(key);
        if (tex != null) return tex;
        try {
            return register(key, PhotoCodec.scaled(PhotoCodec.decode(bytes), DISPLAY_MAX));
        } catch (IOException e) {
            return null;
        }
    }

    public static ResourceLocation register(String key, BufferedImage img) {
        ResourceLocation tex = TEXTURES.get(key);
        if (tex != null) return tex;
        tex = Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation("edu_portfolio", new DynamicTexture(img));
        SIZES.put(tex.toString(), new int[] {img.getWidth(), img.getHeight()});
        TEXTURES.put(key, tex);
        return tex;
    }
}
