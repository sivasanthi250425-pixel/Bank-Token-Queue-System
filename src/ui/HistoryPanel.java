package ui;

import java.awt.BorderLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import model.Token;
import util.DateTimeUtils;

/** Completed token history screen. */
public class HistoryPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final BankTokenQueueApp app;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Token", "Customer", "Phone", "Counter", "Service Type", "Completed At"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public HistoryPanel(BankTokenQueueApp app) {
        this.app = app;
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));
        setLayout(new BorderLayout(14, 14));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(UiTheme.title("Completed Token History"), BorderLayout.NORTH);
        header.add(UiTheme.subtitle("All completed services saved in MySQL."), BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        UiTheme.styleTable(table);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        add(scrollPane, BorderLayout.CENTER);
    }

    public void refresh() {
        app.runDatabaseTask("Loading completed token history",
                () -> app.getTokenService().findCompletedHistory(),
                this::render);
    }

    private void render(List<Token> tokens) {
        tableModel.setRowCount(0);
        for (Token token : tokens) {
            tableModel.addRow(new Object[]{
                    token.getTokenNumber(),
                    token.getCustomerName(),
                    token.getPhone(),
                    token.getCounterName() == null ? "-" : token.getCounterName(),
                    token.getServiceType().getDisplayName(),
                    DateTimeUtils.format(token.getCompletedAt())
            });
        }
    }
}
