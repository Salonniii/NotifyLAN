package com.notifylan.server;

import com.notifylan.common.Notification;
import com.notifylan.common.Priority;
import com.notifylan.common.Theme;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** NotifyLAN Server - administrator window (main class of the server application). */
public class ServerApp extends JFrame implements ServerListener {

    private final ServerConfig config = new ServerConfig();
    private final Database database = new Database(config);
    private final NotifyServer server = new NotifyServer(database, this);

    private final DefaultListModel<String> clientsModel = new DefaultListModel<>();
    private final JList<String> clientsList = new JList<>(clientsModel);
    private final JLabel clientsTitle = Theme.label("Online Clients (0)", Theme.SECTION_FONT, Theme.TITLE);

    private final JRadioButton broadcastRadio = new JRadioButton("Broadcast to all clients", true);
    private final JRadioButton privateRadio = new JRadioButton("Private to selected client");
    private final JComboBox<Priority> priorityBox = new JComboBox<>(Priority.values());
    private final JTextArea messageArea = new JTextArea(4, 30);

    private final JTextArea logArea = new JTextArea();
    private final DefaultTableModel historyModel = new DefaultTableModel(
            new String[]{"ID", "Time", "Type", "Priority", "To", "Message"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    private final JLabel serverStatus = Theme.label("Stopped", new Font("Segoe UI", Font.BOLD, 17), Theme.BAD);
    private final JLabel dbStatus = Theme.label("Database: -", Theme.SMALL_BOLD, Theme.SUBTITLE);
    private final JButton startStopButton = Theme.button("START SERVER");

    public ServerApp() {
        super("NotifyLAN - Server");
        setIconImages(Theme.icons());
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(800, 520));

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(22, 32, 22, 32));
        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildCenter(), BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);
        setContentPane(root);
        pack();
        Rectangle scr = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(getWidth(), scr.width), Math.min(getHeight(), scr.height));
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { exit(); }
        });

        connectDatabase();
        startServer();   // start automatically so the demo is one click
    }

    // ---------------------------------------------------------------- layout

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(Theme.header("NotifyLAN Server", "LAN Notice & Notification System  -  Administrator"),
                BorderLayout.WEST);

        JPanel status = new JPanel();
        status.setLayout(new BoxLayout(status, BoxLayout.Y_AXIS));
        status.setBackground(Theme.OK_BG);
        status.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(187, 232, 205)),
                BorderFactory.createEmptyBorder(12, 22, 12, 22)));
        status.add(Theme.label("●  SERVER", Theme.SMALL_BOLD, Theme.OK));
        status.add(Box.createVerticalStrut(4));
        status.add(serverStatus);
        status.add(Box.createVerticalStrut(4));
        status.add(dbStatus);
        header.add(status, BorderLayout.EAST);
        return header;
    }

    private JComponent buildCenter() {
        // Online clients card
        JPanel clientsCard = Theme.card();
        clientsCard.add(clientsTitle, BorderLayout.NORTH);
        clientsList.setFont(Theme.BODY_FONT);
        clientsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        clientsList.addListSelectionListener(e -> {
            if (clientsList.getSelectedIndex() >= 0) privateRadio.setSelected(true);
        });
        clientsCard.add(new JScrollPane(clientsList), BorderLayout.CENTER);
        clientsCard.add(Theme.label("Select a client to send a private message", Theme.SMALL_BOLD,
                Theme.SUBTITLE), BorderLayout.SOUTH);
        clientsCard.setPreferredSize(new Dimension(320, 300));

        // Compose card
        JPanel composeCard = Theme.card();
        composeCard.add(Theme.label("Send Notification", Theme.SECTION_FONT, Theme.TITLE), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 0, 4, 10);
        g.anchor = GridBagConstraints.WEST;

        ButtonGroup group = new ButtonGroup();
        group.add(broadcastRadio);
        group.add(privateRadio);
        for (JRadioButton r : new JRadioButton[]{broadcastRadio, privateRadio}) {
            r.setOpaque(false);
            r.setFont(Theme.BODY_FONT);
        }
        g.gridx = 0; g.gridy = 0; form.add(broadcastRadio, g);
        g.gridx = 1; form.add(privateRadio, g);

        g.gridx = 0; g.gridy = 1; form.add(Theme.label("Priority", Theme.BODY_FONT, Theme.TITLE), g);
        priorityBox.setSelectedItem(Priority.NORMAL);
        priorityBox.setFont(Theme.BODY_FONT);
        g.gridx = 1; form.add(priorityBox, g);

        messageArea.setFont(Theme.BODY_FONT);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        g.gridx = 0; g.gridy = 2; g.gridwidth = 2; g.weightx = 1; g.weighty = 1;
        g.fill = GridBagConstraints.BOTH;
        JScrollPane msgScroll = new JScrollPane(messageArea);
        msgScroll.setBorder(BorderFactory.createTitledBorder("Message (e.g. Java Lab starts at 2:00 PM)"));
        form.add(msgScroll, g);
        composeCard.add(form, BorderLayout.CENTER);

        JButton send = Theme.button("SEND NOTIFICATION");
        send.addActionListener(e -> sendNotification());
        JPanel sendRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        sendRow.setOpaque(false);
        sendRow.add(send);
        composeCard.add(sendRow, BorderLayout.SOUTH);

        JPanel top = new JPanel(new BorderLayout(16, 0));
        top.setOpaque(false);
        top.add(clientsCard, BorderLayout.WEST);
        top.add(composeCard, BorderLayout.CENTER);

        // Log + history tabs
        logArea.setEditable(false);
        logArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        JTable historyTable = new JTable(historyModel);
        historyTable.setRowHeight(24);
        historyTable.setFont(Theme.BODY_FONT);
        historyTable.getColumnModel().getColumn(0).setMaxWidth(50);
        historyTable.getColumnModel().getColumn(1).setPreferredWidth(140);
        historyTable.getColumnModel().getColumn(5).setPreferredWidth(380);
        historyTable.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, s, f, r, c);
                if (!s) comp.setForeground(Priority.fromString(String.valueOf(v)).getColor());
                return comp;
            }
        });

        JPanel historyPanel = new JPanel(new BorderLayout(0, 6));
        historyPanel.setOpaque(false);
        historyPanel.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        JButton refresh = Theme.secondaryButton("REFRESH");
        refresh.addActionListener(e -> refreshHistory());
        JButton clear = Theme.secondaryButton("CLEAR HISTORY");
        clear.addActionListener(e -> clearHistory());
        JPanel histButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        histButtons.setOpaque(false);
        histButtons.add(clear);
        histButtons.add(refresh);
        historyPanel.add(histButtons, BorderLayout.SOUTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.BODY_FONT);
        tabs.addTab("Activity Log", new JScrollPane(logArea));
        tabs.addTab("Notification History", historyPanel);
        tabs.addChangeListener(e -> { if (tabs.getSelectedIndex() == 1) refreshHistory(); });
        tabs.setPreferredSize(new Dimension(900, 150));

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);
        center.add(top, BorderLayout.CENTER);
        center.add(tabs, BorderLayout.SOUTH);
        return center;
    }

    private JComponent buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(Theme.label("●  Server IP: " + localAddresses() + "   |   TCP 5050, UDP 5051",
                new Font("Segoe UI", Font.ITALIC, 14), Theme.SUBTITLE), BorderLayout.WEST);

        JButton dbButton = Theme.secondaryButton("DATABASE SETTINGS");
        dbButton.addActionListener(e -> showDatabaseSettings());
        startStopButton.addActionListener(e -> {
            if (server.isRunning()) stopServer(); else startServer();
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(dbButton);
        buttons.add(startStopButton);
        footer.add(buttons, BorderLayout.EAST);
        return footer;
    }

    // ---------------------------------------------------------------- actions

    private void connectDatabase() {
        if (database.connect()) {
            dbStatus.setText("Database: MySQL connected");
            dbStatus.setForeground(Theme.OK);
            onLog("Connected to MySQL database");
        } else {
            dbStatus.setText("Database: offline (history kept in memory)");
            dbStatus.setForeground(Theme.BAD);
            onLog("MySQL not available: " + database.getLastError());
        }
    }

    private void startServer() {
        try {
            server.start();
            serverStatus.setText("Running");
            serverStatus.setForeground(Theme.OK);
            startStopButton.setText("STOP SERVER");
        } catch (Exception e) {
            onLog("Could not start server: " + e.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Could not start the server on port 5050.\n" + e.getMessage()
                            + "\n\nIs another NotifyLAN Server already running?",
                    "NotifyLAN Server", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void stopServer() {
        server.stop();
        serverStatus.setText("Stopped");
        serverStatus.setForeground(Theme.BAD);
        startStopButton.setText("START SERVER");
    }

    private void sendNotification() {
        String msg = messageArea.getText().trim();
        if (msg.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please type a message.", "NotifyLAN", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (msg.length() > 1000) {
            JOptionPane.showMessageDialog(this, "Message is too long (max 1000 characters).",
                    "NotifyLAN", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!server.isRunning()) {
            JOptionPane.showMessageDialog(this, "Start the server first.", "NotifyLAN", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Priority p = (Priority) priorityBox.getSelectedItem();
        String admin = config.getAdminName();

        if (broadcastRadio.isSelected()) {
            int count = server.broadcast(admin, p, msg);
            if (count == 0) {
                JOptionPane.showMessageDialog(this, "No clients are online. The notice was saved to history.",
                        "NotifyLAN", JOptionPane.INFORMATION_MESSAGE);
            }
        } else {
            String selected = clientsList.getSelectedValue();
            if (selected == null) {
                JOptionPane.showMessageDialog(this, "Select a client in the Online Clients list.",
                        "NotifyLAN", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String name = selected.substring(0, selected.lastIndexOf("  -  "));
            if (!server.sendPrivate(admin, name, p, msg)) {
                JOptionPane.showMessageDialog(this, name + " is no longer online.",
                        "NotifyLAN", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }
        messageArea.setText("");
        refreshHistory();
    }

    private void refreshHistory() {
        new SwingWorker<List<Notification>, Void>() {
            @Override protected List<Notification> doInBackground() { return database.allHistory(500); }
            @Override protected void done() {
                try {
                    historyModel.setRowCount(0);
                    for (Notification n : get()) {
                        historyModel.addRow(new Object[]{n.getId(), n.getTimeText(), n.getType(),
                                n.getPriority().name(), n.getRecipient(), n.getMessage()});
                    }
                } catch (Exception e) {
                    onLog("History error: " + e.getMessage());
                }
            }
        }.execute();
    }

    private void clearHistory() {
        int ok = JOptionPane.showConfirmDialog(this, "Delete ALL notification history?",
                "NotifyLAN", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) {
            database.clearHistory();
            refreshHistory();
            onLog("History cleared");
        }
    }

    private void showDatabaseSettings() {
        JTextField url = new JTextField(config.getDbUrl(), 40);
        JTextField user = new JTextField(config.getDbUser());
        JPasswordField pass = new JPasswordField(config.getDbPassword());
        JPanel p = new JPanel(new GridLayout(0, 1, 4, 4));
        p.add(new JLabel("JDBC URL:")); p.add(url);
        p.add(new JLabel("User:")); p.add(user);
        p.add(new JLabel("Password:")); p.add(pass);
        p.add(new JLabel("Saved in: " + ServerConfig.getFile()));
        int r = JOptionPane.showConfirmDialog(this, p, "MySQL Database Settings",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r == JOptionPane.OK_OPTION) {
            config.setDb(url.getText().trim(), user.getText().trim(), new String(pass.getPassword()));
            config.save();
            connectDatabase();
            refreshHistory();
        }
    }

    private void exit() {
        int ok = JOptionPane.showConfirmDialog(this,
                "Stop the NotifyLAN server and exit?\nAll clients will be disconnected.",
                "NotifyLAN Server", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) {
            server.stop();
            database.close();
            dispose();
            System.exit(0);
        }
    }

    private static String localAddresses() {
        List<String> ips = new ArrayList<>();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address) ips.add(a.getHostAddress());
                }
            }
        } catch (Exception ignored) { }
        return ips.isEmpty() ? "127.0.0.1" : String.join(", ", ips);
    }

    // ---------------------------------------------------------------- ServerListener (any thread)

    @Override
    public void onLog(String message) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        SwingUtilities.invokeLater(() -> {
            logArea.append("[" + time + "] " + message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    @Override
    public void onClientsChanged() {
        SwingUtilities.invokeLater(() -> {
            String selected = clientsList.getSelectedValue();
            clientsModel.clear();
            for (String c : server.getOnlineClients()) clientsModel.addElement(c);
            clientsTitle.setText("Online Clients (" + clientsModel.size() + ")");
            if (selected != null) clientsList.setSelectedValue(selected, false);
        });
    }

    public static void main(String[] args) {
        Theme.useSystemLookAndFeel();
        SwingUtilities.invokeLater(() -> new ServerApp().setVisible(true));
    }
}
