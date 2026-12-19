import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Function;
import java.util.function.IntConsumer;

/**
 * RailEase design system.
 *
 * One place for every colour, font, icon and reusable component so that all screens look
 * and behave consistently. Classic "navy and gold" palette, serif headings, clean sans body.
 *
 * Call {@link #install()} once before any Swing component is created.
 */
public final class UITheme {

    private UITheme() { }

    // ------------------------------------------------------------------
    // Palette
    // ------------------------------------------------------------------
    public static final Color NAVY_950   = new Color(0x07, 0x14, 0x2B);
    public static final Color NAVY_900   = new Color(0x0B, 0x1D, 0x3A);
    public static final Color NAVY_800   = new Color(0x12, 0x2A, 0x52);
    public static final Color NAVY_700   = new Color(0x1B, 0x3A, 0x6E);
    public static final Color NAVY_600   = new Color(0x25, 0x4A, 0x88);
    public static final Color GOLD       = new Color(0xC9, 0xA2, 0x4D);
    public static final Color GOLD_DARK  = new Color(0xA5, 0x82, 0x34);
    public static final Color GOLD_SOFT  = new Color(0xF7, 0xEF, 0xDC);

    public static final Color PAGE_BG    = new Color(0xF2, 0xF5, 0xF9);
    public static final Color SURFACE    = Color.WHITE;
    public static final Color BORDER     = new Color(0xE0, 0xE6, 0xEE);
    public static final Color BORDER_STRONG = new Color(0xC3, 0xCD, 0xDA);
    public static final Color ROW_ALT    = new Color(0xF8, 0xFA, 0xFD);
    public static final Color ROW_HOVER  = new Color(0xEEF3FA);
    public static final Color ROW_SELECT = new Color(0xDDE8F8);

    public static final Color TEXT       = new Color(0x0F, 0x1B, 0x33);
    public static final Color TEXT_MUTED = new Color(0x5B, 0x6B, 0x84);
    public static final Color TEXT_FAINT = new Color(0x93, 0xA0, 0xB5);

    public static final Color SUCCESS    = new Color(0x15, 0x80, 0x3D);
    public static final Color SUCCESS_BG = new Color(0xE4, 0xF5, 0xEA);
    public static final Color DANGER     = new Color(0xB4, 0x23, 0x18);
    public static final Color DANGER_BG  = new Color(0xFC, 0xE9, 0xE7);
    public static final Color WARNING    = new Color(0xB4, 0x53, 0x09);
    public static final Color WARNING_BG = new Color(0xFE, 0xF1, 0xDD);
    public static final Color INFO       = new Color(0x1D, 0x4E, 0xD8);
    public static final Color INFO_BG    = new Color(0xE6, 0xEE, 0xFD);

    // ------------------------------------------------------------------
    // Fonts
    // ------------------------------------------------------------------
    private static final String BODY_FAMILY = pickFont("SansSerif",
            "Segoe UI", "Inter", "SF Pro Text", "Helvetica Neue", "Roboto", "Ubuntu", "Noto Sans");
    private static final String HEADING_FAMILY = pickFont("Serif",
            "Georgia", "Cambria", "Palatino Linotype", "Book Antiqua", "Times New Roman");

