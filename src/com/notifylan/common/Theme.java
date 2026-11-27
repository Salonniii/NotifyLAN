package com.notifylan.common;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Shared colours, fonts, logo and widget helpers (same look as the NotifyLAN client). */
public final class Theme {

    public static final Color BACKGROUND = new Color(244, 246, 251);
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(221, 226, 236);
    public static final Color TITLE = new Color(27, 37, 89);
    public static final Color SUBTITLE = new Color(90, 105, 140);
    public static final Color ACCENT = new Color(79, 47, 232);
    public static final Color OK_BG = new Color(232, 248, 240);
    public static final Color OK = new Color(22, 163, 74);
    public static final Color BAD = new Color(220, 38, 38);

    public static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 34);
    public static final Font SUBTITLE_FONT = new Font("Segoe UI", Font.PLAIN, 15);
    public static final Font SECTION_FONT = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font BODY_FONT = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font SMALL_BOLD = new Font("Segoe UI", Font.BOLD, 12);

    private Theme() { }

    /** Loads the logo from resources; draws a fallback logo if the PNG is missing. */
    public static Image logo() {
        try (InputStream in = Theme.class.getResourceAsStream("/com/notifylan/logo.png")) {
            if (in != null) return ImageIO.read(in);
        } catch (Exception ignored) { }
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(ACCENT);
        g.fillOval(0, 0, 64, 64);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 30));
        g.drawString("N", 21, 43);
        g.dispose();
        return img;
    }

    /** Window icons in several sizes so Windows picks a sharp one. */
    public static List<Image> icons() {
        Image base = logo();
        List<Image> list = new ArrayList<>();
        for (int s : new int[]{16, 24, 32, 48, 64, 128}) {
            list.add(base.getScaledInstance(s, s, Image.SCALE_SMOOTH));
        }
        return list;
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(18, 22, 18, 22));
    }

    public static JPanel card() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(CARD);
        p.setBorder(cardBorder());
        return p;
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    public static JButton button(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setBackground(ACCENT);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(12, 26, 12, 26));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        return b;
    }

    public static JButton secondaryButton(String text) {
        JButton b = button(text);
        b.setBackground(Color.WHITE);
        b.setForeground(ACCENT);
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ACCENT),
                BorderFactory.createEmptyBorder(11, 25, 11, 25)));
        return b;
    }

    /** Header with app title + subtitle (left). */
    public static JPanel header(String title, String subtitle) {
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JLabel t = label(title, TITLE_FONT, TITLE);
        t.setIcon(new ImageIcon(logo().getScaledInstance(40, 40, Image.SCALE_SMOOTH)));
        t.setIconTextGap(12);
        left.add(t);
        left.add(Box.createVerticalStrut(4));
        left.add(label(subtitle, SUBTITLE_FONT, SUBTITLE));
        return left;
    }

    public static void useSystemLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) { }
    }
}
