package com.phoenixusb;

import java.util.Locale;

/**
 * A removable drive. id is the physical disk number on Windows ("1"), otherwise the device path ("/dev/sdb").
 */
public record Drive(String id, String name, long sizeBytes) {
    public String sizeText() {
        return String.format(Locale.ROOT, "%.1f GB", sizeBytes / 1_073_741_824.0);
    }

    @Override
    public String toString() {
        String dev = Os.CURRENT == Os.WINDOWS ? "Disk " + id : id;
        return dev + " — " + name + " (" + sizeText() + ")";
    }
}
