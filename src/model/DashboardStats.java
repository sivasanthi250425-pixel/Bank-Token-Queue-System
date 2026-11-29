package model;

import java.util.Collections;
import java.util.List;

public class DashboardStats {
    private final int totalCustomers;
    private final int waitingTokens;
    private final int servingTokens;
    private final int completedTokens;
    private final List<ServiceCounter> counters;

    public DashboardStats(int totalCustomers, int waitingTokens, int servingTokens, int completedTokens,
                          List<ServiceCounter> counters) {
        this.totalCustomers = totalCustomers;
        this.waitingTokens = waitingTokens;
        this.servingTokens = servingTokens;
        this.completedTokens = completedTokens;
        this.counters = Collections.unmodifiableList(counters);
    }

    public int getTotalCustomers() {
        return totalCustomers;
    }

    public int getWaitingTokens() {
        return waitingTokens;
    }

    public int getServingTokens() {
        return servingTokens;
    }

    public int getCompletedTokens() {
        return completedTokens;
    }

    public List<ServiceCounter> getCounters() {
        return counters;
    }
}
