package com.example.demo.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Convert định dạng đầu ra: {@code dd/MM/yyyy} hoặc {@code dd/MM/yyyy HH:mm:ss} (Asia/Ho_Chi_Minh).
 */
public final class DateTimeUtils {

    public static final ZoneId DISPLAY_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(DISPLAY_ZONE);

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(DISPLAY_ZONE);

    private static final DateTimeFormatter LOCAL_DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private DateTimeUtils() {
    }

    /** Instant → {@code dd/MM/yyyy} */
    public static String formatDate(Instant instant) {
        if (instant == null) {
            return "";
        }
        return DATE_FORMAT.format(instant);
    }

    /** LocalDate → {@code dd/MM/yyyy} */
    public static String formatDate(LocalDate date) {
        if (date == null) {
            return "";
        }
        return date.format(LOCAL_DATE_FORMAT);
    }

    /** Instant → {@code dd/MM/yyyy HH:mm:ss} */
    public static String formatDateTime(Instant instant) {
        if (instant == null) {
            return "";
        }
        return DATE_TIME_FORMAT.format(instant);
    }

    /** Parse {@code dd/MM/yyyy} hoặc {@code yyyy-MM-dd}. */
    public static LocalDate parseDate(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String value = text.trim();
        try {
            return LocalDate.parse(value, LOCAL_DATE_FORMAT);
        } catch (Exception ignored) {
            // fall through
        }
        try {
            return LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (Exception e) {
            throw new IllegalArgumentException("Ngày không đúng định dạng dd/MM/yyyy");
        }
    }
}
