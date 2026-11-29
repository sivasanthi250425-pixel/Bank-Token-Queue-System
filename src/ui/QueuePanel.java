package ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import model.ServiceCounter;
import model.Token;
import util.DateTimeUtils;

/** Queue management screen showing the linked queue in FIFO order. */
public class QueuePanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static class CounterItem {
        private final ServiceCounter counter;

        private CounterItem(ServiceCounter counter) {
            this.counter = counter;
        }

        @Override
        public String toString() {
            return counter.getCounterName() + " (" + counter.getStatus() + ")";
        }
    }

    private final BankTokenQueueApp app;
    private final JLabel countLabel = UiTheme.subtitle("Waiting tokens: 0");
    private final JComboBox<CounterItem> counterCombo = new JComboBox<>();
    private final JButton callButton = UiTheme.primaryButton("Call Next Token");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Position", "Token Number", "Customer", "Service Type", "Issued At"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public QueuePanel(BankTokenQueueApp app) {
        this.app = app;
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));
        setLayout(new BorderLayout(14, 14));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(UiTheme.title("Queue Management"), BorderLayout.NORTH);
        header.add(UiTheme.subtitle("Waiting tokens are stored in a custom linked queue (FIFO)."), BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        UiTheme.styleTable(table);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        add(scrollPane, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(10, 10));
        bottom.setOpaque(false);
        bottom.add(countLabel, BorderLayout.WEST);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        controls.add(UiTheme.subtitle("Free Counter:"));
        controls.add(counterCombo);
        controls.add(callButton);
        bottom.add(controls, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);

        callButton.addActionListener(e -> callNext());
    }

    public void refresh() {
        List<Token> tokens = app.getTokenService().getWaitingTokens();
        tableModel.setRowCount(0);
        for (int index = 0; index < tokens.size(); index++) {
            Token token = tokens.get(index);
            tableModel.addRow(new Object[]{
                    index + 1,
                    token.getTokenNumber(),
                    token.getCustomerName(),
                    token.getServiceType().getDisplayName(),
                    DateTimeUtils.format(token.getIssuedAt())
            });
        }
        countLabel.setText("Waiting tokens: " + tokens.size());
        refreshCounters(tokens.size());
    }

    private void refreshCounters(int waitingCount) {
        app.runDatabaseTask("Loading free counters",
                () -> app.getCounterService().findAllCounters(),
                counters -> applyCounters(counters, waitingCount));
    }

    private void applyCounters(List<ServiceCounter> counters, int waitingCount) {
        CounterItem selected = counterCombo.getItemCount() > 0
                ? counterCombo.getItemAt(counterCombo.getSelectedIndex()) : null;
        int selectedId = selected == null ? 0 : selected.counter.getCounterId();

        counterCombo.removeAllItems();
        for (ServiceCounter counter : counters) {
            if (counter.isFree()) {
                counterCombo.addItem(new CounterItem(counter));
            }
        }
        for (int index = 0; index < counterCombo.getItemCount(); index++) {
            if (counterCombo.getItemAt(index).counter.getCounterId() == selectedId) {
                counterCombo.setSelectedIndex(index);
                break;
            }
        }
        callButton.setEnabled(counterCombo.getItemCount() > 0 && waitingCount > 0);
    }

    private void callNext() {
        CounterItem item = counterCombo.getItemAt(counterCombo.getSelectedIndex());
        if (item == null) {
            app.showError("No FREE counter is available. Complete a service first.");
            return;
        }
        int counterId = item.counter.getCounterId();
        String counterName = item.counter.getCounterName();

        app.runDatabaseTask("Calling next token",
                () -> app.getTokenService().callNextToken(counterId),
                token -> {
                    JOptionPane.showMessageDialog(this,
                            "Token " + token.getTokenNumber() + " assigned to " + counterName + ".",
                            "Token Called", JOptionPane.INFORMATION_MESSAGE);
                    app.refreshAll();
                });
    }
}
