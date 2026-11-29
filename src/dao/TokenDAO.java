package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import database.DatabaseConnection;
import model.ServiceType;
import model.Token;
import model.TokenStatus;
import util.DateTimeUtils;

/** Data Access Object for the tokens table. */
public class TokenDAO {

    private static final String SELECT_COLUMNS =
            "SELECT t.token_id, t.token_number, t.customer_id, c.name AS customer_name, c.phone, " +
            "t.counter_id, sc.counter_name, t.service_type, t.status, t.issued_at, t.completed_at " +
            "FROM tokens t " +
            "JOIN customers c ON c.customer_id = t.customer_id " +
            "LEFT JOIN service_counters sc ON sc.counter_id = t.counter_id ";

    public boolean existsTokenNumber(String tokenNumber) throws SQLException {
        String sql = "SELECT 1 FROM tokens WHERE token_number = ? LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tokenNumber);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public int insert(Token token) throws SQLException {
        String sql = "INSERT INTO tokens (token_number, customer_id, service_type) VALUES (?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, token.getTokenNumber());
            statement.setInt(2, token.getCustomerId());
            statement.setString(3, token.getServiceType().getDisplayName());
            int affected = statement.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Token could not be saved.");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Token id was not generated.");
                }
                int id = keys.getInt(1);
                token.setTokenId(id);
                return id;
            }
        }
    }

    /** Used only when the application starts: rebuild the Java queue in original FIFO order. */
    public List<Token> findWaitingInFifoOrder() throws SQLException {
        String sql = SELECT_COLUMNS + "WHERE t.status = 'WAITING' ORDER BY t.issued_at ASC, t.token_id ASC";
        List<Token> tokens = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                tokens.add(map(resultSet));
            }
        }
        return tokens;
    }

    public List<Token> findCompletedHistory() throws SQLException {
        String sql = SELECT_COLUMNS + "WHERE t.status = 'COMPLETED' ORDER BY t.completed_at DESC, t.token_id DESC";
        List<Token> tokens = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                tokens.add(map(resultSet));
            }
        }
        return tokens;
    }

    public Token findServingByCounterId(int counterId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return findServingByCounterId(connection, counterId, false);
        }
    }

    public Token findServingByCounterIdForUpdate(Connection connection, int counterId) throws SQLException {
        return findServingByCounterId(connection, counterId, true);
    }

    public Token findByTokenIdForUpdate(Connection connection, int tokenId) throws SQLException {
        String sql = SELECT_COLUMNS + "WHERE t.token_id = ? FOR UPDATE OF t";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, tokenId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return map(resultSet);
                }
            }
        }
        return null;
    }

    public int countByStatus(TokenStatus status) throws SQLException {
        String sql = "SELECT COUNT(*) FROM tokens WHERE status = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    public int markAsServing(Connection connection, int tokenId, int counterId) throws SQLException {
        String sql = "UPDATE tokens SET status = 'SERVING', counter_id = ?, completed_at = NULL " +
                "WHERE token_id = ? AND status = 'WAITING'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, counterId);
            statement.setInt(2, tokenId);
            int affected = statement.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Token could not be moved to SERVING. Token id: " + tokenId);
            }
            return affected;
        }
    }

    public int markAsCompleted(Connection connection, int tokenId) throws SQLException {
        String sql = "UPDATE tokens SET status = 'COMPLETED', completed_at = NOW() " +
                "WHERE token_id = ? AND status = 'SERVING'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, tokenId);
            int affected = statement.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Only a SERVING token can be completed. Token id: " + tokenId);
            }
            return affected;
        }
    }

    private Token findServingByCounterId(Connection connection, int counterId, boolean forUpdate) throws SQLException {
        String sql = SELECT_COLUMNS + "WHERE t.counter_id = ? AND t.status = 'SERVING'"
                + (forUpdate ? " FOR UPDATE OF t" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, counterId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return map(resultSet);
                }
            }
        }
        return null;
    }

    private Token map(ResultSet resultSet) throws SQLException {
        Integer counterId = (Integer) resultSet.getObject("counter_id");
        Timestamp completedAt = resultSet.getTimestamp("completed_at");
        return new Token(
                resultSet.getInt("token_id"),
                resultSet.getString("token_number"),
                resultSet.getInt("customer_id"),
                resultSet.getString("customer_name"),
                resultSet.getString("phone"),
                counterId,
                resultSet.getString("counter_name"),
                ServiceType.fromDisplayName(resultSet.getString("service_type")),
                TokenStatus.fromDatabase(resultSet.getString("status")),
                DateTimeUtils.toLocalDateTime(resultSet.getTimestamp("issued_at")),
                DateTimeUtils.toLocalDateTime(completedAt));
    }
}
