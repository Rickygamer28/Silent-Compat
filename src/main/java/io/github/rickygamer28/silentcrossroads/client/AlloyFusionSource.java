package io.github.rickygamer28.silentcrossroads.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.MapCodec;
import io.github.rickygamer28.silentcrossroads.SilentCrossroads;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceMetadata;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Builds each Crossroads alloy ingot's texture in game, from its parent metals' own item textures: the alloy takes
 * the shape and shading of its first ingot-shaped parent, recolored so its color flows along the bar through every
 * parent (each shade taken from that parent's own colors, mixed in OKLab), and the parents' signature extras (an ice
 * crystal, a glowing outline, veins, ...) laid on top as they are on the parents. The textures are read from the
 * installed mods when the item atlas is built, so nothing of theirs is copied into this mod. If a parent's texture
 * can't be read, the alloy keeps the texture this mod ships (tools/alloy_art.py). The list of alloys, parent
 * textures and extras is assets/silentcrossroads/alloy_fusion.json (tools/alloys.py writes it).
 */
public final class AlloyFusionSource implements SpriteSource {
    public static final AlloyFusionSource INSTANCE = new AlloyFusionSource();
    public static final SpriteSourceType TYPE = new SpriteSourceType(MapCodec.unit(INSTANCE));
    private static final ResourceLocation DATA = ResourceLocation.fromNamespaceAndPath(SilentCrossroads.MOD_ID, "alloy_fusion.json");

    private AlloyFusionSource() {}

    @Override
    public SpriteSourceType type() {
        return TYPE;
    }

    @Override
    public void run(ResourceManager manager, Output output) {
        Optional<Resource> data = manager.getResource(DATA);
        if (data.isEmpty()) return;
        JsonArray alloys;
        try (InputStreamReader reader = new InputStreamReader(data.get().open(), StandardCharsets.UTF_8)) {
            alloys = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("alloys");
        } catch (Exception e) {
            SilentCrossroads.LOGGER.warn("Silent Crossroads: couldn't read {}: {}", DATA, e.toString());
            return;
        }
        int made = 0;
        for (JsonElement el : alloys) {
            JsonObject alloy = el.getAsJsonObject();
            String id = alloy.get("id").getAsString();
            if (alloy.has("fusion") && !alloy.get("fusion").getAsBoolean()) continue;   // keeps its drawn texture
            List<Parent> parents = new ArrayList<>();
            boolean all = true;
            for (JsonElement p : alloy.getAsJsonArray("parents")) {
                Parent parent = Parent.load(manager, p.getAsJsonObject());
                if (parent == null) {
                    all = false;
                    break;
                }
                parents.add(parent);
            }
            if (!all || parents.isEmpty()) continue;   // the shipped texture stays
            int baseIndex = alloy.has("base") ? alloy.get("base").getAsInt() : -1;
            Parent baseTexture = null;      // a shape and shading that no parent gives, such as the iron ingot's
            if (alloy.has("base_texture")) {
                JsonObject bt = new JsonObject();
                bt.addProperty("texture", alloy.get("base_texture").getAsString());
                baseTexture = Parent.load(manager, bt);
                if (baseTexture == null) continue;
            }
            List<Parent> colors = new ArrayList<>();
            if (alloy.has("colors")) {
                for (JsonElement c : alloy.getAsJsonArray("colors")) colors.add(parents.get(c.getAsInt()));
            }
            if (colors.isEmpty()) colors = parents;
            double maxShade = alloy.has("max_shade") ? alloy.get("max_shade").getAsDouble() : 1.0;
            Set<Parent> details = new HashSet<>(parents);
            if (alloy.has("details")) {
                details.clear();
                for (JsonElement d : alloy.getAsJsonArray("details")) details.add(parents.get(d.getAsInt()));
            }
            Set<Parent> rainbow = new HashSet<>();
            if (alloy.has("rainbow_rim")) {
                for (JsonElement d : alloy.getAsJsonArray("rainbow_rim")) rainbow.add(parents.get(d.getAsInt()));
            }
            int[][] fused;
            try {
                Parent base = baseTexture != null ? baseTexture
                        : baseIndex >= 0 && baseIndex < parents.size() ? parents.get(baseIndex) : null;
                fused = fuse(parents, base, colors, maxShade, details, rainbow);
            } catch (RuntimeException e) {
                SilentCrossroads.LOGGER.warn("Silent Crossroads: couldn't build the {} texture: {}", id, e.toString());
                continue;
            }
            ResourceLocation name = ResourceLocation.fromNamespaceAndPath(SilentCrossroads.MOD_ID, "item/alloy/" + id);
            int size = fused.length;
            output.add(name, loader -> {
                NativeImage image = new NativeImage(size, size, true);
                for (int y = 0; y < size; y++) {
                    for (int x = 0; x < size; x++) image.setPixelRGBA(x, y, toAbgr(fused[y][x]));
                }
                return new SpriteContents(name, new FrameSize(size, size), image, ResourceMetadata.EMPTY);
            });
            made++;
        }
        SilentCrossroads.LOGGER.info("Silent Crossroads: built {} alloy ingot textures from their metals' textures", made);
    }

    // ------------------------------------------------------------------------------------------ the fusion

    /**
     * @param base     the parent giving the shape and shading, or null for the first ingot-shaped one
     * @param colors   the parents the color flows through, in order
     * @param maxShade the brightest shade used (0..1)
     * @param details  the parents whose extras are laid on
     * @param rainbow  parents whose extra becomes an outline running through its colors by hue along the bar
     */
    static int[][] fuse(List<Parent> parents, Parent base, List<Parent> colors, double maxShade, Set<Parent> details,
                        Set<Parent> rainbow) {
        if (base == null) base = firstIngot(parents);
        int n = colors.size(), size = base.size;
        int[][] out = new int[size][size];

        // the base's opaque cells, the rank of each one's brightness, and where it lies along the bar
        List<int[]> cells = new ArrayList<>();
        List<Double> lums = new ArrayList<>();
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (alpha(base.px(x, y)) > 200) {
                    cells.add(new int[]{x, y});
                    lums.add(lum(base.px(x, y)));
                }
            }
        }
        if (cells.isEmpty()) throw new IllegalStateException("empty base texture");
        double[] sorted = lums.stream().mapToDouble(Double::doubleValue).sorted().toArray();
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (int[] c : cells) {
            double a = c[0] - 0.35 * c[1];
            lo = Math.min(lo, a);
            hi = Math.max(hi, a);
        }

        for (int[] c : cells) {
            int x = c[0], y = c[1], basePx = base.px(x, y);
            if (base.detail != null && base.mask.contains(key(x, y))) {    // the base's own extras stay as they are
                out[y][x] = basePx;
                continue;
            }
            double q = rank(sorted, lum(basePx)) * maxShade;
            int color;
            if (n == 1) {
                color = colors.get(0).shade(q);
            } else {
                double t = (hi > lo ? ((x - 0.35 * y) - lo) / (hi - lo) : 0) * (n - 1);
                int k = Math.min((int) t, n - 2);
                double f = t - k;
                f = f * f * (3 - 2 * f);
                color = mix(colors.get(k).shade(q), colors.get(k + 1).shade(q), f);
            }
            out[y][x] = 0xFF000000 | color;
        }

        // the other parents' extras
        for (Parent p : parents) {
            if (p == base || p.detail == null || !details.contains(p)) continue;
            boolean byHue = rainbow.contains(p);
            if (byHue || "rim".equals(p.mode)) {
                int[] rimColors = p.mask.stream().mapToInt(m -> p.px(m % 64, m / 64) & 0xFFFFFF).distinct().boxed()
                        .sorted((a, b) -> byHue ? Double.compare(hue(a), hue(b)) : Double.compare(lum(a), lum(b)))
                        .mapToInt(Integer::intValue).toArray();
                if (!byHue) {      // by brightness every pixel counts, not just each color once
                    rimColors = p.mask.stream().mapToInt(m -> p.px(m % 64, m / 64)).boxed()
                            .sorted((a, b) -> Double.compare(lum(a), lum(b))).mapToInt(Integer::intValue).toArray();
                }
                if (rimColors.length == 0) continue;
                for (int[] c : cells) {
                    int x = c[0], y = c[1];
                    if (edge(base, x, y)) {
                        double q = byHue ? (hi > lo ? ((x - 0.35 * y) - lo) / (hi - lo) : 0)
                                : 0.35 + 0.65 * rank(sorted, lum(base.px(x, y)));
                        out[y][x] = 0xFF000000 | (rimColors[(int) Math.min(rimColors.length - 1, q * (rimColors.length - 1))] & 0xFFFFFF);
                    }
                }
            } else {
                for (int m : p.mask) {
                    int x = m % 64, y = m / 64;
                    if (x >= size || y >= size) continue;
                    if (alpha(base.px(x, y)) > 200 || p.protrude) out[y][x] = 0xFF000000 | (p.px(x, y) & 0xFFFFFF);
                }
                if (p.protrude) {      // the rest of what sticks out: their opaque pixels next to an extra, off the bar
                    for (int y = 0; y < size; y++) {
                        for (int x = 0; x < size; x++) {
                            if (alpha(p.px(x, y)) > 200 && alpha(base.px(x, y)) <= 200 && alpha(out[y][x]) <= 200
                                    && nearMask(p, x, y)) {
                                out[y][x] = 0xFF000000 | (p.px(x, y) & 0xFFFFFF);
                            }
                        }
                    }
                }
            }
        }
        return out;
    }

    private static Parent firstIngot(List<Parent> parents) {
        for (Parent p : parents) if (p.ingot) return p;
        return parents.get(0);
    }

    private static boolean edge(Parent base, int x, int y) {
        int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] o : d) {
            int nx = x + o[0], ny = y + o[1];
            if (nx < 0 || ny < 0 || nx >= base.size || ny >= base.size || alpha(base.px(nx, ny)) <= 200) return true;
        }
        return false;
    }

    private static boolean nearMask(Parent p, int x, int y) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (p.mask.contains(key(x + dx, y + dy))) return true;
            }
        }
        return false;
    }

    private static double rank(double[] sorted, double l) {
        int i = Arrays.binarySearch(sorted, l);
        if (i < 0) i = -i - 1;
        while (i > 0 && sorted[i - 1] == l) i--;
        return sorted.length > 1 ? (double) i / (sorted.length - 1) : 0.5;
    }

    private static int key(int x, int y) {
        return y * 64 + x;
    }

    // ------------------------------------------------------------------------------------------ a parent

    /** One parent metal: its texture (first frame, resized to 16 if it isn't), its colors and its extra. */
    static final class Parent {
        final int size = 16;
        final int[][] pixels;           // ARGB
        final boolean ingot;
        final JsonObject detail;
        final String mode;
        final boolean protrude;
        final Set<Integer> mask = new HashSet<>();
        final int[] ramp;               // its opaque pixels outside the extra, darkest first

        private Parent(int[][] pixels, boolean ingot, JsonObject detail) {
            this.pixels = pixels;
            this.ingot = ingot;
            this.detail = detail;
            this.mode = detail != null && detail.has("mode") ? detail.get("mode").getAsString() : null;
            this.protrude = detail != null && detail.has("protrude") && detail.get("protrude").getAsBoolean();
            if (detail != null) findExtra();
            List<Integer> body = new ArrayList<>();
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    if (alpha(px(x, y)) > 200 && !mask.contains(key(x, y))) body.add(px(x, y));
                }
            }
            if (body.isEmpty()) {
                for (int y = 0; y < size; y++) {
                    for (int x = 0; x < size; x++) if (alpha(px(x, y)) > 200) body.add(px(x, y));
                }
            }
            this.ramp = body.stream().sorted((a, b) -> Double.compare(lum(a), lum(b))).mapToInt(Integer::intValue).toArray();
        }

        int px(int x, int y) {
            return x < 0 || y < 0 || x >= size || y >= size ? 0 : pixels[y][x];
        }

        /** Its color at brightness rank q (0 darkest .. 1 lightest), averaged over a few neighbors. */
        int shade(double q) {
            if (ramp.length == 0) return 0x808080;
            int i = (int) Math.max(0, Math.min(ramp.length - 1, q * (ramp.length - 1)));
            int r = 0, g = 0, b = 0, c = 0;
            for (int j = Math.max(0, i - 1); j <= Math.min(ramp.length - 1, i + 1); j++) {
                r += (ramp[j] >> 16) & 255;
                g += (ramp[j] >> 8) & 255;
                b += ramp[j] & 255;
                c++;
            }
            return ((r / c) << 16) | ((g / c) << 8) | (b / c);
        }

        private void findExtra() {
            JsonArray rules = detail.getAsJsonArray("rules");
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    int c = px(x, y);
                    if (alpha(c) <= 200) continue;
                    double[] hsv = hsv(c);
                    double l = lum(c);
                    for (JsonElement re : rules) {
                        JsonObject r = re.getAsJsonObject();
                        if (r.has("box")) {
                            JsonArray b = r.getAsJsonArray("box");
                            if (x < b.get(0).getAsInt() || y < b.get(1).getAsInt() || x > b.get(2).getAsInt() || y > b.get(3).getAsInt()) {
                                continue;
                            }
                        }
                        if (hsv[1] < num(r, "min_sat") || hsv[2] < num(r, "min_val") || l < num(r, "min_lum")) continue;
                        mask.add(key(x, y));
                        break;
                    }
                }
            }
        }

        static Parent load(ResourceManager manager, JsonObject json) {
            ResourceLocation tex = ResourceLocation.parse(json.get("texture").getAsString());
            ResourceLocation file = SpriteSource.TEXTURE_ID_CONVERTER.idToFile(tex);
            Optional<Resource> res = manager.getResource(file);
            if (res.isEmpty()) return null;
            try (InputStream in = res.get().open(); NativeImage image = NativeImage.read(in)) {
                int w = image.getWidth();
                if (w <= 0 || image.getHeight() < w) return null;
                int[][] px = new int[16][16];
                for (int y = 0; y < 16; y++) {
                    for (int x = 0; x < 16; x++) px[y][x] = fromAbgr(image.getPixelRGBA(x * w / 16, y * w / 16));
                }
                JsonObject detail = json.has("detail") && json.get("detail").isJsonObject() ? json.getAsJsonObject("detail") : null;
                return new Parent(px, !json.has("ingot") || json.get("ingot").getAsBoolean(), detail);
            } catch (Exception e) {
                SilentCrossroads.LOGGER.debug("Silent Crossroads: couldn't read {}: {}", file, e.toString());
                return null;
            }
        }
    }

    private static double num(JsonObject o, String k) {
        return o.has(k) ? o.get(k).getAsDouble() : 0;
    }

    // ------------------------------------------------------------------------------------------ color math

    static int alpha(int argb) {
        return (argb >>> 24) & 255;
    }

    static double lum(int c) {
        return 0.299 * ((c >> 16) & 255) + 0.587 * ((c >> 8) & 255) + 0.114 * (c & 255);
    }

    static double hue(int c) {
        double r = ((c >> 16) & 255) / 255.0, g = ((c >> 8) & 255) / 255.0, b = (c & 255) / 255.0;
        double max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        if (d == 0) return 0;
        double h = max == r ? ((g - b) / d) % 6 : max == g ? (b - r) / d + 2 : (r - g) / d + 4;
        return ((h / 6) % 1 + 1) % 1;
    }

    static double[] hsv(int c) {
        double r = ((c >> 16) & 255) / 255.0, g = ((c >> 8) & 255) / 255.0, b = (c & 255) / 255.0;
        double max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        double s = max == 0 ? 0 : (max - min) / max;
        return new double[]{0, s, max};
    }

    static int fromAbgr(int abgr) {
        int a = (abgr >>> 24) & 255, b = (abgr >> 16) & 255, g = (abgr >> 8) & 255, r = abgr & 255;
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    static int toAbgr(int argb) {
        int a = (argb >>> 24) & 255, r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        return (a << 24) | (b << 16) | (g << 8) | r;
    }

    /** Mixes two colors like paint, in OKLab, keeping their average vividness so opposite hues don't go gray. */
    static int mix(int c1, int c2, double f) {
        double[] a = toLab(c1), b = toLab(c2);
        double L = a[0] + (b[0] - a[0]) * f, A = a[1] + (b[1] - a[1]) * f, B = a[2] + (b[2] - a[2]) * f;
        double chroma = Math.hypot(a[1], a[2]) * (1 - f) + Math.hypot(b[1], b[2]) * f;
        double have = Math.hypot(A, B);
        if (have > 1e-6) {
            double k = Math.min(chroma / have, 1.6);
            A *= k;
            B *= k;
        }
        return fromLab(L, A, B);
    }

    private static double lin(int v) {
        double c = v / 255.0;
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static int srgb(double c) {
        c = Math.max(0, Math.min(1, c));
        return (int) Math.round(255 * (c <= 0.0031308 ? 12.92 * c : 1.055 * Math.pow(c, 1 / 2.4) - 0.055));
    }

    private static double[] toLab(int c) {
        double r = lin((c >> 16) & 255), g = lin((c >> 8) & 255), b = lin(c & 255);
        double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
        return new double[]{0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
                1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
                0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s};
    }

    private static int fromLab(double L, double A, double B) {
        double l = Math.pow(L + 0.3963377774 * A + 0.2158037573 * B, 3);
        double m = Math.pow(L - 0.1055613458 * A - 0.0638541728 * B, 3);
        double s = Math.pow(L - 0.0894841775 * A - 1.2914855480 * B, 3);
        int r = srgb(4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s);
        int g = srgb(-1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s);
        int b = srgb(-0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s);
        return (r << 16) | (g << 8) | b;
    }
}
