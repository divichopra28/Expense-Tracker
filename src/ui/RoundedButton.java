package ui;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/**
 * A modern, rounded JButton with smooth hover animation.
 * Override paintComponent() to draw a rounded rectangle background
 * and centred text — bypassing the default Swing button chrome entirely.
 */
public class RoundedButton extends javax.swing.JButton {

    // ─── Configurable properties ──────────────────────────────────────────────────
    private Color backgroundColor;
    private Color hoverColor;
    private Color pressColor;
    private Color textColor;
    private int   radius;

    // Internal state
    private boolean isHovered  = false;
    private boolean isPressed  = false;

    // ─── Constructors ─────────────────────────────────────────────────────────────

    /** Accent-coloured button (accent background, white text). */
    public RoundedButton(String text) {
        this(text, Theme.ACCENT, Color.WHITE, Theme.RADIUS);
    }

    /** Fully configurable constructor. */
    public RoundedButton(String text, Color bgColor, Color fgColor, int radius) {
        super(text);
        this.backgroundColor = bgColor;
        this.hoverColor      = bgColor.darker();
        this.pressColor      = bgColor.darker().darker();
        this.textColor       = fgColor;
        this.radius          = radius;

        // Disable all default Swing painting
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setForeground(fgColor);
        setFont(Theme.FONT_BOLD);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { isHovered = true;  repaint(); }
            @Override public void mouseExited(MouseEvent  e) { isHovered = false; isPressed = false; repaint(); }
            @Override public void mousePressed(MouseEvent e) { isPressed = true;  repaint(); }
            @Override public void mouseReleased(MouseEvent e){ isPressed = false; repaint(); }
        });
    }

    // ─── Painting ────────────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Select background colour based on interaction state
        Color bg;
        if (!isEnabled()) {
            bg = Theme.BORDER;
        } else if (isPressed) {
            bg = pressColor;
        } else if (isHovered) {
            bg = hoverColor;
        } else {
            bg = backgroundColor;
        }

        g2.setColor(bg);
        g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius));

        // Centred text
        g2.setColor(isEnabled() ? textColor : Theme.TEXT_MUTED);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        int tx = (getWidth()  - fm.stringWidth(getText())) / 2;
        int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(getText(), tx, ty);

        g2.dispose();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(d.width + 24, d.height + 10);
    }

    // ─── Fluent setters ───────────────────────────────────────────────────────────

    public RoundedButton withBackground(Color c) {
        this.backgroundColor = c;
        this.hoverColor  = c.darker();
        this.pressColor  = c.darker().darker();
        repaint();
        return this;
    }

    public RoundedButton withForeground(Color c) {
        this.textColor = c;
        setForeground(c);
        repaint();
        return this;
    }

    public RoundedButton withRadius(int r) {
        this.radius = r;
        repaint();
        return this;
    }

    public RoundedButton withFont(Font f) {
        setFont(f);
        return this;
    }

    /** Highlights this button as the currently selected item (sidebar nav). */
    public void setActive(boolean active) {
        if (active) {
            this.backgroundColor = Theme.ACCENT;
            this.hoverColor      = Theme.ACCENT_DARK;
        } else {
            this.backgroundColor = new Color(0, 0, 0, 0);
            this.hoverColor      = new Color(255, 255, 255, 20);
        }
        repaint();
    }
}
