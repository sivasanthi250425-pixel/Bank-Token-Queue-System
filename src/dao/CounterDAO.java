package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import database.DatabaseConnection;
import model.CounterStatus;
import model.ServiceCounter;

/** Data Access Object for the service_counters table. */
public class CounterDAO {

    public List<ServiceCounter> findAll() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return findAll(connection);
        }
    }

    public List<ServiceCounter> findAll(Connection connection) throws SQLException {
        String sql = "SELECT counter_id, counter_name, status FROM service_counters ORDER BY counter_id ASC";
        List<ServiceCounter> counters = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                counters.add(map(resultSet));
            }
        }
        return counters;
    }

    public ServiceCounter findByIdForUpdate(Connection connection, int counterId) throws SQLException {
        String sql = "SELECT counter_id, counter_name, status FROM service_counters WHERE counter_id = ? FOR UPDATE";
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

    public int updateStatus(Connection connection, int counterId, CounterStatus status) throws SQLException {
        String sql = "UPDATE service_counters SET status = ? WHERE counter_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setInt(2, counterId);
            int affected = statement.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Counter status was not updated. Counter id: " + counterId);
            }
            return affected;
        }
    }

    private ServiceCounter map(ResultSet resultSet) throws SQLException {
        return new ServiceCounter(
                resultSet.getInt("counter_id"),
                resultSet.getString("counter_name"),
                CounterStatus.fromDatabase(resultSet.getString("status")));
    }
}
