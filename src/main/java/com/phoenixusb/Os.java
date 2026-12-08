package com.phoenixusb;

import java.util.Locale;

/** The operating system the app is running on. */
public enum Os {
    WINDOWS, LINUX, MAC;

    public static final Os CURRENT = detect();

    private static Os detect() {
        String n = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        // "darwin" contains "win", so macOS must be checked first.
        if (n.contains("mac") || n.contains("darwin")) return MAC;
        if (n.contains("win")) return WINDOWS;
        return LINUX;
    }
}
