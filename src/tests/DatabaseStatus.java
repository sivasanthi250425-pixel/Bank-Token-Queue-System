package tests;

import java.sql.Connection;
import java.util.List;

import database.DatabaseConnection;
import model.DashboardStats;
import model.ServiceCounter;
import service.DashboardService;
import service.TokenService;

/** Read-only check of the live MySQL database and queue restoration. */
public class DatabaseStatus {
    public static void main(String[] args) {
        try {
            try (Connection connection = DatabaseConnection.getConnection()) {
                System.out.println("Database connection: OK");
            }

            DashboardStats stats = new DashboardService().load();
            System.out.println("Customers: " + stats.getTotalCustomers());
            System.out.println("Waiting tokens: " + stats.getWaitingTokens());
            System.out.println("Serving tokens: " + stats.getServingTokens());
            System.out.println("Completed tokens: " + stats.getCompletedTokens());

            List<ServiceCounter> counters = stats.getCounters();
            System.out.println("Service counters: " + counters.size());
            for (ServiceCounter counter : counters) {
                System.out.println("  " + counter.getCounterName() + " - " + counter.getStatus());
            }

            TokenService tokenService = new TokenService();
            int restored = tokenService.restoreWaitingQueue();
            System.out.println("Waiting tokens restored into LinkedQueue: " + restored);
            System.out.println("Queue order: " + tokenService.getWaitingTokens());
        } catch (Exception e) {
            System.out.println("Database check failed: " + e.getMessage());
            System.exit(1);
        }
    }
}
