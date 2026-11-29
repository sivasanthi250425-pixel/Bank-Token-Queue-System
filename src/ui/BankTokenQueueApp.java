package ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;

import service.CounterService;
import service.CustomerService;
import service.DashboardService;
import service.TokenService;
import service.WaitTimeService;
import util.ConfigLoader;

/** Main Swing application and navigation controller. */
public class BankTokenQueueApp extends JFrame {
    @FunctionalInterface
    public interface DatabaseTask<T> {
        T execute() throws Exception;
    }

    private static final long serialVersionUID = 1L;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final Map<String, JButton> navigationButtons = new LinkedHashMap<>();
    private final JLabel pageTitle = new JLabel("Dashboard");
    private final JLabel statusLabel = new JLabel("Ready");
    private final JPanel glassPane;
    private int busyCount;

    private final CustomerService customerService = new CustomerService();
    private final CounterService counterService = new CounterService();
    private final TokenService tokenService = new TokenService();
    private final DashboardService dashboardService = new DashboardService();
    private final WaitTimeService waitTimeService;
    private final int averageServiceMinutes;

    private DashboardPanel dashboardPanel;
    private CustomerPanel customerPanel;
    private TokenGenerationPanel tokenPanel;
    private QueuePanel queuePanel;
    private CounterPanel counterPanel;
    private WaitTimePanel waitTimePanel;
    private HistoryPanel historyPanel;

    public static void main(String[] args) {
        System.out.println("Starting Bank Token Queue System...");
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // The application still works with the default Swing look and feel.
            }

