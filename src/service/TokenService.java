package service;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import dao.CounterDAO;
import dao.CustomerDAO;
import dao.TokenDAO;
import database.DatabaseConnection;
import datastructure.LinkedQueue;
import model.CounterStatus;
import model.Customer;
import model.ServiceCounter;
import model.ServiceType;
import model.Token;
import model.TokenStatus;
import util.ValidationUtils;

/**
 * Core queue service.
 * This class is the bridge between MySQL and the custom linked queue.
 */
public class TokenService {
    private static final DateTimeFormatter DATE_CODE = DateTimeFormatter.BASIC_ISO_DATE;

    private final TokenDAO tokenDAO;
    private final CustomerDAO customerDAO;
    private final CounterDAO counterDAO;
    private LinkedQueue<Token> waitingQueue;

    public TokenService() {
        this(new TokenDAO(), new CustomerDAO(), new CounterDAO());
    }

    public TokenService(TokenDAO tokenDAO, CustomerDAO customerDAO) {
        this(tokenDAO, customerDAO, new CounterDAO());
    }

    public TokenService(TokenDAO tokenDAO, CustomerDAO customerDAO, CounterDAO counterDAO) {
        this.tokenDAO = tokenDAO;
        this.customerDAO = customerDAO;
        this.counterDAO = counterDAO;
        this.waitingQueue = new LinkedQueue<>();
    }

    /** Restores WAITING tokens from MySQL into the linked queue in original FIFO order. */
    public int restoreWaitingQueue() throws SQLException {
        List<Token> waitingTokens = tokenDAO.findWaitingInFifoOrder();
        LinkedQueue<Token> restored = new LinkedQueue<>();
        for (Token token : waitingTokens) {
            restored.enqueue(token);
        }
        synchronized (this) {
            waitingQueue = restored;
        }
        return restored.size();
    }

    public synchronized Token generateToken(int customerId, ServiceType serviceType) throws SQLException {
        ValidationUtils.requirePositive(customerId, "Customer id");
        if (serviceType == null) {
            throw new IllegalArgumentException("Please choose a service type.");
        }

        Customer customer = customerDAO.findById(customerId);
        if (customer == null) {
            throw new SQLException("The selected customer was not found.");
        }

        Token token = new Token("TEMP", customerId, serviceType);
        token.setCustomerName(customer.getName());
        token.setPhone(customer.getPhone());

        saveWithUniqueNumber(token);
        if (getWaitingPosition(token.getTokenId()) > 0 || queueContainsTokenNumber(token.getTokenNumber())) {
            restoreWaitingQueue();
            return token;
        }
        waitingQueue.enqueue(token);
        return token;
    }

    /**
     * Calls the head token for a FREE counter.
     * The database is updated first; the queue is changed only after COMMIT succeeds.
     */
    public synchronized Token callNextToken(int counterId) throws SQLException {
        ValidationUtils.requirePositive(counterId, "Counter id");

        Token next = waitingQueue.peek();
        if (next == null) {
            throw new IllegalStateException("There are no waiting tokens to call.");
        }

        Token called;
        String counterName;

        try (Connection connection = DatabaseConnection.getConnection()) {
            try {
                connection.setAutoCommit(false);

                ServiceCounter counter = counterDAO.findByIdForUpdate(connection, counterId);
                if (counter == null) {
                    throw new SQLException("Counter was not found. Counter id: " + counterId);
                }
                if (counter.getStatus() != CounterStatus.FREE) {
                    throw new IllegalStateException(counter.getCounterName() + " is already BUSY.");
                }

                Token locked = tokenDAO.findByTokenIdForUpdate(connection, next.getTokenId());
                if (locked == null || locked.getStatus() != TokenStatus.WAITING) {
                    throw new SQLException("The next token is no longer WAITING. Queue will be restored.");
                }

                tokenDAO.markAsServing(connection, locked.getTokenId(), counterId);
                counterDAO.updateStatus(connection, counterId, CounterStatus.BUSY);
                connection.commit();

                locked.setStatus(TokenStatus.SERVING);
                locked.setCounterId(counterId);
                locked.setCounterName(counter.getCounterName());
                called = locked;
                counterName = counter.getCounterName();
            } catch (SQLException | RuntimeException e) {
                rollbackQuietly(connection);
                throw e;
            } finally {
                try {
                    connection.setAutoCommit(true);
                } catch (SQLException ignored) {
                    // Connection will be closed by try-with-resources.
                }
            }
        }

        Token removed = waitingQueue.dequeue();
        if (removed == null || removed.getTokenId() != called.getTokenId()) {
            try {
                restoreWaitingQueue();
            } catch (SQLException restoreError) {
                System.err.println("Queue restore after call failed: " + restoreError.getMessage());
            }
        }
        called.setCounterName(counterName);
        return called;
    }

