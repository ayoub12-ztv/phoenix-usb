package com.phoenixusb;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Writes a single ISO to a drive: Rufus on Windows, plain dd on Linux and macOS. */
public final class IsoWriter {
    private IsoWriter() {
    }

    public static void write(Drive d, Path iso, Path rufus, Progress p) throws IOException {
        switch (Os.CURRENT) {
            case WINDOWS -> viaRufus(iso, rufus, p);
            case LINUX -> linuxDd(d, iso, p);
            case MAC -> macDd(d, iso, p);
        }
    }

    private static void viaRufus(Path iso, Path rufus, Progress p) throws IOException {
        if (rufus == null) throw new IOException(I18n.t("err.noRufus"));
        // Rufus has no silent mode; "-i" pre-selects the image and the user finishes in Rufus' own window.
        int code = Exec.runElevatedWindows(rufus.toString(), List.of("-i", iso.toString()), false);
        if (code != 0) throw new IOException("Rufus (exit " + code + ")");
        p.update(I18n.t("st.rufusOpened"), 1.0);
    }

    private static void linuxDd(Drive d, Path iso, Progress p) throws IOException {
        String dev = d.id();
        String script = "for p in $(lsblk -ln -o PATH " + Exec.q(dev) + " | tail -n +2); do umount \"$p\" 2>/dev/null; done; "
                + "dd if=" + Exec.q(iso.toString()) + " of=" + Exec.q(dev) + " bs=4M conv=fsync status=progress && sync";
        p.update(I18n.t("st.writing"), 0);
        runWithProgress(Exec.asRoot(List.of("/bin/sh", "-c", script)), Files.size(iso), p);
    }

    private static void macDd(Drive d, Path iso, Progress p) throws IOException {
        String dev = d.id();
        String raw = dev.replace("/dev/disk", "/dev/rdisk");
        String script = "diskutil unmountDisk " + Exec.q(dev) + "; dd if=" + Exec.q(iso.toString())
                + " of=" + Exec.q(raw) + " bs=4m && sync";
        p.update(I18n.t("st.writing"), -1); // macOS dd does not report progress
        Exec.Result r = Exec.run(Exec.asRoot(List.of("/bin/sh", "-c", script)));
        if (!r.ok()) throw new IOException(I18n.t("err.writeFailed") + ":\n" + r.text());
    }

    /** Runs dd and turns its "N bytes copied" status lines on stderr into a progress fraction. */
    private static void runWithProgress(List<String> cmd, long total, Progress p) throws IOException {
        Process pr = new ProcessBuilder(cmd).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        pr.getOutputStream().close();
        StringBuilder tail = new StringBuilder();
        Pattern pat = Pattern.compile("(\\d+) bytes");
        try (InputStream es = pr.getErrorStream()) {
            byte[] b = new byte[512];
            int n;
            while ((n = es.read(b)) > 0) {
                tail.append(new String(b, 0, n, StandardCharsets.UTF_8));
                if (tail.length() > 4000) tail.delete(0, tail.length() - 2000);
                Matcher m = pat.matcher(tail);
                long last = -1;
                while (m.find()) last = Long.parseLong(m.group(1));
                if (last >= 0 && total > 0) p.update(null, Math.min(1.0, (double) last / total));
            }
        }
        try {
            if (pr.waitFor() != 0) throw new IOException(I18n.t("err.writeFailed") + ":\n" + tail.toString().trim());
        } catch (InterruptedException e) {
            pr.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted");
        }
    }
}
