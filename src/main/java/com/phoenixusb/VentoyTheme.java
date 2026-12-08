package com.phoenixusb;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Sets the Ventoy boot menu background. Ventoy reads /ventoy/ventoy.json; its "theme" section points to a GRUB2
 * theme file. We write a small theme (background image + boot menu style) and point ventoy.json at it,
 * keeping every other setting of an existing ventoy.json.
 */
public final class VentoyTheme {
    private VentoyTheme() {
    }

    static final String THEME_FILE = "/ventoy/theme/phoenix/theme.txt";
    private static final Pattern RES = Pattern.compile("^(\\d{3,4})x(\\d{3,4})$");

    public static void apply(Path mount, Path image, String resolution) throws IOException {
        Matcher m = RES.matcher(resolution == null ? "" : resolution.trim());
        if (!m.matches()) throw new IOException(I18n.t("err.badRes"));
        int w = Integer.parseInt(m.group(1));
        int h = Integer.parseInt(m.group(2));

        BufferedImage src = ImageIO.read(image.toFile());
        if (src == null) throw new IOException(I18n.t("err.badImage"));

        Path dir = mount.resolve("ventoy").resolve("theme").resolve("phoenix");
        Files.createDirectories(dir);
        ImageIO.write(cover(src, w, h), "png", dir.resolve("background.png").toFile());
        Files.writeString(dir.resolve("theme.txt"), themeText(), StandardCharsets.UTF_8);

        Map<String, Object> root = readConfig(mount);
        Map<String, Object> theme = asMap(root.get("theme"));
        theme.put("file", THEME_FILE);
        theme.put("gfxmode", w + "x" + h);
        theme.put("display_mode", "GUI");
        root.put("theme", theme);
        writeConfig(mount, root);
    }

    /** Removes our theme and its entry in ventoy.json, so Ventoy shows its default menu again. */
    public static void remove(Path mount) throws IOException {
        Path dir = mount.resolve("ventoy").resolve("theme").resolve("phoenix");
        if (Files.isDirectory(dir)) {
            try (Stream<Path> s = Files.walk(dir)) {
                for (Path p : s.sorted((a, b) -> b.compareTo(a)).toList()) Files.deleteIfExists(p);
            }
        }
        Path cfg = configPath(mount);
        if (!Files.exists(cfg)) return;
        Map<String, Object> root = readConfig(mount);
        Map<String, Object> theme = asMap(root.get("theme"));
        if (THEME_FILE.equals(theme.get("file"))) {
            root.remove("theme");
            writeConfig(mount, root);
        }
    }

    // ---------------------------------------------------------------- helpers

    static String themeText() {
        return "# Phoenix USB theme for Ventoy (GRUB2 gfxmenu format)\n"
                + "desktop-image: \"background.png\"\n"
                + "desktop-color: \"#000000\"\n"
                + "title-text: \"\"\n"
                + "terminal-font: \"Unifont Regular 16\"\n"
                + "\n"
                + "+ boot_menu {\n"
                + "    left = 20%\n"
                + "    top = 25%\n"
                + "    width = 60%\n"
                + "    height = 55%\n"
                + "    item_font = \"Unifont Regular 16\"\n"
                + "    item_color = \"#e6e6e6\"\n"
                + "    selected_item_color = \"#ff8a00\"\n"
                + "    item_height = 32\n"
                + "    item_spacing = 6\n"
                + "    item_padding = 10\n"
                + "    scrollbar = false\n"
                + "}\n";
    }

    /** Scales the image to fill w x h (centered, cropped) as an opaque RGB image. */
    static BufferedImage cover(BufferedImage src, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        double scale = Math.max((double) w / src.getWidth(), (double) h / src.getHeight());
        int sw = (int) Math.ceil(src.getWidth() * scale);
        int sh = (int) Math.ceil(src.getHeight() * scale);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, (w - sw) / 2, (h - sh) / 2, sw, sh, null);
        g.dispose();
        return out;
    }

    private static Path configPath(Path mount) {
        return mount.resolve("ventoy").resolve("ventoy.json");
    }

    private static Map<String, Object> readConfig(Path mount) throws IOException {
        Path cfg = configPath(mount);
        if (!Files.exists(cfg)) return new LinkedHashMap<>();
        Path bak = cfg.resolveSibling("ventoy.json.phoenix.bak"); // one-time backup of the user's file
        if (!Files.exists(bak)) Files.copy(cfg, bak);
        String txt = Files.readString(cfg, StandardCharsets.UTF_8);
        if (txt.isBlank()) return new LinkedHashMap<>();
        try {
            return Json.parseObject(txt);
        } catch (IllegalArgumentException e) {
            throw new IOException("ventoy.json is not valid JSON (" + e.getMessage() + "). Fix it or delete it, then retry.");
        }
    }

    private static void writeConfig(Path mount, Map<String, Object> root) throws IOException {
        Files.createDirectories(configPath(mount).getParent());
        Files.writeString(configPath(mount), Json.stringify(root) + "\n", StandardCharsets.UTF_8);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object o) {
        return o instanceof Map ? new LinkedHashMap<>((Map<String, Object>) o) : new LinkedHashMap<>();
    }
}