    private static String pickFont(String fallback, String... candidates) {
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String wanted : candidates) {
            for (String have : available) {
                if (have.equalsIgnoreCase(wanted)) return have;
            }
        }
        return fallback;
    }

    public static Font font(int style, float size)    { return new Font(BODY_FAMILY, style, 1).deriveFont(style, size); }
    public static Font heading(int style, float size) { return new Font(HEADING_FAMILY, style, 1).deriveFont(style, size); }

    // ------------------------------------------------------------------
    // Installation
    // ------------------------------------------------------------------
    private static boolean installed;

    /** Applies the RailEase look to every Swing component created afterwards. */
    public static synchronized void install() {
        if (installed) return;
        installed = true;


        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // The default look and feel is perfectly usable; our UI delegates still apply.
        }

        UIManager.put("ButtonUI", ModernButtonUI.class.getName());
        UIManager.put("ComboBoxUI", ModernComboBoxUI.class.getName());
        UIManager.put("ScrollBarUI", ModernScrollBarUI.class.getName());

        Font body = font(Font.PLAIN, 13f);
        for (String key : new String[] {"Label.font", "TextField.font", "ComboBox.font", "List.font",
                "Table.font", "ToolTip.font", "OptionPane.messageFont", "TextArea.font"}) {
            UIManager.put(key, body);
        }
        UIManager.put("OptionPane.buttonFont", font(Font.BOLD, 13f));
        UIManager.put("TableHeader.font", font(Font.BOLD, 11f));

        UIManager.put("Panel.background", SURFACE);
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("OptionPane.border", new EmptyBorder(18, 20, 14, 20));
        UIManager.put("OptionPane.messageAreaBorder", new EmptyBorder(0, 0, 0, 0));
        UIManager.put("OptionPane.buttonAreaBorder", new EmptyBorder(14, 0, 0, 0));
        UIManager.put("OptionPane.informationIcon", icon(Glyph.INFO, 36, INFO));
        UIManager.put("OptionPane.questionIcon", icon(Glyph.QUESTION, 36, NAVY_600));
        UIManager.put("OptionPane.warningIcon", icon(Glyph.WARN, 36, WARNING));
        UIManager.put("OptionPane.errorIcon", icon(Glyph.ERROR, 36, DANGER));

        UIManager.put("Label.foreground", TEXT);
        UIManager.put("ToolTip.background", NAVY_900);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.border", new EmptyBorder(6, 10, 6, 10));
        UIManager.put("ScrollPane.border", BorderFactory.createLineBorder(BORDER));
        UIManager.put("Viewport.background", SURFACE);
        UIManager.put("TextField.selectionBackground", ROW_SELECT);
        UIManager.put("TextField.selectionForeground", TEXT);
        UIManager.put("List.selectionBackground", ROW_SELECT);
        UIManager.put("List.selectionForeground", TEXT);
        UIManager.put("SplitPane.dividerSize", 6);
    }

    static void antialias(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        // Text: use the operating system's own settings (ClearType on Windows) so custom-painted
        // text is as sharp as normal Swing text. Fractional metrics stay OFF: they blur glyphs.
        Object desktop = Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints");
        if (desktop instanceof java.util.Map<?, ?> hints) {
            for (java.util.Map.Entry<?, ?> e : hints.entrySet()) {
                if (e.getKey() instanceof RenderingHints.Key key) g.setRenderingHint(key, e.getValue());
            }
        } else {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        }
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
    }

    public static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }

    // ------------------------------------------------------------------
    // Vector icons (drawn, so no image files are needed)
    // ------------------------------------------------------------------
    public enum Glyph {
        DASHBOARD, SEARCH, TICKET, USERS, TRAIN, ROUTE, STATION, COACH, SEAT,
        CHECK, INFO, WARN, ERROR, QUESTION, SWAP, REFRESH, ARROW
    }

    public static Icon icon(Glyph glyph, int size, Color color) {
        return new Icon() {
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                antialias(g2);
                g2.translate(x, y);
                double s = size / 24.0;
                g2.scale(s, s);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                drawGlyph(g2, glyph);
                g2.dispose();
            }
            @Override public int getIconWidth()  { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    private static void drawGlyph(Graphics2D g, Glyph glyph) {
        switch (glyph) {
            case DASHBOARD -> {
                g.draw(new RoundRectangle2D.Double(3, 3, 7.5, 9, 2, 2));
                g.draw(new RoundRectangle2D.Double(13.5, 3, 7.5, 5, 2, 2));
                g.draw(new RoundRectangle2D.Double(13.5, 11, 7.5, 10, 2, 2));
                g.draw(new RoundRectangle2D.Double(3, 15.5, 7.5, 5.5, 2, 2));
            }
            case SEARCH -> {
                g.draw(new Ellipse2D.Double(3.5, 3.5, 13, 13));
                g.drawLine(15, 15, 20, 20);
            }
            case TICKET -> {
                Path2D p = new Path2D.Double();
                p.moveTo(3, 7); p.lineTo(21, 7); p.lineTo(21, 10.5);
                p.curveTo(18.5, 10.5, 18.5, 14.5, 21, 14.5);
                p.lineTo(21, 18); p.lineTo(3, 18); p.lineTo(3, 14.5);
                p.curveTo(5.5, 14.5, 5.5, 10.5, 3, 10.5); p.closePath();
                g.draw(p);
                g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[] {1.6f, 2.2f}, 0));
                g.drawLine(15, 8, 15, 17);
            }
            case USERS -> {
                g.draw(new Ellipse2D.Double(8, 3.5, 8, 8));
                g.draw(new Arc2D.Double(4.5, 13, 15, 15, 0, 180, Arc2D.OPEN));
            }
            case TRAIN -> {
                g.draw(new RoundRectangle2D.Double(5, 3, 14, 14, 4, 4));
                g.draw(new RoundRectangle2D.Double(8, 6.5, 8, 4.5, 1.5, 1.5));
                g.fill(new Ellipse2D.Double(8, 12.8, 2, 2));
                g.fill(new Ellipse2D.Double(14, 12.8, 2, 2));
                g.drawLine(8, 17, 5, 21);
                g.drawLine(16, 17, 19, 21);
            }
            case ROUTE -> {
                g.draw(new Ellipse2D.Double(3, 15, 5, 5));
                g.draw(new Ellipse2D.Double(16, 4, 5, 5));
                Path2D p = new Path2D.Double();
                p.moveTo(8, 17.5); p.curveTo(14, 17.5, 8, 6.5, 16, 6.5);
                g.draw(p);
            }
            case STATION -> {
                Path2D roof = new Path2D.Double();
                roof.moveTo(3, 10); roof.lineTo(12, 3.5); roof.lineTo(21, 10);
                g.draw(roof);
                g.draw(new RoundRectangle2D.Double(5, 10, 14, 10.5, 1, 1));
                g.draw(new RoundRectangle2D.Double(10, 14, 4, 6.5, 1, 1));
            }
            case COACH -> {
                g.draw(new RoundRectangle2D.Double(2.5, 6, 19, 10, 3, 3));
                g.draw(new RoundRectangle2D.Double(5, 8.5, 3.5, 3, 1, 1));
                g.draw(new RoundRectangle2D.Double(10.2, 8.5, 3.5, 3, 1, 1));
                g.draw(new RoundRectangle2D.Double(15.4, 8.5, 3.5, 3, 1, 1));
                g.fill(new Ellipse2D.Double(6, 17, 3, 3));
                g.fill(new Ellipse2D.Double(15, 17, 3, 3));
            }
            case SEAT -> {
                g.draw(new RoundRectangle2D.Double(6, 3, 9, 11, 3, 3));
                g.draw(new RoundRectangle2D.Double(4, 12, 15, 5, 2.5, 2.5));
                g.drawLine(7, 17, 7, 21);
                g.drawLine(16, 17, 16, 21);
            }
            case CHECK -> {
                Path2D p = new Path2D.Double();
                p.moveTo(5, 12.5); p.lineTo(10, 17.5); p.lineTo(19, 7);
                g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(p);
            }
            case INFO -> {
                g.draw(new Ellipse2D.Double(2.5, 2.5, 19, 19));
                g.drawLine(12, 11, 12, 17);
                g.fill(new Ellipse2D.Double(10.9, 6.6, 2.2, 2.2));
            }
            case QUESTION -> {
                g.draw(new Ellipse2D.Double(2.5, 2.5, 19, 19));
                Path2D p = new Path2D.Double();
                p.moveTo(9, 9.5); p.curveTo(9, 5.5, 15, 5.5, 15, 9.5);
                p.curveTo(15, 12, 12, 12, 12, 14.5);
                g.draw(p);
                g.fill(new Ellipse2D.Double(10.9, 16.4, 2.2, 2.2));
            }
            case WARN -> {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 3.5); p.lineTo(21.5, 20); p.lineTo(2.5, 20); p.closePath();
                g.draw(p);
                g.draw(new java.awt.geom.Line2D.Double(12, 9.5, 12, 14.5));
                g.fill(new Ellipse2D.Double(10.9, 16, 2.2, 2.2));
            }
            case ERROR -> {
                g.draw(new Ellipse2D.Double(2.5, 2.5, 19, 19));
                g.drawLine(9, 9, 15, 15);
                g.drawLine(15, 9, 9, 15);
            }
            case SWAP -> {
                g.drawLine(4, 8, 19, 8); g.drawLine(15, 4, 19, 8); g.drawLine(15, 12, 19, 8);
                g.drawLine(20, 16, 5, 16); g.drawLine(9, 12, 5, 16); g.drawLine(9, 20, 5, 16);
            }
            case REFRESH -> {
                g.draw(new Arc2D.Double(4.5, 4.5, 15, 15, 40, 280, Arc2D.OPEN));
                g.drawLine(17, 3, 18, 7); g.drawLine(18, 7, 14, 7);
            }
            case ARROW -> {
                g.drawLine(4, 12, 19, 12); g.drawLine(14, 7, 19, 12); g.drawLine(14, 17, 19, 12);
            }
        }
    }

    /** Application icon: navy rounded square with a gold route line. */
    public static BufferedImage appIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        antialias(g);
        paintLogoMark(g, 0, 0, size);
        g.dispose();
        return img;
    }

    /** The RailEase mark: a navy tile carrying two rails and a gold route with stations. */
    public static void paintLogoMark(Graphics2D g, int x, int y, int s) {
        g.setPaint(new GradientPaint(x, y, NAVY_600, x, y + s, NAVY_800));
        g.fill(new RoundRectangle2D.Double(x, y, s, s, s * 0.28, s * 0.28));
        g.setColor(alpha(GOLD, 255));
        g.setStroke(new BasicStroke(Math.max(1.5f, s * 0.045f)));
        g.draw(new RoundRectangle2D.Double(x + 0.5, y + 0.5, s - 1, s - 1, s * 0.28, s * 0.28));
        g.setColor(alpha(Color.WHITE, 120));
        g.setStroke(new BasicStroke(Math.max(1.2f, s * 0.05f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D rail1 = new Path2D.Double();
        rail1.moveTo(x + s * 0.30, y + s * 0.86); rail1.lineTo(x + s * 0.44, y + s * 0.18);
        Path2D rail2 = new Path2D.Double();
        rail2.moveTo(x + s * 0.70, y + s * 0.86); rail2.lineTo(x + s * 0.56, y + s * 0.18);
        g.draw(rail1); g.draw(rail2);
        for (int i = 0; i < 4; i++) {
            double t = 0.30 + i * 0.17;
            double half = 0.20 - i * 0.045;
            g.drawLine((int) (x + s * (0.5 - half)), (int) (y + s * (0.86 - (t - 0.30) * 1.3)),
                       (int) (x + s * (0.5 + half)), (int) (y + s * (0.86 - (t - 0.30) * 1.3)));
        }
        g.setColor(GOLD);
        g.fill(new Ellipse2D.Double(x + s * 0.41, y + s * 0.13, s * 0.18, s * 0.18));
        g.fill(new Ellipse2D.Double(x + s * 0.43, y + s * 0.70, s * 0.14, s * 0.14));
    }

    // ------------------------------------------------------------------
    // Buttons
    // ------------------------------------------------------------------
    public enum Variant { PRIMARY, SECONDARY, DANGER, GHOST, GOLD }

    private static final String VARIANT_KEY = "railease.variant";

    public static JButton button(String text, Variant variant) {
        JButton b = new JButton(text);
        b.putClientProperty(VARIANT_KEY, variant);
        return b;
    }

    public static JButton button(String text, Variant variant, Glyph glyph) {
        JButton b = button(text, variant);
        b.setIcon(icon(glyph, 16, variantForeground(variant, true)));
        b.setIconTextGap(8);
        return b;
    }

    /** A smaller button for use inside table rows. */
    public static JButton smallButton(String text, Variant variant) {
        JButton b = button(text, variant);
        b.setBorder(new EmptyBorder(5, 14, 5, 14));
        b.setFont(font(Font.BOLD, 12f));
        return b;
    }

    private static Variant variantOf(AbstractButton b) {
        Object v = b.getClientProperty(VARIANT_KEY);
        return v instanceof Variant ? (Variant) v : Variant.PRIMARY;
    }

    private static Color variantForeground(Variant v, boolean enabled) {
        if (!enabled) return TEXT_FAINT;
        return switch (v) {
            case PRIMARY, DANGER -> Color.WHITE;
            case GOLD -> NAVY_950;
            case SECONDARY -> NAVY_800;
            case GHOST -> NAVY_700;
        };
    }

    /** Rounded, flat, state-aware buttons used everywhere (including dialog buttons). */
    public static class ModernButtonUI extends BasicButtonUI {
        public static ComponentUI createUI(JComponent c) { return new ModernButtonUI(); }

        @Override protected void installDefaults(AbstractButton b) {
            super.installDefaults(b);
            b.setOpaque(false);
            b.setRolloverEnabled(true);
            b.setFocusPainted(false);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.setFont(font(Font.BOLD, 13f));
            b.setBorder(new EmptyBorder(9, 20, 9, 20));
        }

        @Override public Dimension getPreferredSize(JComponent c) {
            Dimension d = super.getPreferredSize(c);
            return new Dimension(Math.max(d.width, 64), Math.max(d.height, 34));
        }

        @Override public void paint(Graphics g, JComponent c) {
            AbstractButton b = (AbstractButton) c;
            ButtonModel m = b.getModel();
            Variant v = variantOf(b);
            boolean enabled = b.isEnabled();
            boolean hover = enabled && m.isRollover();
            boolean pressed = enabled && m.isArmed() && m.isPressed();

            Color fill, line = null;
            switch (v) {
                case PRIMARY -> fill = pressed ? NAVY_950 : hover ? NAVY_600 : NAVY_700;
                case DANGER -> fill = pressed ? new Color(0x8E, 0x1A, 0x11) : hover ? new Color(0xC9, 0x2E, 0x22) : DANGER;
                case GOLD -> fill = pressed ? GOLD_DARK : hover ? new Color(0xD6, 0xB2, 0x5E) : GOLD;
                case SECONDARY -> { fill = pressed ? ROW_SELECT : hover ? ROW_HOVER : SURFACE; line = BORDER_STRONG; }
                default -> { fill = pressed ? ROW_SELECT : hover ? ROW_HOVER : alpha(SURFACE, 0); }
            }
            if (!enabled) {
                fill = v == Variant.SECONDARY || v == Variant.GHOST ? SURFACE : new Color(0xE3, 0xE8, 0xF0);
                line = v == Variant.SECONDARY ? BORDER : null;
            }

            Graphics2D g2 = (Graphics2D) g.create();
            antialias(g2);
            int w = c.getWidth(), h = c.getHeight();
            RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, 10, 10);
            g2.setColor(fill);
            g2.fill(shape);
            if (line != null) { g2.setColor(line); g2.draw(shape); }
            if (b.isFocusOwner() && enabled) {
                g2.setColor(alpha(GOLD, 200));
                g2.setStroke(new BasicStroke(1.6f));
                g2.draw(new RoundRectangle2D.Double(2.5, 2.5, w - 5, h - 5, 7, 7));
            }
            g2.dispose();
            super.paint(g, c);
        }

        @Override protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String text) {
            Graphics2D g2 = (Graphics2D) g.create();
            antialias(g2);
            g2.setFont(b.getFont());
            g2.setColor(variantForeground(variantOf(b), b.isEnabled()));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, textRect.x, textRect.y + fm.getAscent());
            g2.dispose();
        }

        @Override protected void paintFocus(Graphics g, AbstractButton b, Rectangle v, Rectangle t, Rectangle i) { }
    }

    // ------------------------------------------------------------------
    // Combo box
    // ------------------------------------------------------------------
    public static class ModernComboBoxUI extends BasicComboBoxUI {
        public static ComponentUI createUI(JComponent c) { return new ModernComboBoxUI(); }

        @Override protected void installDefaults() {
            super.installDefaults();
            comboBox.setOpaque(false);
            comboBox.setBorder(new EmptyBorder(1, 4, 1, 0));
            comboBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            comboBox.setFont(font(Font.PLAIN, 13f));
        }

        @Override protected JButton createArrowButton() {
            JButton arrow = new JButton() {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    antialias(g2);
                    g2.setColor(comboBox.isEnabled() ? NAVY_700 : TEXT_FAINT);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int cx = getWidth() / 2, cy = getHeight() / 2;
                    g2.drawLine(cx - 4, cy - 2, cx, cy + 2);
                    g2.drawLine(cx, cy + 2, cx + 4, cy - 2);
                    g2.dispose();
                }
            };
            arrow.setBorder(new EmptyBorder(0, 0, 0, 0));
            arrow.setContentAreaFilled(false);
            arrow.setFocusable(false);
            arrow.setPreferredSize(new Dimension(32, 32));
            return arrow;
        }

        @Override protected javax.swing.plaf.basic.ComboPopup createPopup() {
            javax.swing.plaf.basic.BasicComboPopup popup = new javax.swing.plaf.basic.BasicComboPopup(comboBox);
            popup.setBorder(BorderFactory.createLineBorder(BORDER_STRONG));
            popup.getList().setSelectionBackground(ROW_SELECT);
            popup.getList().setSelectionForeground(TEXT);
            return popup;
        }

        @Override public Dimension getPreferredSize(JComponent c) {
            Dimension d = super.getPreferredSize(c);
            return new Dimension(Math.max(d.width, 150), Math.max(d.height, 38));
        }

        @Override public void paint(Graphics g, JComponent c) {
            Graphics2D g2 = (Graphics2D) g.create();
            antialias(g2);
            RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, c.getWidth() - 1, c.getHeight() - 1, 10, 10);
            g2.setColor(comboBox.isEnabled() ? SURFACE : PAGE_BG);
            g2.fill(shape);
            boolean focus = comboBox.hasFocus() || comboBox.isPopupVisible();
            g2.setColor(focus ? NAVY_600 : BORDER_STRONG);
            g2.setStroke(new BasicStroke(focus ? 1.6f : 1f));
            g2.draw(shape);
            g2.dispose();
            super.paint(g, c);
        }

        @Override public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) { }

        @Override public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
            @SuppressWarnings("unchecked")
            ListCellRenderer<Object> renderer = comboBox.getRenderer();
            Component rc = renderer.getListCellRendererComponent(listBox, comboBox.getSelectedItem(), -1, false, false);
            rc.setFont(comboBox.getFont());
            if (rc instanceof JComponent jc) jc.setOpaque(false);
            currentValuePane.paintComponent(g, rc, comboBox, bounds.x, bounds.y, bounds.width, bounds.height, false);
        }
    }

    /** Padded list/combo renderer. {@code text} converts an item to its display string. */
    public static <T> void styleCombo(JComboBox<T> combo, Function<T, String> text, String placeholder) {
        combo.setRenderer(new DefaultListCellRenderer() {
            @SuppressWarnings("unchecked")
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                    boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, false);
                boolean shown = value != null;
                setText(shown ? text.apply((T) value) : placeholder);
                setForeground(shown ? TEXT : TEXT_FAINT);
                setBorder(new EmptyBorder(7, 10, 7, 10));
                setOpaque(index >= 0);
                setBackground(selected ? ROW_SELECT : SURFACE);
                return this;
            }
        });
    }

    // ------------------------------------------------------------------
    // Scrollbars
    // ------------------------------------------------------------------
    public static class ModernScrollBarUI extends BasicScrollBarUI {
        public static ComponentUI createUI(JComponent c) { return new ModernScrollBarUI(); }

        @Override protected void installDefaults() {
            super.installDefaults();
            scrollBarWidth = 10;
        }
        @Override protected JButton createDecreaseButton(int orientation) { return zero(); }
        @Override protected JButton createIncreaseButton(int orientation) { return zero(); }
        private JButton zero() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            antialias(g2);
            g2.setColor(isThumbRollover() || isDragging ? TEXT_FAINT : BORDER_STRONG);
            g2.fill(new RoundRectangle2D.Double(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8));
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------
    // Cards, headings, form helpers
    // ------------------------------------------------------------------
    /** White rounded panel with a soft shadow. Content padding is added on top of the shadow margin. */
    public static class Card extends JPanel {
        private static final int SHADOW = 4;

        public Card(LayoutManager layout, int padding) {
            super(layout);
            setOpaque(false);
            setBorder(new EmptyBorder(SHADOW + padding, SHADOW + padding, SHADOW + padding + 1, SHADOW + padding));
        }
        public Card(int padding) { this(new BorderLayout(), padding); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            antialias(g2);
            int w = getWidth(), h = getHeight();
            for (int i = SHADOW; i >= 1; i--) {
                g2.setColor(new Color(0x0B, 0x1D, 0x3A, 5 + (SHADOW - i) * 2));
                g2.fill(new RoundRectangle2D.Double(SHADOW - i, SHADOW - i + 1, w - 2 * (SHADOW - i) - 1, h - 2 * (SHADOW - i) - 1, 16 + i, 16 + i));
            }
            RoundRectangle2D body = new RoundRectangle2D.Double(SHADOW, SHADOW, w - 2 * SHADOW - 1, h - 2 * SHADOW - 2, 14, 14);
            g2.setColor(SURFACE);
            g2.fill(body);
            g2.setColor(BORDER);
            g2.draw(body);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Page title (serif) with a short gold rule and a muted subtitle. */
    public static JComponent pageHeader(String title, String subtitle) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        JLabel t = new JLabel(title);
        t.setFont(heading(Font.BOLD, 28f));
        t.setForeground(NAVY_900);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);

        JComponent rule = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                antialias(g2);
                g2.setColor(GOLD);
                g2.fill(new RoundRectangle2D.Double(0, 0, 44, 3.5, 3, 3));
                g2.dispose();
            }
        };
        rule.setPreferredSize(new Dimension(44, 4));
        rule.setMaximumSize(new Dimension(44, 4));
        rule.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel s = new JLabel(subtitle);
        s.setFont(font(Font.PLAIN, 14f));
        s.setForeground(TEXT_MUTED);
        s.setAlignmentX(Component.LEFT_ALIGNMENT);

        p.add(t);
        p.add(Box.createVerticalStrut(6));
        p.add(rule);
        p.add(Box.createVerticalStrut(8));
        p.add(s);
        p.setBorder(new EmptyBorder(0, 0, 18, 0));
        return p;
    }

    /** Small section title used inside cards. */
    public static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(heading(Font.BOLD, 17f));
        l.setForeground(NAVY_900);
        return l;
    }

    public static JLabel mutedLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.PLAIN, 13f));
        l.setForeground(TEXT_MUTED);
        return l;
    }

    /** Label stacked above an input. */
    public static JComponent labeled(String label, JComponent input) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        JLabel l = new JLabel(label.toUpperCase());
        l.setFont(font(Font.BOLD, 11f));
        l.setForeground(TEXT_MUTED);
        p.add(l, BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        return p;
    }

    /** Rounded text field with an optional hint, focus ring and consistent height. */
    public static class HintTextField extends JTextField {
        private final String hint;
        private boolean focused;

        public HintTextField(int columns, String hint) {
            super(columns);
            this.hint = hint;
            setOpaque(false);
            setFont(font(Font.PLAIN, 13f));
            setForeground(TEXT);
            setCaretColor(NAVY_700);
            setBorder(new EmptyBorder(8, 12, 8, 12));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
                @Override public void focusLost(FocusEvent e) { focused = false; repaint(); }
            });
        }

        @Override public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width, Math.max(d.height, 38));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            antialias(g2);
            RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, 10, 10);
            g2.setColor(isEnabled() ? SURFACE : PAGE_BG);
            g2.fill(shape);
            g2.setColor(focused ? NAVY_600 : BORDER_STRONG);
            g2.setStroke(new BasicStroke(focused ? 1.6f : 1f));
            g2.draw(shape);
            if (hint != null && getText().isEmpty()) {
                g2.setColor(TEXT_FAINT);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                Insets in = getInsets();
                g2.drawString(hint, in.left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static HintTextField field(int columns, String hint) { return new HintTextField(columns, hint); }

    /** Pill-shaped label. */
    public static JLabel badge(String text, Color fg, Color bg) {
        JLabel l = new JLabel(text, SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                antialias(g2);
                g2.setColor(getBackground());
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setOpaque(false);
        l.setBackground(bg);
        l.setForeground(fg);
        l.setFont(font(Font.BOLD, 12f));
        l.setBorder(new EmptyBorder(3, 12, 3, 12));
        return l;
    }

    /** Colour pair for a status or category word. */
    static Color[] badgeColors(String text) {
        String t = text == null ? "" : text.toUpperCase();
        return switch (t) {
            case "CONFIRMED" -> new Color[] {SUCCESS, SUCCESS_BG};
            case "CANCELLED" -> new Color[] {DANGER, DANGER_BG};
            case "PENDING"   -> new Color[] {WARNING, WARNING_BG};
            default          -> new Color[] {NAVY_700, INFO_BG};
        };
    }

    // ------------------------------------------------------------------
    // Tables
    // ------------------------------------------------------------------
    /** Non-editable model whose column classes follow the data, so numbers sort numerically. */
    public static DefaultTableModel tableModel(String... columns) {
        return tableModel(-1, columns);
    }

    /** Same, but one column (the in-row action button) is editable so it can receive clicks. */
    public static DefaultTableModel tableModel(int actionColumn, String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return column == actionColumn; }
            @Override public Class<?> getColumnClass(int column) {
                for (int r = 0; r < getRowCount(); r++) {
                    Object v = getValueAt(r, column);
                    if (v != null) return v.getClass();
                }
                return Object.class;
            }
        };
    }

    /** JTable with an empty-state message and hover-row tracking. */
    public static class ModernTable extends JTable {
        private String emptyMessage = "No records to display.";
        int hoverRow = -1;

        public ModernTable(DefaultTableModel model) {
            super(model);
            MouseAdapter hover = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    int row = rowAtPoint(e.getPoint());
                    if (row != hoverRow) { hoverRow = row; repaint(); }
                }
                @Override public void mouseExited(MouseEvent e) { hoverRow = -1; repaint(); }
            };
            addMouseMotionListener(hover);
            addMouseListener(hover);
        }

        public void setEmptyMessage(String message) { this.emptyMessage = message; }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getRowCount() == 0) {
                Graphics2D g2 = (Graphics2D) g.create();
                antialias(g2);
                Rectangle r = getVisibleRect();
                g2.setFont(font(Font.PLAIN, 14f));
                g2.setColor(TEXT_FAINT);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(emptyMessage, r.x + (r.width - fm.stringWidth(emptyMessage)) / 2,
                        r.y + Math.min(r.height / 2, 90) + fm.getAscent() / 2);
                g2.dispose();
            }
        }
    }

    private static Color rowColor(JTable table, int row, boolean selected) {
        if (selected) return ROW_SELECT;
        if (table instanceof ModernTable mt && mt.hoverRow == row) return ROW_HOVER;
        return row % 2 == 0 ? SURFACE : ROW_ALT;
    }

    private static class CellRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                                 boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, false, row, column);
            setBorder(new EmptyBorder(0, 14, 0, 14));
            setForeground(TEXT);
            setBackground(rowColor(table, row, selected));
            setOpaque(true);
            setHorizontalAlignment(SwingConstants.LEFT);
            if (value instanceof Double d) {
                setText(d == Math.rint(d) ? String.valueOf(d.longValue()) : String.format("%.1f", d));
            }
            return this;
        }
    }

    private static class HeaderRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                                 boolean focus, int row, int column) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(table, value == null ? "" : value.toString().toUpperCase(),
                    false, false, row, column);
            l.setFont(font(Font.BOLD, 11f));
            l.setForeground(TEXT_MUTED);
            l.setBackground(PAGE_BG);
            l.setOpaque(true);
            l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 2, 0, NAVY_700),
                    new EmptyBorder(0, 14, 0, 14)));
            l.setHorizontalAlignment(SwingConstants.LEFT);
            return l;
        }
    }

    /** What a pill cell shows. */
    public record Pill(String text, Color fg, Color bg) { }

    /**
     * Renders a value as a coloured pill. The cell paints itself (no child components),
     * so it can never be clipped or collapsed by a narrow column.
     */
    public abstract static class PillRenderer implements TableCellRenderer {
        private final PillCell cell = new PillCell();

        protected abstract Pill pill(Object value);

        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                                 boolean focus, int row, int column) {
            cell.rowBackground = rowColor(table, row, selected);
            cell.pill = pill(value);
            return cell;
        }
    }

    private static class PillCell extends JComponent {
        Color rowBackground = SURFACE;
        Pill pill;

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            antialias(g2);
            g2.setColor(rowBackground);
            g2.fillRect(0, 0, getWidth(), getHeight());
            if (pill != null && pill.text() != null && !pill.text().isEmpty()) {
                g2.setFont(font(Font.BOLD, 12f));
                FontMetrics fm = g2.getFontMetrics();
                int w = fm.stringWidth(pill.text()) + 24, h = 22;
                int x = 14, y = (getHeight() - h) / 2;
                g2.setColor(pill.bg());
                g2.fill(new RoundRectangle2D.Double(x, y, w, h, h, h));
                g2.setColor(pill.fg());
                g2.drawString(pill.text(), x + 12, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            }
            g2.dispose();
        }
    }

    /** Pill renderer for status columns (CONFIRMED / CANCELLED / PENDING / categories). */
    private static class BadgeRenderer extends PillRenderer {
        @Override protected Pill pill(Object value) {
            String text = value == null ? "" : value.toString();
            Color[] c = badgeColors(text);
            return new Pill(text.replace('_', ' '), c[0], c[1]);
        }
    }

    /** Applies the standard look to a table (zebra rows, spaced header, no vertical grid). */
    public static void styleTable(JTable table) {
        table.setRowHeight(42);
        table.setShowGrid(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(0xEC, 0xF0, 0xF5));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(ROW_SELECT);
        table.setSelectionForeground(TEXT);
        table.setFont(font(Font.PLAIN, 13f));
        table.setFocusable(true);
        table.setAutoCreateRowSorter(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        CellRenderer renderer = new CellRenderer();
        table.setDefaultRenderer(Object.class, renderer);
        table.setDefaultRenderer(Number.class, renderer);
        table.setDefaultRenderer(Integer.class, renderer);
        table.setDefaultRenderer(Double.class, renderer);
        table.setDefaultRenderer(String.class, renderer);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new HeaderRenderer());
        header.setPreferredSize(new Dimension(100, 40));
    }

    /** Shows the named column as coloured pills (use for status/type columns). */
    public static void badgeColumn(JTable table, int column) {
        table.getColumnModel().getColumn(column).setCellRenderer(new BadgeRenderer());
    }

    public static void columnWidth(JTable table, int column, int preferred) {
        table.getColumnModel().getColumn(column).setPreferredWidth(preferred);
    }

    /** A button rendered inside a table column; {@code action} receives the MODEL row index. */
    public static void buttonColumn(JTable table, int column, String label, Variant variant, IntConsumer action) {
        ButtonColumn bc = new ButtonColumn(table, label, variant, action);
        table.getColumnModel().getColumn(column).setCellRenderer(bc);
        table.getColumnModel().getColumn(column).setCellEditor(bc);
    }

    /** Left-aligned, vertically centred button that lays itself out (works in renderers and editors). */
    private static class ButtonCell extends JPanel {
        private final JButton button;

        ButtonCell(JButton button) {
            super(null);
            this.button = button;
            add(button);
        }

        @Override public void doLayout() {
            Dimension d = button.getPreferredSize();
            int h = Math.min(d.height, Math.max(0, getHeight() - 8));
            button.setBounds(14, (getHeight() - h) / 2, Math.min(d.width, Math.max(0, getWidth() - 20)), h);
        }

        @Override public void paint(Graphics g) {
            doLayout();
            super.paint(g);
        }
    }

    private static class ButtonColumn extends AbstractCellEditor implements TableCellRenderer, TableCellEditor {
        private final JTable table;
        private final ButtonCell renderCell;
        private final ButtonCell editCell;
        private int editingRow = -1;

        ButtonColumn(JTable table, String label, Variant variant, IntConsumer action) {
            this.table = table;
            JButton renderButton = smallButton(label, variant);
            JButton editButton = smallButton(label, variant);
            renderCell = new ButtonCell(renderButton);
            editCell = new ButtonCell(editButton);
            editButton.addActionListener(e -> {
                int modelRow = editingRow >= 0 ? table.convertRowIndexToModel(editingRow) : -1;
                fireEditingStopped();
                if (modelRow >= 0) action.accept(modelRow);
            });
        }

        @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                                 boolean focus, int row, int column) {
            renderCell.setBackground(rowColor(t, row, selected));
            return renderCell;
        }

        @Override public Component getTableCellEditorComponent(JTable t, Object value, boolean selected, int row, int column) {
            editingRow = row;
            editCell.setBackground(rowColor(t, row, true));
            return editCell;
        }

        @Override public Object getCellEditorValue() { return ""; }
    }

    /** Bordered scroll pane with the thin RailEase scrollbars. */
    public static JScrollPane scroll(JComponent view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createLineBorder(BORDER));
        sp.getViewport().setBackground(SURFACE);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        sp.setCorner(JScrollPane.UPPER_RIGHT_CORNER, cornerFill());
        return sp;
    }

    private static JComponent cornerFill() {
        JPanel p = new JPanel();
        p.setBackground(PAGE_BG);
        return p;
    }

    /** Standard "title + count badge + optional right-hand component" row above a table. */
    public static JComponent tableHeader(String title, JComponent trailing) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(0, 0, 12, 0));
        row.add(sectionTitle(title), BorderLayout.WEST);
        if (trailing != null) row.add(trailing, BorderLayout.EAST);
        return row;
    }

    // ------------------------------------------------------------------
    // Form layout
    // ------------------------------------------------------------------
    /** Vertical stack of rows; each row is an equal-width grid of labelled inputs. */
    public static class FormGrid extends JPanel {
        private final int columns;

        public FormGrid(int columns) {
            this.columns = columns;
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        /** Adds one row. Pass up to {@code columns} components (use {@link #labeled}). */
        public FormGrid row(JComponent... cells) {
            JPanel r = new JPanel(new GridLayout(1, columns, 18, 0));
            r.setOpaque(false);
            r.setAlignmentX(Component.LEFT_ALIGNMENT);
            for (JComponent c : cells) r.add(c);
            for (int i = cells.length; i < columns; i++) {
                JPanel filler = new JPanel();
                filler.setOpaque(false);
                r.add(filler);
            }
            if (getComponentCount() > 0) add(Box.createVerticalStrut(14));
            add(r);
            return this;
        }

        /** Right-aligned button row. */
        public FormGrid actions(JComponent... buttons) {
            JPanel r = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            r.setOpaque(false);
            r.setAlignmentX(Component.LEFT_ALIGNMENT);
            for (JComponent b : buttons) r.add(b);
            add(Box.createVerticalStrut(18));
            add(r);
            return this;
        }
    }

    // ------------------------------------------------------------------
    // Dialogs
    // ------------------------------------------------------------------
    public static void info(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warn(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.ERROR_MESSAGE);
    }

    /** Two-choice confirmation with explicit button labels. Returns true for the first choice. */
    public static boolean confirm(Component parent, String title, String message, String yes, String no, boolean warning) {
        int r = JOptionPane.showOptionDialog(parent, message, title, JOptionPane.YES_NO_OPTION,
                warning ? JOptionPane.WARNING_MESSAGE : JOptionPane.QUESTION_MESSAGE,
                null, new Object[] {yes, no}, no);
        return r == 0;
    }

    /** One-line description of a passenger for drop-downs: "VARSHITH  \u00B7  ID 1001  \u00B7  28, Male". */
    public static String passengerLabel(Passenger p) {
        String g = p.getGender().name();
        return p.getPassengerName() + "  \u00B7  ID " + p.getPassengerID() + "  \u00B7  " + p.getAge() + ", "
                + g.charAt(0) + g.substring(1).toLowerCase();
    }

    /** Turns a raw SQLite/JDBC message into something a user can act on. */
    public static String friendlyDbMessage(Exception e) {
        String m = e.getMessage() == null ? e.toString() : e.getMessage();
        String lower = m.toLowerCase();
        if (lower.contains("foreign key"))
            return "This record is referenced by other data (for example existing reservations), so it cannot be changed.";
        if (lower.contains("unique constraint"))
            return "A record with the same unique value (such as a code, number or ID) already exists.";
        return m;
    }
}
