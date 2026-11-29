package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import model.ServiceCounter;
import model.Token;
import util.DateTimeUtils;

/** Counter management screen with Call Next and Complete Service actions. */
public class CounterPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static class CounterSnapshot {
        private final List<ServiceCounter> counters;
        private final Map<Integer, Token> servingTokens;

        private CounterSnapshot(List<ServiceCounter> counters, Map<Integer, Token> servingTokens) {
            this.counters = counters;
            this.servingTokens = servingTokens;
        }
    }

    private class CounterCard extends JPanel {
        private static final long serialVersionUID = 1L;

        private final ServiceCounter counter;
        private final Token servingToken;

        private CounterCard(ServiceCounter counter, Token servingToken) {
            this.counter = counter;
            this.servingToken = servingToken;
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(4, 0, 0, 0, counter.isFree() ? UiTheme.GREEN : UiTheme.RED),
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(UiTheme.BORDER),
                            BorderFactory.createEmptyBorder(16, 16, 16, 16))));
            setLayout(new BorderLayout(10, 10));

            JLabel name = new JLabel(counter.getCounterName(), SwingConstants.CENTER);
            name.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
            name.setForeground(UiTheme.NAVY);
            add(name, BorderLayout.NORTH);

            JPanel details = new JPanel(new GridLayout(3, 1, 4, 4));
            details.setOpaque(false);
            JLabel status = new JLabel("Status: " + counter.getStatus().name(), SwingConstants.CENTER);
            status.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            status.setForeground(counter.isFree() ? UiTheme.GREEN : UiTheme.RED);
            JLabel current = new JLabel(servingToken == null
                    ? "Current token: -" : "Current token: " + servingToken.getTokenNumber(), SwingConstants.CENTER);
            JLabel since = new JLabel(servingToken == null
                    ? "" : "Issued: " + DateTimeUtils.format(servingToken.getIssuedAt()), SwingConstants.CENTER);
            since.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
            details.add(status);
            details.add(current);
            details.add(since);
            add(details, BorderLayout.CENTER);

            JButton callButton = UiTheme.secondaryButton("Call Next Token");
            callButton.setEnabled(counter.isFree());
            callButton.addActionListener(e -> callNext(counter));

            JButton completeButton = UiTheme.primaryButton("Complete Service");
            completeButton.setEnabled(!counter.isFree());
            completeButton.addActionListener(e -> complete(counter));

            JPanel actions = new JPanel(new GridLayout(1, 2, 8, 8));
            actions.setOpaque(false);
            actions.add(callButton);
            actions.add(completeButton);
            add(actions, BorderLayout.SOUTH);
        }
    }

    private final BankTokenQueueApp app;
    private final JPanel cards = new JPanel(new GridLayout(1, 3, 16, 16));

    public CounterPanel(BankTokenQueueApp app) {
        this.app = app;
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));
        setLayout(new BorderLayout(16, 16));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(UiTheme.title("Service Counter Management"), BorderLayout.NORTH);
        header.add(UiTheme.subtitle("A FREE counter can call the next FIFO token. A BUSY counter can complete its service."), BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        cards.setOpaque(false);
        add(cards, BorderLayout.CENTER);
    }

    public void refresh() {
        app.runDatabaseTask("Loading service counters", () -> {
            List<ServiceCounter> counters = app.getCounterService().findAllCounters();
            Map<Integer, Token> servingTokens = new HashMap<>();
            for (ServiceCounter counter : counters) {
                Token serving = app.getTokenService().findServingToken(counter.getCounterId());
                if (serving != null) {
                    servingTokens.put(counter.getCounterId(), serving);
                }
            }
            return new CounterSnapshot(counters, servingTokens);
        }, snapshot -> {
            cards.removeAll();
            if (snapshot.counters.isEmpty()) {
                cards.add(UiTheme.subtitle("No service counters configured."));
            } else {
                for (ServiceCounter counter : snapshot.counters) {
                    cards.add(new CounterCard(counter, snapshot.servingTokens.get(counter.getCounterId())));
                }
            }
            cards.revalidate();
            cards.repaint();
        });
    }

    private void callNext(ServiceCounter counter) {
        app.runDatabaseTask("Calling next token",
                () -> app.getTokenService().callNextToken(counter.getCounterId()),
                token -> {
                    JOptionPane.showMessageDialog(this,
                            "Token " + token.getTokenNumber() + " assigned to " + counter.getCounterName() + ".",
                            "Token Called", JOptionPane.INFORMATION_MESSAGE);
                    app.refreshAll();
                });
    }

    private void complete(ServiceCounter counter) {
        app.runDatabaseTask("Completing service",
                () -> app.getTokenService().completeService(counter.getCounterId()),
                token -> {
                    JOptionPane.showMessageDialog(this,
                            "Token " + token.getTokenNumber() + " completed at " + counter.getCounterName() + ".",
                            "Service Completed", JOptionPane.INFORMATION_MESSAGE);
                    app.refreshAll();
                });
    }
}
