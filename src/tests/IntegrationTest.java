package tests;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import database.DatabaseConnection;
import model.CounterStatus;
import model.Customer;
import model.ServiceCounter;
import model.ServiceType;
import model.Token;
import model.TokenStatus;
import model.WaitTimeEstimate;
import service.CounterService;
import service.CustomerService;
import service.TokenService;
import service.WaitTimeService;

/**
 * Database integration test. It only calls/completes tokens when the waiting queue
 * is empty, so existing waiting customers are never modified.
 */
public class IntegrationTest {
    private static int passed;
    private static int failed;
    private static int skipped;

    public static void main(String[] args) {
        if (!run()) {
            System.exit(1);
        }
    }

    public static boolean run() {
        passed = 0;
        failed = 0;
        skipped = 0;

        int customerId = -1;
        Integer tokenId = null;
        Integer secondTokenId = null;
        Integer usedCounterId = null;

        System.out.println("--- Database Integration Test ---");

        try {
            TokenService tokenService = new TokenService();
            CustomerService customerService = new CustomerService();
            CounterService counterService = new CounterService();

            int restored = tokenService.restoreWaitingQueue();
            check("waiting tokens restored from MySQL into LinkedQueue", restored >= 0);

            List<ServiceCounter> counters = counterService.findAllCounters();
            check("three service counters are available", counters.size() == 3);

            int existingWaiting = tokenService.getQueueSize();
            ServiceCounter freeCounter = findFreeCounter(counters);
            int freeCounterCount = 0;
            for (ServiceCounter counter : counters) {
                if (counter.isFree()) {
                    freeCounterCount++;
                }
            }

            Customer customer = customerService.registerCustomer("Queue Test Student", uniquePhone());
            customerId = customer.getCustomerId();
            check("customer registration returned an id", customerId > 0);
            boolean customerListed = false;
            for (Customer listed : customerService.findAllCustomers()) {
                if (listed.getCustomerId() == customerId) {
                    customerListed = true;
                    break;
                }
            }
            check("registered customer appears in customer list", customerListed);

            Token token = tokenService.generateToken(customerId, ServiceType.ACCOUNT_ENQUIRY);
            tokenId = token.getTokenId();
            check("token generation returned an id", tokenId != null && tokenId > 0);
            check("token number is unique length within schema", token.getTokenNumber().length() <= 20);
            check("new token was added to the Java queue", tokenService.getWaitingPosition(tokenId) > 0);

            tokenService.restoreWaitingQueue();
            int position = tokenService.getWaitingPosition(tokenId);
            check("token survives restart restoration", position > 0);

            WaitTimeEstimate estimate = new WaitTimeService(tokenService).estimate(token, 5, freeCounterCount);
            int expectedRounds = (int) Math.ceil((double) Math.max(0, position - 1)
                    / Math.max(1, freeCounterCount));
            check("wait time uses customers ahead and available counters",
                    estimate.getEstimatedMinutes() == expectedRounds * 5);
            check("wait time reports customers ahead", estimate.getCustomersAhead() == position - 1);

            if (existingWaiting == 0 && freeCounter != null) {
                Token second = tokenService.generateToken(customerId, ServiceType.CASH_DEPOSIT);
                secondTokenId = second.getTokenId();

                Token head = tokenService.peekNextToken();
                check("FIFO head is the first generated test token", head != null && head.getTokenId() == tokenId);

                usedCounterId = freeCounter.getCounterId();
                Token called = tokenService.callNextToken(usedCounterId);
                check("called token moved to SERVING", called.getStatus() == TokenStatus.SERVING);
                check("called token removed from Java queue", tokenService.getWaitingPosition(called.getTokenId()) == 0);
                check("counter changed to BUSY", findCounter(counterService.findAllCounters(), usedCounterId)
                        .getStatus() == CounterStatus.BUSY);

                boolean busyBlocked = false;
                try {
                    tokenService.callNextToken(usedCounterId);
                } catch (IllegalStateException expected) {
                    busyBlocked = true;
                }
                check("cannot assign token to an already BUSY counter", busyBlocked);

                Token completed = tokenService.completeService(usedCounterId);
                check("completed token status is COMPLETED", completed.getStatus() == TokenStatus.COMPLETED);
                check("counter changed back to FREE", findCounter(counterService.findAllCounters(), usedCounterId)
                        .getStatus() == CounterStatus.FREE);

                boolean foundInHistory = false;
                for (Token historyToken : tokenService.findCompletedHistory()) {
                    if (historyToken.getTokenId() == completed.getTokenId()) {
                        foundInHistory = true;
                        break;
                    }
                }
                check("completed token appears in history", foundInHistory);
            } else {
                skipped++;
                System.out.println("SKIPPED: call/complete test because "
                        + (existingWaiting > 0 ? "the queue already contains waiting tokens" : "no FREE counter was found"));
            }
        } catch (Exception e) {
            failed++;
            System.out.println("FAIL: unexpected integration error - " + e.getMessage());
        } finally {
            cleanup(customerId, tokenId, secondTokenId, usedCounterId);
        }

        System.out.println("Integration tests passed: " + passed + ", failed: " + failed + ", skipped: " + skipped);
        return failed == 0;
    }

    private static ServiceCounter findFreeCounter(List<ServiceCounter> counters) {
        for (ServiceCounter counter : counters) {
            if (counter.isFree()) {
                return counter;
            }
        }
        return null;
    }

    private static ServiceCounter findCounter(List<ServiceCounter> counters, int counterId) {
        for (ServiceCounter counter : counters) {
            if (counter.getCounterId() == counterId) {
                return counter;
            }
        }
        throw new IllegalStateException("Counter not found: " + counterId);
    }

    private static String uniquePhone() {
        long digits = Math.floorMod(UUID.randomUUID().getMostSignificantBits(), 1_000_000_000L);
        return "9" + String.format("%09d", digits);
    }

    private static void cleanup(int customerId, Integer tokenId, Integer secondTokenId, Integer counterId) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            try {
                connection.setAutoCommit(false);

                if (counterId != null) {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "UPDATE service_counters SET status = 'FREE' WHERE counter_id = ?")) {
                        statement.setInt(1, counterId);
                        statement.executeUpdate();
                    }
                }

                if (tokenId != null) {
                    deleteToken(connection, tokenId);
                }
                if (secondTokenId != null) {
                    deleteToken(connection, secondTokenId);
                }
                if (customerId > 0) {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "DELETE FROM customers WHERE customer_id = ?")) {
                        statement.setInt(1, customerId);
                        statement.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException ignored) {
                    // Preserve the original cleanup error.
                }
                throw e;
            }
        } catch (SQLException e) {
            failed++;
            System.out.println("FAIL: test cleanup could not finish - " + e.getMessage());
        }
    }

    private static void deleteToken(Connection connection, int tokenId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "DELETE FROM tokens WHERE token_id = ?")) {
            statement.setInt(1, tokenId);
            statement.executeUpdate();
        }
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS: " + name);
        } else {
            failed++;
            System.out.println("FAIL: " + name);
        }
    }
}
