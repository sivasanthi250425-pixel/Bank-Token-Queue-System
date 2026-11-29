package model;

public enum CounterStatus {
    FREE,
    BUSY;

    public static CounterStatus fromDatabase(String value) {
        if (value == null) {
            return FREE;
        }
        return CounterStatus.valueOf(value.trim().toUpperCase());
    }
}
