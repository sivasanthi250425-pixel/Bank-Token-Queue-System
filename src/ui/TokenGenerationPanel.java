package ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import model.Customer;
import model.ServiceType;
import model.Token;

/** Token generation screen. Saves to MySQL and enqueues into the linked queue. */
public class TokenGenerationPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static class CustomerItem {
        private final Customer customer;

        private CustomerItem(Customer customer) {
            this.customer = customer;
        }

        @Override
        public String toString() {
            return "ID " + customer.getCustomerId() + " - " + customer.getName() + " (" + customer.getPhone() + ")";
        }
    }

    private final BankTokenQueueApp app;
    private final JComboBox<CustomerItem> customerCombo = new JComboBox<>();
    private final JComboBox<ServiceType> serviceCombo = new JComboBox<>(ServiceType.values());
    private final JButton generateButton = UiTheme.primaryButton("Generate Token");
    private final JLabel resultLabel = UiTheme.subtitle("Choose a customer and service type.");

    public TokenGenerationPanel(BankTokenQueueApp app) {
        this.app = app;
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));
        setLayout(new BorderLayout(18, 18));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(UiTheme.title("Token Generation"), BorderLayout.NORTH);
        header.add(UiTheme.subtitle("A unique token number is created and added to the FIFO queue."), BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        JPanel form = UiTheme.card(UiTheme.GREEN);
        form.setLayout(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(10, 12, 10, 12);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.gridx = 0;
        constraints.gridy = 0;
        form.add(UiTheme.subtitle("Registered Customer"), constraints);
        constraints.gridx = 1;
        form.add(customerCombo, constraints);
        constraints.gridx = 0;
        constraints.gridy = 1;
        form.add(UiTheme.subtitle("Service Type"), constraints);
        constraints.gridx = 1;
        form.add(serviceCombo, constraints);

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttonRow.setOpaque(false);
        buttonRow.add(generateButton);
        constraints.gridx = 1;
        constraints.gridy = 2;
        form.add(buttonRow, constraints);
        constraints.gridy = 3;
        form.add(resultLabel, constraints);
        add(form, BorderLayout.CENTER);

        generateButton.addActionListener(e -> generate());
    }

    public void refreshCustomers() {
        app.runDatabaseTask("Loading registered customers",
                () -> app.getCustomerService().findAllCustomers(),
                this::applyCustomers);
    }

    private void applyCustomers(List<Customer> customers) {
        CustomerItem selected = customerCombo.getItemCount() > 0
                ? customerCombo.getItemAt(customerCombo.getSelectedIndex()) : null;
        int selectedId = selected == null ? 0 : selected.customer.getCustomerId();

        customerCombo.removeAllItems();
        for (Customer customer : customers) {
            customerCombo.addItem(new CustomerItem(customer));
        }
        for (int index = 0; index < customerCombo.getItemCount(); index++) {
            if (customerCombo.getItemAt(index).customer.getCustomerId() == selectedId) {
                customerCombo.setSelectedIndex(index);
                break;
            }
        }
        generateButton.setEnabled(customerCombo.getItemCount() > 0);
        if (customerCombo.getItemCount() == 0) {
            resultLabel.setText("No registered customers found. Register a customer first.");
        }
    }

    private void generate() {
        CustomerItem item = customerCombo.getItemAt(customerCombo.getSelectedIndex());
        if (item == null) {
            app.showError("Please register and select a customer first.");
            return;
        }
        ServiceType serviceType = (ServiceType) serviceCombo.getSelectedItem();
        int customerId = item.customer.getCustomerId();

        app.runDatabaseTask("Generating token",
                () -> app.getTokenService().generateToken(customerId, serviceType),
                token -> {
                    Token saved = token;
                    resultLabel.setText("Token " + saved.getTokenNumber() + " issued for "
                            + saved.getCustomerName() + " - " + saved.getServiceType().getDisplayName() + ".");
                    resultLabel.setForeground(UiTheme.GREEN);
                    app.refreshAll();
                });
    }
}
