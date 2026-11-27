package com.notifylan.client;

import com.notifylan.common.Notification;
import com.notifylan.common.Priority;
import com.notifylan.common.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

/** NotifyLAN Client - receives notifications from the server (main class of the client app). */
public class ClientApp extends JFrame implements ClientConnection.Listener {

    private final DefaultListModel<Notification> model = new DefaultListModel<>();
    private final JList<Notification> list = new JList<>(model);
    private final JLabel statusLabel = Theme.label("Searching...", new Font("Segoe UI", Font.BOLD, 17), Theme.BAD);
    private final JLabel onlineLabel = Theme.label(" ", Theme.SMALL_BOLD, Theme.SUBTITLE);
    private final JLabel footerLabel;
    private final ClientConnection connection;

    public ClientApp(String clientName) {
        super("NotifyLAN - Client");
        setIconImages(Theme.icons());
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(700, 480));

        footerLabel = Theme.label("●  Notifications are delivered instantly over the LAN   |   You: " + clientName,
                new Font("Segoe UI", Font.ITALIC, 14), Theme.SUBTITLE);

        JPanel root = new JPanel(new BorderLayout(0, 24));
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(30, 44, 30, 44));
        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildNotifications(), BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);
        setContentPane(root);
        Rectangle scr = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1250, scr.width), Math.min(900, scr.height));
        setLocationRelativeTo(null);

        connection = new ClientConnection(clientName, this);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                connection.shutdown();
                dispose();
                System.exit(0);
            }
        });
        connection.start();
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(Theme.header("NotifyLAN", "LAN Notice & Notification System"), BorderLayout.WEST);

        JPanel status = new JPanel();
        status.setLayout(new BoxLayout(status, BoxLayout.Y_AXIS));
        status.setBackground(Theme.OK_BG);
        status.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(187, 232, 205)),
                BorderFactory.createEmptyBorder(14, 26, 14, 26)));
        status.add(Theme.label("●  CONNECTION", Theme.SMALL_BOLD, Theme.OK));
        status.add(Box.createVerticalStrut(6));
        status.add(statusLabel);
        status.add(Box.createVerticalStrut(4));
        status.add(onlineLabel);
        header.add(status, BorderLayout.EAST);
        return header;
    }

    private JComponent buildNotifications() {
        JPanel card = Theme.card();
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(28, 30, 28, 30)));
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(Theme.label("Notifications", new Font("Segoe UI", Font.BOLD, 26), Theme.TITLE));
        titles.add(Theme.label("Messages received from the NotifyLAN server", Theme.SUBTITLE_FONT, Theme.SUBTITLE));
        card.add(titles, BorderLayout.NORTH);

        list.setCellRenderer(new NotificationRenderer());
        list.setBackground(new Color(248, 250, 253));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(footerLabel, BorderLayout.WEST);

        JButton connectIp = Theme.secondaryButton("SERVER IP");
        connectIp.setToolTipText("Type the server IP if automatic discovery is blocked");
        connectIp.addActionListener(e -> {
            String ip = JOptionPane.showInputDialog(this,
                    "Server IP address (leave empty for automatic discovery):", "NotifyLAN",
                    JOptionPane.QUESTION_MESSAGE);
            if (ip != null) connection.setManualHost(ip);
        });
        JButton history = Theme.button("VIEW HISTORY");
        history.addActionListener(e -> {
            if (!connection.requestHistory()) {
                JOptionPane.showMessageDialog(this, "Not connected to the server.",
                        "NotifyLAN", JOptionPane.WARNING_MESSAGE);
            }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(connectIp);
        buttons.add(history);
        footer.add(buttons, BorderLayout.EAST);
        return footer;
    }

    // ------------------------------------------------ ClientConnection.Listener (network thread)

    @Override
    public void onStatus(boolean connected, String text) {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText(connected ? "Connected" : text);
            statusLabel.setForeground(connected ? Theme.OK : Theme.BAD);
            statusLabel.setToolTipText(text);
            if (!connected) onlineLabel.setText(" ");
            else footerLabel.setText("●  Notifications are delivered instantly over the LAN   |   You: "
                    + connection.getClientName());
        });
    }

    @Override
    public void onOnlineCount(int count) {
        SwingUtilities.invokeLater(() -> onlineLabel.setText(count + " client(s) online"));
    }

    @Override
    public void onNotification(Notification n) {
        SwingUtilities.invokeLater(() -> {
            model.add(0, n);           // newest on top
            list.ensureIndexIsVisible(0);
            Toolkit.getDefaultToolkit().beep();
            if (n.getPriority().isPopup()) showPopup(n);
        });
    }

    @Override
    public void onHistory(List<Notification> history) {
        SwingUtilities.invokeLater(() -> new HistoryDialog(this, history).setVisible(true));
    }

    /** HIGH / URGENT notifications appear as an always-on-top alert. */
    private void showPopup(Notification n) {
        if (getState() == Frame.ICONIFIED) setState(Frame.NORMAL);
        toFront();
        JOptionPane pane = new JOptionPane(
                "<html><body style='width:320px'><b>" + n.getPriority() + " "
                        + (n.isPrivate() ? "private message" : "notice") + "</b> from " + escape(n.getSender())
                        + "<br><br><span style='font-size:13px'>" + escape(n.getMessage()) + "</span><br><br>"
                        + "<i>" + n.getTimeText() + "</i></body></html>",
                n.getPriority() == Priority.URGENT ? JOptionPane.ERROR_MESSAGE : JOptionPane.WARNING_MESSAGE);
        JDialog dialog = pane.createDialog(this, "NotifyLAN - " + n.getPriority() + " notification");
        dialog.setModal(false);
        dialog.setAlwaysOnTop(true);
        dialog.setVisible(true);
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }

    public static void main(String[] args) {
        Theme.useSystemLookAndFeel();
        SwingUtilities.invokeLater(() -> {
            String defaultName = System.getProperty("user.name", "Student");
            String name = (String) JOptionPane.showInputDialog(null, "Enter your name / computer name:",
                    "NotifyLAN Client", JOptionPane.QUESTION_MESSAGE,
                    new ImageIcon(Theme.logo().getScaledInstance(48, 48, Image.SCALE_SMOOTH)), null, defaultName);
            if (name == null) System.exit(0);
            if (name.isBlank()) name = defaultName;
            new ClientApp(name.trim()).setVisible(true);
        });
    }
}
