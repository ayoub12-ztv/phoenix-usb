package com.phoenixusb;

/** Progress callback. message == null keeps the old text; fraction is 0..1, negative = indeterminate, NaN = unchanged. */
@FunctionalInterface
public interface Progress {
    void update(String message, double fraction);
}
