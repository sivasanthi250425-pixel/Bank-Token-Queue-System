package util;

public final class ValidationUtils {
    private ValidationUtils() {
    }

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static String requireName(String name) {
        if (isBlank(name)) {
            throw new IllegalArgumentException("Name cannot be empty.");
        }
        String trimmed = name.trim();
        if (trimmed.length() < 2 || trimmed.length() > 100) {
            throw new IllegalArgumentException("Name must be between 2 and 100 characters.");
        }
        if (!trimmed.matches("[A-Za-z][A-Za-z .'-]*")) {
            throw new IllegalArgumentException("Name may contain letters, spaces, dot, apostrophe and hyphen only.");
        }
        return trimmed;
    }

    public static String requirePhone(String phone) {
        if (isBlank(phone)) {
            throw new IllegalArgumentException("Phone number cannot be empty.");
        }
        String trimmed = phone.trim();
        if (!trimmed.matches("\\d{10,15}")) {
            throw new IllegalArgumentException("Phone number must contain 10 to 15 digits.");
        }
        return trimmed;
    }

    public static int requirePositive(int value, String fieldName) {
        if (value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than zero.");
        }
        return value;
    }

    public static int requirePositiveMinutes(int minutes) {
        if (minutes < 1 || minutes > 60) {
            throw new IllegalArgumentException("Average service duration must be between 1 and 60 minutes.");
        }
        return minutes;
    }
}
