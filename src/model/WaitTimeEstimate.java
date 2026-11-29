package model;

public class WaitTimeEstimate {
    private final Token token;
    private final int queuePosition;
    private final int customersAhead;
    private final int availableCounters;
    private final int effectiveCounters;
    private final int averageServiceMinutes;
    private final int estimatedMinutes;

    public WaitTimeEstimate(Token token, int queuePosition, int customersAhead, int availableCounters,
                            int effectiveCounters, int averageServiceMinutes, int estimatedMinutes) {
        this.token = token;
        this.queuePosition = queuePosition;
        this.customersAhead = customersAhead;
        this.availableCounters = availableCounters;
        this.effectiveCounters = effectiveCounters;
        this.averageServiceMinutes = averageServiceMinutes;
        this.estimatedMinutes = estimatedMinutes;
    }

    public Token getToken() {
        return token;
    }

    public int getQueuePosition() {
        return queuePosition;
    }

    public int getCustomersAhead() {
        return customersAhead;
    }

    public int getAvailableCounters() {
        return availableCounters;
    }

    public int getEffectiveCounters() {
        return effectiveCounters;
    }

    public int getAverageServiceMinutes() {
        return averageServiceMinutes;
    }

    public int getEstimatedMinutes() {
        return estimatedMinutes;
    }

    public String getSummary() {
        if (queuePosition <= 0) {
            return "This token is not currently waiting in the queue.";
        }
        String counterNote = availableCounters == 0
                ? " (estimate assumes one counter will free next)"
                : "";
        return customersAhead + " customer(s) ahead, " + availableCounters + " free counter(s)" + counterNote
                + ", " + averageServiceMinutes + " min average service time = about "
                + estimatedMinutes + " minute(s).";
    }
}
