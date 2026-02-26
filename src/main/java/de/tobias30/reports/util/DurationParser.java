package de.tobias30.reports.util;

import java.util.Locale;
import java.util.OptionalLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DurationParser {

    private static final Pattern DURATION_PATTERN = Pattern.compile("^(\\d+)(s|m|h|d|w|mo|y)$", Pattern.CASE_INSENSITIVE);

    private DurationParser() {
    }

    public static OptionalLong parseToMillis(String input) {
        if (input == null || input.isBlank()) {
            return OptionalLong.empty();
        }

        Matcher matcher = DURATION_PATTERN.matcher(input.trim().toLowerCase(Locale.ROOT));
        if (!matcher.matches()) {
            return OptionalLong.empty();
        }

        long amount;
        try {
            amount = Long.parseLong(matcher.group(1));
        } catch (NumberFormatException exception) {
            return OptionalLong.empty();
        }

        if (amount <= 0) {
            return OptionalLong.empty();
        }

        String unit = matcher.group(2);
        long multiplier;
        switch (unit) {
            case "s" -> multiplier = 1_000L;
            case "m" -> multiplier = 60_000L;
            case "h" -> multiplier = 3_600_000L;
            case "d" -> multiplier = 86_400_000L;
            case "w" -> multiplier = 604_800_000L;
            case "mo" -> multiplier = 2_592_000_000L;
            case "y" -> multiplier = 31_536_000_000L;
            default -> {
                return OptionalLong.empty();
            }
        }

        try {
            return OptionalLong.of(Math.multiplyExact(amount, multiplier));
        } catch (ArithmeticException exception) {
            return OptionalLong.empty();
        }
    }

    public static String formatRemaining(long millis) {
        if (millis <= 0) {
            return "0s";
        }

        long totalSeconds = millis / 1_000L;
        long days = totalSeconds / 86_400L;
        long hours = (totalSeconds % 86_400L) / 3_600L;
        long minutes = (totalSeconds % 3_600L) / 60L;
        long seconds = totalSeconds % 60L;

        StringBuilder builder = new StringBuilder();
        if (days > 0) {
            builder.append(days).append("d ");
        }
        if (hours > 0) {
            builder.append(hours).append("h ");
        }
        if (minutes > 0) {
            builder.append(minutes).append("m ");
        }
        if (seconds > 0 || builder.isEmpty()) {
            builder.append(seconds).append("s");
        }

        return builder.toString().trim();
    }
}