    /** Completes the SERVING token assigned to a counter and frees that counter atomically. */
    public synchronized Token completeService(int counterId) throws SQLException {
        ValidationUtils.requirePositive(counterId, "Counter id");

        try (Connection connection = DatabaseConnection.getConnection()) {
            try {
                connection.setAutoCommit(false);

                ServiceCounter counter = counterDAO.findByIdForUpdate(connection, counterId);
                if (counter == null) {
                    throw new SQLException("Counter was not found. Counter id: " + counterId);
                }

                Token serving = tokenDAO.findServingByCounterIdForUpdate(connection, counterId);
                if (serving == null) {
                    throw new IllegalStateException("There is no SERVING token at " + counter.getCounterName() + ".");
                }

                tokenDAO.markAsCompleted(connection, serving.getTokenId());
                counterDAO.updateStatus(connection, counterId, CounterStatus.FREE);
                connection.commit();

                serving.setStatus(TokenStatus.COMPLETED);
                serving.setCounterId(counterId);
                serving.setCounterName(counter.getCounterName());
                serving.setCompletedAt(java.time.LocalDateTime.now());
                return serving;
            } catch (SQLException | RuntimeException e) {
                rollbackQuietly(connection);
                throw e;
            } finally {
                try {
                    connection.setAutoCommit(true);
                } catch (SQLException ignored) {
                    // Connection will be closed by try-with-resources.
                }
            }
        }
    }

    public synchronized List<Token> getWaitingTokens() {
        return waitingQueue.toList();
    }

    public synchronized Token peekNextToken() {
        return waitingQueue.peek();
    }

    public synchronized int getQueueSize() {
        return waitingQueue.size();
    }

    public synchronized int getWaitingPosition(int tokenId) {
        List<Token> tokens = waitingQueue.toList();
        for (int index = 0; index < tokens.size(); index++) {
            if (tokens.get(index).getTokenId() == tokenId) {
                return index + 1;
            }
        }
        return 0;
    }

    private boolean queueContainsTokenNumber(String tokenNumber) {
        for (Token token : waitingQueue.toList()) {
            if (token.getTokenNumber().equalsIgnoreCase(tokenNumber)) {
                return true;
            }
        }
        return false;
    }

    public Token findServingToken(int counterId) throws SQLException {
        return tokenDAO.findServingByCounterId(counterId);
    }

    public List<Token> findCompletedHistory() throws SQLException {
        return tokenDAO.findCompletedHistory();
    }

    private void saveWithUniqueNumber(Token token) throws SQLException {
        String prefix = "T" + LocalDate.now().format(DATE_CODE) + "-";
        for (int sequence = 1; sequence <= 9999; sequence++) {
            String candidate = prefix + String.format("%04d", sequence);
            if (tokenDAO.existsTokenNumber(candidate)) {
                continue;
            }
            token.setTokenNumber(candidate);
            try {
                tokenDAO.insert(token);
                return;
            } catch (SQLIntegrityConstraintViolationException duplicate) {
                // Another token with this number appeared; try the next sequence.
            }
        }
        throw new SQLException("Could not generate a unique token number.");
    }

    private void rollbackQuietly(Connection connection) {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.rollback();
            }
        } catch (SQLException ignored) {
            // Preserve the original error thrown by the transaction.
        }
    }
}
