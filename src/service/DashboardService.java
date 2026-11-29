package service;

import java.sql.SQLException;

import dao.CounterDAO;
import dao.CustomerDAO;
import dao.TokenDAO;
import model.DashboardStats;
import model.TokenStatus;

/** Loads the numbers and counter cards displayed on the dashboard. */
public class DashboardService {
    private final CustomerDAO customerDAO;
    private final TokenDAO tokenDAO;
    private final CounterDAO counterDAO;

    public DashboardService() {
        this(new CustomerDAO(), new TokenDAO(), new CounterDAO());
    }

    public DashboardService(CustomerDAO customerDAO, TokenDAO tokenDAO, CounterDAO counterDAO) {
        this.customerDAO = customerDAO;
        this.tokenDAO = tokenDAO;
        this.counterDAO = counterDAO;
    }

    public DashboardStats load() throws SQLException {
        return new DashboardStats(
                customerDAO.countAll(),
                tokenDAO.countByStatus(TokenStatus.WAITING),
                tokenDAO.countByStatus(TokenStatus.SERVING),
                tokenDAO.countByStatus(TokenStatus.COMPLETED),
                counterDAO.findAll());
    }
}
