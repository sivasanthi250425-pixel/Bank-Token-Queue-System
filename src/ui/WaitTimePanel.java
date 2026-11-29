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
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import model.ServiceCounter;
import model.Token;
import model.WaitTimeEstimate;

/** Wait time estimation screen using customers ahead and FREE counters. */
public class WaitTimePanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static class TokenItem {
        private final Token token;

        private TokenItem(Token token) {
            this.token = token;
        }

        @Override
        public String toString() {
            return token.getTokenNumber() + " - " + token.getCustomerName() + " - " + token.getServiceType().getDisplayName();
        }
    }

    private final BankTokenQueueApp app;
    private final JComboBox<TokenItem> tokenCombo = new JComboBox<>();
    private final JSpinner averageSpinner;
    private final JLabel counterLabel = UiTheme.subtitle("Free counters: 0");
    private final JLabel estimateLabel = UiTheme.valueLabel("-");
    private final JLabel detailLabel = UiTheme.subtitle("Estimate is approximate; actual service time may vary.");
    private int availableCounters = 0;

    public WaitTimePanel(BankTokenQueueApp app) {
        this.app = app;
        averageSpinner = new JSpinner(new SpinnerNumberModel(app.getAverageServiceMinutes(), 1, 60, 1));
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));
        setLayout(new BorderLayout(18, 18));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(UiTheme.title("Wait Time Estimation"), BorderLayout.NORTH);
        header.add(UiTheme.subtitle("Customers ahead are divided by FREE counters; average service duration is configurable."), BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        JPanel form = UiTheme.card(UiTheme.AMBER);
        form.setLayout(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(10, 12, 10, 12);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.gridx = 0;
        constraints.gridy = 0;
        form.add(UiTheme.subtitle("Waiting Token"), constraints);
        constraints.gridx = 1;
        form.add(tokenCombo, constraints);
        constraints.gridx = 0;
        constraints.gridy = 1;
        form.add(UiTheme.subtitle("Average Service Minutes"), constraints);
        constraints.gridx = 1;
        form.add(averageSpinner, constraints);
        constraints.gridx = 1;
        constraints.gridy = 2;
        form.add(counterLabel, constraints);

        JButton calculateButton = UiTheme.primaryButton("Calculate Estimate");
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttonRow.setOpaque(false);
        buttonRow.add(calculateButton);
        constraints.gridy = 3;
        form.add(buttonRow, constraints);
        constraints.gridy = 4;
        form.add(estimateLabel, constraints);
        constraints.gridy = 5;
        form.add(detailLabel, constraints);
        add(form, BorderLayout.CENTER);

        calculateButton.addActionListener(e -> calculate());
        tokenCombo.addActionListener(e -> calculate());
        averageSpinner.addChangeListener(e -> calculate());
    }

    public void refresh() {
        app.runDatabaseTask("Loading counters for wait estimate",
                () -> app.getCounterService().findAllCounters(),
                this::applyCounters);
    }

    private void applyCounters(List<ServiceCounter> counters) {
        int free = 0;
        for (ServiceCounter counter : counters) {
            if (counter.isFree()) {
                free++;
            }
        }
        availableCounters = free;
        counterLabel.setText("Free counters: " + free + (free == 0 ? " (estimate assumes one)" : ""));
        refreshTokens();
    }

    public void refreshTokens() {
        TokenItem selected = tokenCombo.getItemCount() > 0
                ? tokenCombo.getItemAt(tokenCombo.getSelectedIndex()) : null;
        int selectedId = selected == null ? 0 : selected.token.getTokenId();

        List<Token> waitingTokens = app.getTokenService().getWaitingTokens();
        tokenCombo.removeAllItems();
        for (Token token : waitingTokens) {
            tokenCombo.addItem(new TokenItem(token));
        }
        for (int index = 0; index < tokenCombo.getItemCount(); index++) {
            if (tokenCombo.getItemAt(index).token.getTokenId() == selectedId) {
                tokenCombo.setSelectedIndex(index);
                break;
            }
        }
        calculate();
    }

    private void calculate() {
        TokenItem item = tokenCombo.getItemCount() > 0
                ? tokenCombo.getItemAt(tokenCombo.getSelectedIndex()) : null;
        int minutes = (Integer) averageSpinner.getValue();
        WaitTimeEstimate estimate = app.getWaitTimeService().estimate(
                item == null ? null : item.token, minutes, availableCounters);
        if (estimate.getToken() == null) {
            estimateLabel.setText("No waiting tokens");
            detailLabel.setText("Generate a token to see an estimated wait time.");
            return;
        }
        estimateLabel.setText("About " + estimate.getEstimatedMinutes() + " minute(s)");
        detailLabel.setText(estimate.getSummary() + " Estimate is approximate; actual time may vary.");
    }
}
