package ui;

import java.awt.*;

/**
 * Centralised design token class.
 * All panels import these constants to ensure a consistent visual identity.
 */
public final class Theme {

    // ─── Core Palette ─────────────────────────────────────────────────────────────
    public static final Color SIDEBAR_BG  = new Color(0x1E1E2E);
    public static final Color ACCENT      = new Color(0x6C63FF);
    public static final Color ACCENT_DARK = new Color(0x5A52E0);
    public static final Color WHITE       = Color.WHITE;
    public static final Color APP_BG      = new Color(0xF4F4FB);
    public static final Color CARD_BG     = Color.WHITE;
    public static final Color TEXT_DARK   = new Color(0x2D2D2D);
    public static final Color TEXT_MUTED  = new Color(0x888888);
    public static final Color BORDER      = new Color(0xE0E0E0);

    // ─── Semantic Colours ─────────────────────────────────────────────────────────
    public static final Color SUCCESS     = new Color(0x4CAF50);
    public static final Color WARNING     = new Color(0xFFA726);
    public static final Color DANGER      = new Color(0xEF5350);
    public static final Color INFO        = new Color(0x29B6F6);

    // ─── Card Accent Strips (left-border colour per summary card) ─────────────────
    public static final Color CARD_ACCENT_1 = new Color(0x6C63FF); // total spent  – purple
    public static final Color CARD_ACCENT_2 = new Color(0x26C6DA); // this month   – cyan
    public static final Color CARD_ACCENT_3 = new Color(0x66BB6A); // budgets       – green
    public static final Color CARD_ACCENT_4 = new Color(0xFFA726); // transactions – amber

    // ─── Chart Palette (8 distinct colours, used in order) ───────────────────────
    public static final Color[] CHART_COLORS = {
        new Color(0x6C63FF),
        new Color(0xFF6584),
        new Color(0x43BCCD),
        new Color(0xFFD166),
        new Color(0x06D6A0),
        new Color(0xEF476F),
        new Color(0x118AB2),
        new Color(0xFFB347)
    };

    // ─── Table ────────────────────────────────────────────────────────────────────
    public static final Color TABLE_ROW_ODD    = new Color(0xF9F9FF);
    public static final Color TABLE_ROW_EVEN   = Color.WHITE;
    public static final Color TABLE_HEADER_BG  = new Color(0x1E1E2E);
    public static final Color TABLE_HEADER_FG  = Color.WHITE;
    public static final Color TABLE_SELECT     = new Color(0xDDDAFF);

    // ─── Spacing ──────────────────────────────────────────────────────────────────
    public static final int PAD       = 16;   // panel insets
    public static final int GAP       = 12;   // between components
    public static final int RADIUS    = 12;   // rounded corner radius

    // ─── Fonts ───────────────────────────────────────────────────────────────────
    public static final Font FONT_PLAIN   = new Font("Segoe UI", Font.PLAIN,  14);
    public static final Font FONT_BOLD    = new Font("Segoe UI", Font.BOLD,   14);
    public static final Font FONT_SMALL   = new Font("Segoe UI", Font.PLAIN,  12);
    public static final Font FONT_LARGE   = new Font("Segoe UI", Font.BOLD,   22);
    public static final Font FONT_TITLE   = new Font("Segoe UI", Font.BOLD,   18);
    public static final Font FONT_LOGO    = new Font("Segoe UI", Font.BOLD,   20);
    public static final Font FONT_CAPTION = new Font("Segoe UI", Font.PLAIN,  11);

    // Prevent instantiation
    private Theme() {}

    /** Applies the global Segoe UI font to all Swing components via UIManager. */
    public static void applyGlobalFont() {
        for (java.util.Map.Entry<Object, Object> entry :
                javax.swing.UIManager.getDefaults().entrySet()) {
            if (entry.getValue() instanceof Font) {
                javax.swing.UIManager.put(entry.getKey(), FONT_PLAIN);
            }
        }
    }
}
