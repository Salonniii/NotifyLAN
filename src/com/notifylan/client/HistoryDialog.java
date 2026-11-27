package com.notifylan.client;

import com.notifylan.common.Notification;
import com.notifylan.common.Priority;
import com.notifylan.common.Theme;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** Shows the notification history (loaded from the server's MySQL database). */
public class HistoryDialog extends JDialog {

    public HistoryDialog(Frame owner, List<Notification> history) {
        super(owner, "NotifyLAN - Notification History", true);
        setIconImages(Theme.icons());

        DefaultTableModel model = new DefaultTableModel(new String[]{"Time", "Type", "Priority", "From", "Message"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Notification n : history) {
            model.addRow(new Object[]{n.getTimeText(), n.getType(), n.getPriority().name(), n.getSender(), n.getMessage()});
        }

        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.setFont(Theme.BODY_FONT);
        table.getColumnModel().getColumn(0).setPreferredWidth(150);
        table.getColumnModel().getColumn(4).setPreferredWidth(420);
        table.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, s, f, r, c);
                if (!s) comp.setForeground(Priority.fromString(String.valueOf(v)).getColor());
                return comp;
            }
        });

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        root.add(Theme.label("Notification History (" + history.size() + ")", Theme.SECTION_FONT, Theme.TITLE),
                BorderLayout.NORTH);
        root.add(new JScrollPane(table), BorderLayout.CENTER);
        JButton close = Theme.button("CLOSE");
        close.addActionListener(e -> dispose());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.setOpaque(false);
        south.add(close);
        root.add(south, BorderLayout.SOUTH);

        setContentPane(root);
        setSize(900, 520);
        setLocationRelativeTo(owner);
    }
}
