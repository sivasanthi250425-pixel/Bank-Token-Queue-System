package util;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class DateTimeUtils {
    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss");

    private DateTimeUtils() {
    }

    public static String format(LocalDateTime value) {
        if (value == null) {
            return "-";
        }
        return value.format(DISPLAY_FORMAT);
    }

    public static String format(Timestamp value) {
        if (value == null) {
            return "-";
        }
        return format(value.toLocalDateTime());
    }

    public static LocalDateTime toLocalDateTime(Timestamp value) {
        return value == null ? null : value.toLocalDateTime();
    }
}
