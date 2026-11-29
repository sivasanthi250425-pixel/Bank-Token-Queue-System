package model;

public enum TokenStatus {
    WAITING,
    SERVING,
    COMPLETED;

    public static TokenStatus fromDatabase(String value) {
        if (value == null) {
            return WAITING;
        }
        return TokenStatus.valueOf(value.trim().toUpperCase());
    }
}
