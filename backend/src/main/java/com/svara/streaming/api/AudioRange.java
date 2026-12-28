package com.svara.streaming.api;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record AudioRange(long start, long end, boolean partial) {
    private static final Pattern RANGE_PATTERN = Pattern.compile("^bytes=(\\d*)-(\\d*)$");

    public static Optional<AudioRange> parse(String header, long size) {
        if (size <= 0) {
            return Optional.empty();
        }
        if (header == null || header.isBlank()) {
            return Optional.of(new AudioRange(0, size - 1, false));
        }
        Matcher matcher = RANGE_PATTERN.matcher(header.trim());
        if (!matcher.matches() || header.contains(",")) {
            return Optional.empty();
        }

        try {
            String first = matcher.group(1);
            String last = matcher.group(2);
            if (first.isEmpty() && last.isEmpty()) {
                return Optional.empty();
            }
            if (first.isEmpty()) {
                long suffixLength = Long.parseLong(last);
                if (suffixLength <= 0) {
                    return Optional.empty();
                }
                long start = Math.max(0, size - suffixLength);
                return Optional.of(new AudioRange(start, size - 1, true));
            }

            long start = Long.parseLong(first);
            long end = last.isEmpty() ? size - 1 : Math.min(Long.parseLong(last), size - 1);
            if (start >= size || start > end) {
                return Optional.empty();
            }
            return Optional.of(new AudioRange(start, end, true));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    public long length() {
        return end - start + 1;
    }
}
