package com.phoenixusb;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Installs Ventoy on a drive (using the official Ventoy2Disk tool) and copies ISO files onto it. */
public final class VentoyService {
    public record InstallOptions(boolean gpt, boolean secureBoot) {
    }

    private final Path toolDir;
    private String lastPartition; // Linux: partition we mounted, so we can unmount it at the end

    public VentoyService(Path toolDir) {
        this.toolDir = toolDir;
    }

    // ------------------------------------------------------------------ install

    public void install(Drive d, InstallOptions o, Progress p) throws IOException {
        if (Os.CURRENT == Os.MAC) throw new IOException(I18n.t("err.macInstall"));
        if (toolDir == null) throw new IOException(I18n.t("err.noVentoy"));
        p.update(I18n.t("st.installing"), -1);

        if (Os.CURRENT == Os.WINDOWS) {
            // Ventoy CLI mode: Ventoy2Disk.exe VTOYCLI /I /PhyDrive:N [/GPT] [/NoSB]
            List<String> a = new ArrayList<>(List.of("VTOYCLI", "/I", "/PhyDrive:" + d.id()));
            if (o.gpt()) a.add("/GPT");
            if (!o.secureBoot()) a.add("/NoSB");
            int code = Exec.runElevatedWindows(toolDir.resolve("Ventoy2Disk.exe").toString(), a, true);
            if (code != 0) throw new IOException(I18n.t("err.ventoyFailed") + " (exit " + code + ")");
        } else {
            // Ventoy2Disk.sh -I [-g] [-s] /dev/sdX   (it asks for confirmation twice, we answer "y")
            StringBuilder flags = new StringBuilder("-I");
            if (o.gpt()) flags.append(" -g");
            if (o.secureBoot()) flags.append(" -s");
            String script = "cd " + Exec.q(toolDir.toString()) + " && exec sh ./Ventoy2Disk.sh " + flags + " " + Exec.q(d.id());
            Exec.Result r = Exec.run(Exec.asRoot(List.of("/bin/sh", "-c", script)), "y\ny\n", null);
            if (!r.ok()) throw new IOException(I18n.t("err.ventoyFailed") + ":\n" + r.text());
        }
    }

    // -------------------------------------------------------------- find mount

    /** Finds (and if needed mounts) the Ventoy data partition of the drive. Retries for up to 25 seconds. */
    public Path findMount(Drive d) throws IOException {
        long deadline = System.currentTimeMillis() + 25_000;
        while (System.currentTimeMillis() < deadline) {
            Path m = tryMount(d);
            if (m != null) return m;
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw new IOException(I18n.t("err.noMount"));
    }

    private Path tryMount(Drive d) throws IOException {
        switch (Os.CURRENT) {
            case WINDOWS: {
                String ps = "$v = Get-Partition -DiskNumber " + Integer.parseInt(d.id())
                        + " -ErrorAction SilentlyContinue | Get-Volume -ErrorAction SilentlyContinue"
                        + " | Where-Object { $_.FileSystemLabel -eq 'Ventoy' -and $_.DriveLetter };"
                        + " if ($v) { @($v)[0].DriveLetter }";
                String s = Exec.run(Exec.powershell(ps)).out().trim();
                return s.matches("[A-Za-z]") ? Path.of(s + ":\\") : null;
            }
            case MAC: {
                Path v = Path.of("/Volumes/Ventoy");
                return Files.isDirectory(v) ? v : null;
            }
            default:
                return tryMountLinux(d);
        }
    }

    private Path tryMountLinux(Drive d) throws IOException {
        Exec.Result r = Exec.run(List.of("lsblk", "-J", "-o", "PATH,LABEL,MOUNTPOINT", d.id()));
        if (!r.ok()) return null;
        Map<String, Object> hit = findLabel(Json.parseObject(r.out()).get("blockdevices"), "Ventoy");
        if (hit == null) return null;
        if (hit.get("mountpoint") instanceof String mp && !mp.isBlank()) return Path.of(mp);
        if (Exec.which("udisksctl") == null) throw new IOException(I18n.t("err.noUdisks"));
        String part = String.valueOf(hit.get("path"));
        Exec.Result m = Exec.run(List.of("udisksctl", "mount", "-b", part));
        Matcher mm = Pattern.compile(" at (.+?)\\.?\\s*$").matcher(m.out().trim());
        if (m.ok() && mm.find()) {
            lastPartition = part;
            return Path.of(mm.group(1));
        }
        return null; // not ready yet, retry
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> findLabel(Object nodes, String label) {
        if (!(nodes instanceof List<?> list)) return null;
        for (Object o : list) {
            if (!(o instanceof Map<?, ?> m)) continue;
            if (label.equals(m.get("label"))) return (Map<String, Object>) m;
            Map<String, Object> inner = findLabel(m.get("children"), label);
            if (inner != null) return inner;
        }
        return null;
    }

    // --------------------------------------------------------------- copy ISOs

    public void copyIsos(Path mount, List<Path> isos, Progress p, double from, double to) throws IOException {
        long total = 0;
        for (Path iso : isos) total += Files.size(iso);
        if (Files.getFileStore(mount).getUsableSpace() < total) throw new IOException(I18n.t("err.space"));
        long done = 0;
        byte[] buf = new byte[8 * 1024 * 1024];
        for (Path iso : isos) {
            p.update(I18n.t("st.copying") + " " + iso.getFileName(), Double.NaN);
            Path dst = mount.resolve(iso.getFileName().toString());
            try (InputStream in = Files.newInputStream(iso);
                 OutputStream out = Files.newOutputStream(dst, StandardOpenOption.CREATE,
                         StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    done += n;
                    p.update(null, from + (to - from) * done / Math.max(total, 1));
                }
            }
        }
    }

    /** Flushes buffers and (on Linux) unmounts the partition we mounted. */
    public void finish(Progress p) {
        p.update(I18n.t("st.sync"), -1);
        try {
            if (Os.CURRENT != Os.WINDOWS) Exec.run(List.of("sync"));
            if (Os.CURRENT == Os.LINUX && lastPartition != null) {
                Exec.run(List.of("udisksctl", "unmount", "-b", lastPartition));
                lastPartition = null;
            }
        } catch (IOException ignored) {
            // best effort
        }
    }
}
