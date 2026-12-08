package com.phoenixusb;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds USB / removable drives on each OS. System disks are never listed. */
public final class DriveDetector {
    private DriveDetector() {
    }

    public static List<Drive> detect() throws IOException {
        return switch (Os.CURRENT) {
            case WINDOWS -> windows();
            case LINUX -> linux();
            case MAC -> mac();
        };
    }

    private static long asLong(Object o) {
        if (o instanceof Number n) return n.longValue();
        if (o instanceof String s) {
            try {
                return Long.parseLong(s.trim());
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    private static List<Drive> windows() throws IOException {
        String ps = "[Console]::OutputEncoding=[Text.Encoding]::UTF8; "
                + "$d=@(Get-Disk | Where-Object { $_.BusType -eq 'USB' -and -not $_.IsSystem -and -not $_.IsBoot } "
                + "| Select-Object Number,FriendlyName,Size); ConvertTo-Json -InputObject $d";
        Exec.Result r = Exec.run(Exec.powershell(ps));
        if (!r.ok()) throw new IOException(r.text());
        List<Drive> drives = new ArrayList<>();
        String out = r.out().trim();
        if (out.isEmpty()) return drives;
        Object o = Json.parse(out);
        List<?> items = o instanceof List<?> l ? l : List.of(o);
        for (Object it : items) {
            if (!(it instanceof Map<?, ?> m)) continue;
            String name = String.valueOf(m.get("FriendlyName"));
            drives.add(new Drive(String.valueOf(asLong(m.get("Number"))), name, asLong(m.get("Size"))));
        }
        return drives;
    }

    private static List<Drive> linux() throws IOException {
        Exec.Result r = Exec.run(List.of("lsblk", "-J", "-b", "-d", "-o", "PATH,SIZE,TRAN,RM,MODEL,TYPE"));
        if (!r.ok()) throw new IOException(r.text());
        String root = "";
        try {
            root = Exec.run(List.of("findmnt", "-no", "SOURCE", "/")).out().trim();
        } catch (IOException ignored) {
            // findmnt missing: rely on the USB/removable filter only
        }
        List<Drive> drives = new ArrayList<>();
        Object devs = Json.parseObject(r.out()).get("blockdevices");
        if (!(devs instanceof List<?> list)) return drives;
        for (Object o : list) {
            if (!(o instanceof Map<?, ?> d)) continue;
            String path = String.valueOf(d.get("path"));
            String rm = String.valueOf(d.get("rm"));
            boolean removable = rm.equals("true") || rm.equals("1");
            boolean usb = "usb".equals(d.get("tran"));
            long size = asLong(d.get("size"));
            if (!"disk".equals(d.get("type")) || !(usb || removable) || size <= 0) continue;
            if (!root.isEmpty() && root.matches(Pattern.quote(path) + "(p?\\d+)?")) continue; // never the system disk
            Object model = d.get("model");
            String name = model == null ? "USB" : model.toString().trim();
            drives.add(new Drive(path, name.isEmpty() ? "USB" : name, size));
        }
        return drives;
    }

    private static List<Drive> mac() throws IOException {
        Exec.Result r = Exec.run(List.of("diskutil", "list", "external", "physical"));
        List<Drive> drives = new ArrayList<>();
        Matcher m = Pattern.compile("^(/dev/disk\\d+)", Pattern.MULTILINE).matcher(r.out());
        while (m.find()) {
            String dev = m.group(1);
            String info = Exec.run(List.of("diskutil", "info", dev)).out();
            Matcher nm = Pattern.compile("Device / Media Name:\\s+(.+)").matcher(info);
            Matcher sm = Pattern.compile("\\((\\d+) Bytes\\)").matcher(info);
            String name = nm.find() ? nm.group(1).trim() : "USB";
            long size = sm.find() ? Long.parseLong(sm.group(1)) : 0;
            if (size > 0) drives.add(new Drive(dev, name, size));
        }
        return drives;
    }
}