            try {
                System.out.println("Creating main window...");
                BankTokenQueueApp app = new BankTokenQueueApp();
                System.out.println("Main window created: " + app.getTitle());
                app.setVisible(true);
                System.out.println("Main window displayed: " + app.getTitle());
                app.startup();
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null,
                        "Application could not start:\n" + safeMessage(e),
                        "Startup Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private BankTokenQueueApp() {
        averageServiceMinutes = loadAverageServiceMinutes();
        waitTimeService = new WaitTimeService(tokenService);

        setTitle("Bank Token Queue System  |  SIVASANTHI R  |  2117250020425");
        setSize(1280, 760);
        setMinimumSize(new Dimension(1050, 650));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        setContentPane(root);

        root.add(buildSidebar(), BorderLayout.WEST);
        root.add(buildMainArea(), BorderLayout.CENTER);

        glassPane = new JPanel() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                graphics.setColor(new Color(255, 255, 255, 130));
                graphics.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        glassPane.setOpaque(false);
        glassPane.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        glassPane.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                event.consume();
            }
        });
        setGlassPane(glassPane);
    }

    private static int loadAverageServiceMinutes() {
        try {
            int minutes = ConfigLoader.getInt("average.service.minutes", 5);
            if (minutes >= 1 && minutes <= 60) {
                return minutes;
            }
        } catch (Exception ignored) {
            // Use the default when the optional setting is missing or invalid.
        }
        return 5;
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout(10, 10));
        sidebar.setPreferredSize(new Dimension(240, 0));
        sidebar.setBackground(UiTheme.NAVY);
        sidebar.setBorder(BorderFactory.createEmptyBorder(24, 16, 20, 16));

        JLabel brand = new JLabel("<html><div style='text-align:center;'>"
                + "<b style='font-size:20px;color:white;'>BANK TOKEN</b><br>"
                + "<b style='font-size:20px;color:white;'>QUEUE SYSTEM</b></div></html>",
                SwingConstants.CENTER);
        brand.setBorder(BorderFactory.createEmptyBorder(0, 0, 22, 0));
        sidebar.add(brand, BorderLayout.NORTH);

        JPanel nav = new JPanel(new GridLayout(0, 1, 8, 8));
        nav.setOpaque(false);
        addNavButton(nav, "Dashboard", "Dashboard");
        addNavButton(nav, "Customer Registration", "Customer Registration");
        addNavButton(nav, "Token Generation", "Token Generation");
        addNavButton(nav, "Queue Management", "Queue Management");
        addNavButton(nav, "Service Counters", "Service Counters");
        addNavButton(nav, "Wait Time", "Wait Time");
        addNavButton(nav, "Completed History", "Completed History");
        sidebar.add(nav, BorderLayout.CENTER);

        JLabel student = new JLabel("<html><div style='color:#B9C8E0;'>"
                + "SIVASANTHI R<br>2117250020425<br>RIT Chennai - CSE</div></html>");
        student.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.PLAIN, 11));
        sidebar.add(student, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNavButton(JPanel nav, String title, String cardName) {
        JButton button = new JButton(title);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
        button.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 13));
        button.setForeground(Color.WHITE);
        button.setBackground(UiTheme.NAVY);
        button.addActionListener(e -> showCard(cardName));
        navigationButtons.put(cardName, button);
        nav.add(button);
    }

    private JPanel buildMainArea() {
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(UiTheme.BACKGROUND);

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Color.WHITE);
        topBar.setBorder(BorderFactory.createEmptyBorder(16, 26, 16, 26));
        pageTitle.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 18));
        pageTitle.setForeground(UiTheme.NAVY);
        statusLabel.setForeground(UiTheme.MUTED);
        topBar.add(pageTitle, BorderLayout.WEST);
        topBar.add(statusLabel, BorderLayout.EAST);
        main.add(topBar, BorderLayout.NORTH);

        dashboardPanel = new DashboardPanel(this);
        customerPanel = new CustomerPanel(this);
        tokenPanel = new TokenGenerationPanel(this);
        queuePanel = new QueuePanel(this);
        counterPanel = new CounterPanel(this);
        waitTimePanel = new WaitTimePanel(this);
        historyPanel = new HistoryPanel(this);

        contentPanel.add(dashboardPanel, "Dashboard");
        contentPanel.add(customerPanel, "Customer Registration");
        contentPanel.add(tokenPanel, "Token Generation");
        contentPanel.add(queuePanel, "Queue Management");
        contentPanel.add(counterPanel, "Service Counters");
        contentPanel.add(waitTimePanel, "Wait Time");
        contentPanel.add(historyPanel, "Completed History");
        main.add(contentPanel, BorderLayout.CENTER);

        showCard("Dashboard");
        return main;
    }

    private void showCard(String cardName) {
        cardLayout.show(contentPanel, cardName);
        pageTitle.setText(cardName);
        for (Map.Entry<String, JButton> entry : navigationButtons.entrySet()) {
            entry.getValue().setBackground(
                    entry.getKey().equals(cardName) ? UiTheme.NAVY_LIGHT : UiTheme.NAVY);
        }
    }

    private void startup() {
        setStatus("Restoring waiting queue from MySQL...");
        runDatabaseTask("Loading queue from MySQL",
                () -> tokenService.restoreWaitingQueue(),
                count -> {
                    setStatus("Restored " + count + " waiting token(s).");
                    refreshAll();
                });
    }

    public void refreshAll() {
        dashboardPanel.refresh();
        customerPanel.refresh();
        queuePanel.refresh();
        counterPanel.refresh();
        historyPanel.refresh();
        tokenPanel.refreshCustomers();
        waitTimePanel.refresh();
    }

    public <T> void runDatabaseTask(String message, DatabaseTask<T> task, Consumer<T> onSuccess) {
        beginBusy(message);
        SwingWorker<T, Void> worker = new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.execute();
            }

            @Override
            protected void done() {
                endBusy();
                try {
                    T result = get();
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("The operation was interrupted.");
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    showError(safeMessage(cause));
                    setStatus("Operation failed. See message above.");
                }
            }
        };
        worker.execute();
    }

    private synchronized void beginBusy(String message) {
        busyCount++;
        glassPane.setVisible(true);
        statusLabel.setText(message);
    }

    private synchronized void endBusy() {
        busyCount = Math.max(0, busyCount - 1);
        if (busyCount == 0) {
            glassPane.setVisible(false);
            statusLabel.setText("Ready");
        }
    }

    public void setStatus(String message) {
        statusLabel.setText(message);
    }

    public void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Application Message", JOptionPane.ERROR_MESSAGE);
    }

    public static String safeMessage(Throwable error) {
        if (error == null) {
            return "Unknown error.";
        }
        String message = error.getMessage();
        return message == null || message.isBlank() ? error.getClass().getSimpleName() : message;
    }

    public CustomerService getCustomerService() {
        return customerService;
    }

    public CounterService getCounterService() {
        return counterService;
    }

    public TokenService getTokenService() {
        return tokenService;
    }

    public DashboardService getDashboardService() {
        return dashboardService;
    }

    public WaitTimeService getWaitTimeService() {
        return waitTimeService;
    }

    public int getAverageServiceMinutes() {
        return averageServiceMinutes;
    }
}
