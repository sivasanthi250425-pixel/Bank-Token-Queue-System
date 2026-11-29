package model;

import util.ValidationUtils;

public class ServiceCounter {
    private int counterId;
    private String counterName;
    private CounterStatus status;

    public ServiceCounter(int counterId, String counterName, CounterStatus status) {
        setCounterId(counterId);
        setCounterName(counterName);
        setStatus(status);
    }

    public int getCounterId() {
        return counterId;
    }

    public void setCounterId(int counterId) {
        this.counterId = ValidationUtils.requirePositive(counterId, "Counter id");
    }

    public String getCounterName() {
        return counterName;
    }

    public void setCounterName(String counterName) {
        if (ValidationUtils.isBlank(counterName) || counterName.trim().length() > 50) {
            throw new IllegalArgumentException("Counter name must contain 1 to 50 characters.");
        }
        this.counterName = counterName.trim();
    }

    public CounterStatus getStatus() {
        return status;
    }

    public void setStatus(CounterStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Counter status is required.");
        }
        this.status = status;
    }

    public boolean isFree() {
        return status == CounterStatus.FREE;
    }

    @Override
    public String toString() {
        return counterName + " (" + status + ")";
    }
}
