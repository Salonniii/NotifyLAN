package com.notifylan.common;

import java.awt.Color;

/** Notification priority levels. HIGH and URGENT pop up on the client. */
public enum Priority {
    LOW(new Color(100, 116, 139)),
    NORMAL(new Color(37, 99, 235)),
    HIGH(new Color(234, 88, 12)),
    URGENT(new Color(220, 38, 38));

    private final Color color;

    Priority(Color color) { this.color = color; }

    public Color getColor() { return color; }

    public boolean isPopup() { return this == HIGH || this == URGENT; }

    public static Priority fromString(String s) {
        try {
            return Priority.valueOf(s.trim().toUpperCase());
        } catch (Exception e) {
            return NORMAL;
        }
    }
}
