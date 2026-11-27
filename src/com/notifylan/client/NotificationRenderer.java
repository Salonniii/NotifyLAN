package com.notifylan.client;

import com.notifylan.common.Notification;
import com.notifylan.common.Theme;

import javax.swing.*;
import java.awt.*;

/** Draws each notification as a small card with a coloured priority bar. */
public class NotificationRenderer extends JPanel implements ListCellRenderer<Notification> {

    private final JLabel text = new JLabel();

    public NotificationRenderer() {
        setLayout(new BorderLayout());
        text.setFont(Theme.BODY_FONT);
        add(text, BorderLayout.CENTER);
    }

    @Override
    public Component getListCellRendererComponent(JList<? extends Notification> list, Notification n,
                                                  int index, boolean selected, boolean focus) {
        Color c = n.getPriority().getColor();
        String hex = String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
        int width = Math.max(300, list.getWidth() - 110);
        text.setText("<html><body style='width:" + width + "px'>"
                + "<span style='color:" + hex + "'><b>" + n.getPriority() + "</b></span>"
                + " &nbsp;<span style='color:#5a698c'>" + (n.isPrivate() ? "PRIVATE" : "BROADCAST")
                + " &nbsp;|&nbsp; " + ClientApp.escape(n.getSender()) + " &nbsp;|&nbsp; " + n.getTimeText()
                + "</span><br><span style='font-size:14px;color:#1b2559'>" + ClientApp.escape(n.getMessage())
                + "</span></body></html>");
        setBackground(selected ? new Color(237, 233, 254) : Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 6, 0, list.getBackground()),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 5, 0, 0, c),
                        BorderFactory.createEmptyBorder(10, 14, 10, 14))));
        return this;
    }
}
