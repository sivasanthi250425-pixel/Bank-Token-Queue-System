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
import model.Customer;

/** Data Access Object for the customers table. */
public class CustomerDAO {

    public int insert(Customer customer) throws SQLException {
        String sql = "INSERT INTO customers (name, phone) VALUES (?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, customer.getName());
            statement.setString(2, customer.getPhone());
            int affected = statement.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Customer could not be registered.");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Customer id was not generated.");
                }
                int id = keys.getInt(1);
                customer.setCustomerId(id);
                return id;
            }
        }
    }

    public List<Customer> findAll() throws SQLException {
        String sql = "SELECT customer_id, name, phone, created_at FROM customers ORDER BY customer_id ASC";
        List<Customer> customers = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                customers.add(map(resultSet));
            }
        }
        return customers;
    }

    public Customer findById(int customerId) throws SQLException {
        String sql = "SELECT customer_id, name, phone, created_at FROM customers WHERE customer_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return map(resultSet);
                }
            }
        }
        return null;
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM customers";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();
            return resultSet.getInt(1);
        }
    }

    private Customer map(ResultSet resultSet) throws SQLException {
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        return new Customer(
                resultSet.getInt("customer_id"),
                resultSet.getString("name"),
                resultSet.getString("phone"),
                createdAt == null ? null : createdAt.toLocalDateTime());
    }
}
