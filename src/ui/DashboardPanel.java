package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import model.DashboardStats;
import model.ServiceCounter;

/** Dashboard screen: totals and three service counter cards. */
public class DashboardPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final BankTokenQueueApp app;
    private final JLabel customersValue = UiTheme.valueLabel("0");
    private final JLabel waitingValue = UiTheme.valueLabel("0");
    private final JLabel servingValue = UiTheme.valueLabel("0");
    private final JLabel completedValue = UiTheme.valueLabel("0");
    private final JLabel availableCountersLabel = UiTheme.subtitle("Available counters: 0 of 0");
    private final JPanel counterCards = new JPanel(new GridLayout(1, 3, 16, 16));

    public DashboardPanel(BankTokenQueueApp app) {
        this.app = app;
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));
        setLayout(new BorderLayout(18, 18));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(UiTheme.title("Dashboard"), BorderLayout.NORTH);
        header.add(UiTheme.subtitle("Live overview of customers, tokens and service counters"), BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        JPanel stats = new JPanel(new GridLayout(2, 2, 16, 16));
        stats.setOpaque(false);
        stats.add(statCard("Total Customers", customersValue, UiTheme.BLUE));
        stats.add(statCard("Waiting Tokens", waitingValue, UiTheme.AMBER));
        stats.add(statCard("Serving Tokens", servingValue, UiTheme.GREEN));
        stats.add(statCard("Completed Tokens", completedValue, UiTheme.NAVY_LIGHT));
        add(stats, BorderLayout.CENTER);

        JPanel countersSection = new JPanel(new BorderLayout(10, 10));
        countersSection.setOpaque(false);
        countersSection.add(availableCountersLabel, BorderLayout.NORTH);
        counterCards.setOpaque(false);
        countersSection.add(counterCards, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(10, 10));
        bottom.setOpaque(false);
        bottom.add(countersSection, BorderLayout.CENTER);
        JButton refresh = UiTheme.secondaryButton("Refresh Dashboard");
        refresh.addActionListener(e -> refresh());
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonRow.setOpaque(false);
        buttonRow.add(refresh);
        bottom.add(buttonRow, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);
    }

    public void refresh() {
        app.runDatabaseTask("Loading dashboard numbers",
                () -> app.getDashboardService().load(),
                this::render);
    }

    private void render(DashboardStats stats) {
        customersValue.setText(String.valueOf(stats.getTotalCustomers()));
        waitingValue.setText(String.valueOf(stats.getWaitingTokens()));
        servingValue.setText(String.valueOf(stats.getServingTokens()));
        completedValue.setText(String.valueOf(stats.getCompletedTokens()));

        int freeCounters = 0;
        for (ServiceCounter counter : stats.getCounters()) {
            if (counter.isFree()) {
                freeCounters++;
            }
        }
        availableCountersLabel.setText("Available counters: " + freeCounters + " of " + stats.getCounters().size());

        counterCards.removeAll();
        if (stats.getCounters().isEmpty()) {
            counterCards.add(UiTheme.subtitle("No service counters configured."));
        } else {
            for (ServiceCounter counter : stats.getCounters()) {
                counterCards.add(counterCard(counter));
            }
        }
        counterCards.revalidate();
        counterCards.repaint();
    }

    private JPanel statCard(String title, JLabel value, Color accent) {
        JPanel card = UiTheme.card(accent);
        JLabel label = UiTheme.subtitle(title);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        card.add(label, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JPanel counterCard(ServiceCounter counter) {
        JPanel card = UiTheme.card(counter.isFree() ? UiTheme.GREEN : UiTheme.RED);
        JLabel name = UiTheme.subtitle(counter.getCounterName());
        name.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        name.setForeground(UiTheme.NAVY);

        JLabel status = new JLabel(counter.getStatus().name(), javax.swing.SwingConstants.CENTER);
        status.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        status.setForeground(counter.isFree() ? UiTheme.GREEN : UiTheme.RED);

        card.add(name, BorderLayout.NORTH);
        card.add(status, BorderLayout.CENTER);
        return card;
    }
}
