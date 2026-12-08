package com.phoenixusb;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Helpers for running external programs, with and without administrator rights. */
public final class Exec {
    private Exec() {
    }

    public record Result(int code, String out, String err) {
        public boolean ok() {
            return code == 0;
        }

        public String text() {
            return (out + (err.isEmpty() ? "" : "\n" + err)).trim();
        }
    }

    public static Result run(List<String> cmd) throws IOException {
        return run(cmd, null, null);
    }

    /** Runs a command, optionally feeding stdin, and captures stdout and stderr (UTF-8). */
    public static Result run(List<String> cmd, String stdin, Path dir) throws IOException {
        ProcessBuilder pb = new ProcessBuilder(cmd);
        if (dir != null) pb.directory(dir.toFile());
        Process p = pb.start();
        StringBuilder err = new StringBuilder();
        Thread t = new Thread(() -> {
            try {
                err.append(new String(p.getErrorStream().readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException ignored) {
                // process ended
            }
        });
        t.start();
        try (OutputStream os = p.getOutputStream()) {
            if (stdin != null) os.write(stdin.getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
            // process may not read stdin
        }
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        try {
            int code = p.waitFor();
            t.join();
            return new Result(code, out, err.toString());
        } catch (InterruptedException e) {
            p.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted");
        }
    }

    public static List<String> powershell(String script) {
        return List.of("powershell", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-Command", script);
    }

    /** Quotes a string for a POSIX shell. */
    public static String q(String s) {
        return "'" + s.replace("'", "'\\''") + "'";
    }

    public static String which(String prog) {
        String path = System.getenv("PATH");
        if (path == null) return null;
        for (String d : path.split(File.pathSeparator)) {
            File f = new File(d, prog);
            if (f.canExecute()) return f.getPath();
        }
        return null;
    }

    public static boolean isRoot() {
        return "root".equals(System.getProperty("user.name"));
    }

    /** Wraps a command so it runs as root on Linux (pkexec) or macOS (osascript). */
    public static List<String> asRoot(List<String> cmd) throws IOException {
        if (Os.CURRENT == Os.WINDOWS || isRoot()) return cmd;
        if (Os.CURRENT == Os.LINUX) {
            if (which("pkexec") == null) throw new IOException(I18n.t("err.noPolkit"));
            List<String> r = new ArrayList<>();
            r.add("pkexec");
            r.addAll(cmd);
            return r;
        }
        String joined = String.join(" ", cmd.stream().map(Exec::q).toList());
        String esc = joined.replace("\\", "\\\\").replace("\"", "\\\"");
        return List.of("osascript", "-e", "do shell script \"" + esc + "\" with administrator privileges");
    }

    public static boolean isWindowsAdmin() {
        try {
            return run(List.of("fltmc")).ok();
        } catch (IOException e) {
            return false;
        }
    }

    private static String psq(String s) {
        return "'" + s.replace("'", "''") + "'";
    }

    /** Runs a Windows program elevated (UAC prompt if needed). Returns its exit code (or 0 when not waiting). */
    public static int runElevatedWindows(String exe, List<String> args, boolean wait) throws IOException {
        try {
            if (isWindowsAdmin()) {
                List<String> cmd = new ArrayList<>();
                cmd.add(exe);
                cmd.addAll(args);
                Process p = new ProcessBuilder(cmd).inheritIO().start();
                return wait ? p.waitFor() : 0;
            }
            StringBuilder ps = new StringBuilder("$p = Start-Process -FilePath ").append(psq(exe));
            if (!args.isEmpty()) {
                List<String> quoted = new ArrayList<>();
                for (String a : args) quoted.add(psq(a.contains(" ") ? "\"" + a + "\"" : a));
                ps.append(" -ArgumentList ").append(String.join(",", quoted));
            }
            ps.append(" -Verb RunAs -PassThru; ");
            if (wait) ps.append("$p.WaitForExit(); exit $p.ExitCode");
            return run(powershell(ps.toString())).code();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted");
        }
    }
}
