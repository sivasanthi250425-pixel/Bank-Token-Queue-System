package service;

import java.sql.SQLException;
import java.util.List;

import dao.CustomerDAO;
import model.Customer;

/** Application service for customer registration. */
public class CustomerService {
    private final CustomerDAO customerDAO;

    public CustomerService() {
        this(new CustomerDAO());
    }

    public CustomerService(CustomerDAO customerDAO) {
        this.customerDAO = customerDAO;
    }

    public Customer registerCustomer(String name, String phone) throws SQLException {
        Customer customer = new Customer(name, phone);
        customerDAO.insert(customer);
        return customer;
    }

    public List<Customer> findAllCustomers() throws SQLException {
        return customerDAO.findAll();
    }
}
