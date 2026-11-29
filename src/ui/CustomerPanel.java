package ui;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

import model.Customer;
import util.DateTimeUtils;
import util.ValidationUtils;

/** Customer registration screen with a table of registered customers. */
public class CustomerPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final BankTokenQueueApp app;
    private final JTextField nameField = new JTextField(24);
    private final JTextField phoneField = new JTextField(24);
    private final JLabel resultLabel = UiTheme.subtitle("Enter customer details to register.");
    private final JButton registerButton = UiTheme.primaryButton("Register Customer");

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Customer ID", "Name", "Phone", "Registered At"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JLabel countLabel = UiTheme.subtitle("Registered customers: 0");

    public CustomerPanel(BankTokenQueueApp app) {
        this.app = app;
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));
        setLayout(new BorderLayout(18, 18));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(UiTheme.title("Customer Registration"), BorderLayout.NORTH);
        header.add(UiTheme.subtitle("Register a customer, then view all registered customers below."), BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        JPanel form = UiTheme.card(UiTheme.BLUE);
        form.setLayout(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(10, 12, 10, 12);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.gridx = 0;
        constraints.gridy = 0;
        form.add(UiTheme.subtitle("Customer Name"), constraints);
        constraints.gridx = 1;
        form.add(nameField, constraints);
        constraints.gridx = 0;
        constraints.gridy = 1;
        form.add(UiTheme.subtitle("Phone Number"), constraints);
        constraints.gridx = 1;
        form.add(phoneField, constraints);
        constraints.gridx = 1;
        constraints.gridy = 2;
        form.add(registerButton, constraints);
        constraints.gridy = 3;
        resultLabel.setVerticalAlignment(SwingConstants.TOP);
        form.add(resultLabel, constraints);

        JPanel center = new JPanel(new BorderLayout(14, 14));
        center.setOpaque(false);
        center.add(form, BorderLayout.NORTH);

        JPanel listPanel = new JPanel(new BorderLayout(8, 8));
        listPanel.setOpaque(false);
        listPanel.add(UiTheme.subtitle("Registered Customers"), BorderLayout.NORTH);
        UiTheme.styleTable(table);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        listPanel.add(scrollPane, BorderLayout.CENTER);
        listPanel.add(countLabel, BorderLayout.SOUTH);
        center.add(listPanel, BorderLayout.CENTER);

        add(center, BorderLayout.CENTER);
        registerButton.addActionListener(e -> registerCustomer());
    }

    public void refresh() {
        app.runDatabaseTask("Loading registered customers",
                () -> app.getCustomerService().findAllCustomers(),
                this::renderCustomers);
    }

    private void renderCustomers(List<Customer> customers) {
        tableModel.setRowCount(0);
        for (Customer customer : customers) {
            tableModel.addRow(new Object[]{
                    customer.getCustomerId(),
                    customer.getName(),
                    customer.getPhone(),
                    DateTimeUtils.format(customer.getCreatedAt())
            });
        }
        countLabel.setText("Registered customers: " + customers.size());
    }

    private void registerCustomer() {
        String name = nameField.getText();
        String phone = phoneField.getText();
        try {
            ValidationUtils.requireName(name);
            ValidationUtils.requirePhone(phone);
        } catch (IllegalArgumentException e) {
            resultLabel.setText(e.getMessage());
            resultLabel.setForeground(UiTheme.RED);
            return;
        }

        app.runDatabaseTask("Registering customer",
                () -> app.getCustomerService().registerCustomer(name, phone),
                customer -> {
                    Customer saved = customer;
                    resultLabel.setText("Registered " + saved.getName() + " with customer ID " + saved.getCustomerId() + ".");
                    resultLabel.setForeground(UiTheme.GREEN);
                    nameField.setText("");
                    phoneField.setText("");
                    app.refreshAll();
                });
    }
}
