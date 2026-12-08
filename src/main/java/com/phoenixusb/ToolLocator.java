package com.phoenixusb;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/** Locates the Ventoy and Rufus programs (they are not bundled; download them from their official sites). */
public final class ToolLocator {
    private ToolLocator() {
    }

    public static Path appDir() {
        try {
            Path p = Paths.get(ToolLocator.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path parent = p.getParent();
            return parent != null ? parent : p;
        } catch (Exception e) {
            return Paths.get("").toAbsolutePath();
        }
    }

    private static List<Path> bases(Path extra) {
        List<Path> l = new ArrayList<>();
        if (extra != null) l.add(extra);
        Path app = appDir();
        Path cwd = Paths.get("").toAbsolutePath();
        l.add(app);
        l.add(app.resolve("tools"));
        l.add(cwd);
        l.add(cwd.resolve("tools"));
        String home = System.getProperty("user.home");
        if (home != null) l.add(Paths.get(home, ".phoenixusb"));
        if (Os.CURRENT != Os.WINDOWS) {
            l.add(Paths.get("/opt/ventoy"));
            l.add(Paths.get("/opt"));
            l.add(Paths.get("/usr/share/ventoy"));
        }
        return l;
    }

    /** Returns the folder that contains Ventoy2Disk.exe / Ventoy2Disk.sh, or null. */
    public static Path findVentoy(Path extra) {
        String exe = Os.CURRENT == Os.WINDOWS ? "Ventoy2Disk.exe" : "Ventoy2Disk.sh";
        for (Path b : bases(extra)) {
            if (Files.isRegularFile(b.resolve(exe))) return b;
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(b)) {
                for (Path c : ds) {
                    String n = c.getFileName().toString().toLowerCase(Locale.ROOT);
                    if (n.startsWith("ventoy") && Files.isRegularFile(c.resolve(exe))) return c;
                }
            } catch (IOException ignored) {
                // folder missing
            }
        }
        return null;
    }

    /** Returns the Rufus executable, or null. extra may be the .exe itself. */
    public static Path findRufus(Path extra) {
        if (extra != null && Files.isRegularFile(extra)) return extra;
        for (Path b : bases(extra)) {
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(b, "rufus*.exe")) {
                Iterator<Path> it = ds.iterator();
                if (it.hasNext()) return it.next();
            } catch (IOException ignored) {
                // folder missing
            }
        }
        return null;
    }
}
