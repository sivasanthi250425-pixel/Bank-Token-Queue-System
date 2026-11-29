package service;

import java.sql.SQLException;
import java.util.List;

import dao.CounterDAO;
import model.ServiceCounter;

/** Application service for service counters. */
public class CounterService {
    private final CounterDAO counterDAO;

    public CounterService() {
        this(new CounterDAO());
    }

    public CounterService(CounterDAO counterDAO) {
        this.counterDAO = counterDAO;
    }

    public List<ServiceCounter> findAllCounters() throws SQLException {
        return counterDAO.findAll();
    }
}
