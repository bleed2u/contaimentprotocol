package ru.containmentprotocol.client.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.font.TextRenderer;

/** Shared drawing helpers: angular GTFO-style panels with Alien Isolation phosphor colours. */
public final class Ui {
    // ---- EIDOS industrial amber palette: the single source of truth for every interface colour ------------
    public static final int AMBER = 0xFFFFAA45;        // main accent
    public static final int AMBER_LIGHT = 0xFFFFC477;  // light accent
    public static final int AMBER_DIM = 0xFFA96B2D;    // secondary accent
    public static final int BG = 0xFF101418;           // dark background
    public static final int SURFACE = 0xFF1A2026;      // surfaces
    public static final int WHITE = 0xFFE8ECEF;        // primary text
    public static final int GREY = 0xFF8C96A0;         // secondary text
    public static final int RED = 0xFFE54848;          // critical danger only
    public static final int GREEN = 0xFF6BE39A;        // success
    public static final int DARK = 0xB0101418;         // translucent panel fill
    public static final int CELL = 0x801A2026;
    public static final int WARN = AMBER_LIGHT;
    public static final int TRACK = 0xFF2A2219;        // empty bar track (dark amber-brown)
    public static final int LINE = 0xFF3A342B;         // neutral dividers
    public static final int HINT = 0xFF7A6140;         // quiet hint text

    private Ui() {}

    public static TextRenderer font() { return MinecraftClient.getInstance().textRenderer; }

    public static int alpha(int color, float a) {
        int al = Math.max(0, Math.min(255, (int) (((color >>> 24) & 0xFF) * a)));
        return (al << 24) | (color & 0xFFFFFF);
    }

    /** Subtle holographic flicker multiplier (0.9..1). */
    public static float flicker() {
        long t = System.currentTimeMillis();
        float f = 0.96f + 0.03f * (float) Math.sin(t * 0.013) + 0.02f * (float) Math.sin(t * 0.071);
        if ((t / 97) % 53 == 0) f -= 0.12f;
        return Math.max(0.6f, Math.min(1f, f));
    }

    /** Translucent hologram panel: chamfered corners, double outline, glowing header tick, scanlines. */
    public static void panel(DrawContext c, int x, int y, int w, int h, int accent) {
        float fl = flicker();
        int ch = 4;
        int bg = alpha(DARK, fl);
        for (int i = 0; i < ch; i++) {
            c.fill(x + ch - i, y + i, x + w - ch + i, y + i + 1, bg);
            c.fill(x + ch - i, y + h - 1 - i, x + w - ch + i, y + h - i, bg);
        }
        c.fill(x, y + ch, x + w, y + h - ch, bg);
        int line = alpha(accent, 0.55f * fl);
        c.fill(x + ch, y, x + w - ch, y + 1, line);
        c.fill(x + ch, y + h - 1, x + w - ch, y + h, line);
        c.fill(x, y + ch, x + 1, y + h - ch, line);
        c.fill(x + w - 1, y + ch, x + w, y + h - ch, line);
        for (int i = 0; i < ch; i++) {
            c.fill(x + ch - i - 1, y + i, x + ch - i, y + i + 1, line);
            c.fill(x + w - ch + i, y + i, x + w - ch + i + 1, y + i + 1, line);
            c.fill(x + ch - i - 1, y + h - 1 - i, x + ch - i, y + h - i, line);
            c.fill(x + w - ch + i, y + h - 1 - i, x + w - ch + i + 1, y + h - i, line);
        }
        // inner outline
        c.fill(x + ch + 2, y + 2, x + w - ch - 2, y + 3, alpha(accent, 0.15f * fl));
        c.fill(x + ch + 2, y + h - 3, x + w - ch - 2, y + h - 2, alpha(accent, 0.15f * fl));
        // header tick
        c.fill(x + ch + 2, y, x + ch + 22, y + 2, alpha(accent, fl));
        scanlines(c, x + 2, y + 2, w - 4, h - 4, 0.05f);
    }

    /** Hologram grid cell with a thin outline; hot = highlighted. */
    public static void cell(DrawContext c, int x, int y, int w, int h, int color, boolean hot) {
        c.fill(x, y, x + w, y + h, alpha(color, hot ? 0.28f : 0.12f));
        int o = alpha(color, hot ? 1f : 0.45f);
        c.fill(x, y, x + w, y + 1, o);
        c.fill(x, y + h - 1, x + w, y + h, o);
        c.fill(x, y, x + 1, y + h, o);
        c.fill(x + w - 1, y, x + w, y + h, o);
    }

    /** Section title with an underline rule. */
    public static void header(DrawContext c, String s, int x, int y, int w, int color) {
        text(c, s, x, y, color);
        c.fill(x, y + 10, x + w, y + 11, alpha(color, 0.4f));
        c.fill(x, y + 10, x + 14, y + 11, color);
    }

    public static void scanlines(DrawContext c, int x, int y, int w, int h, float strength) {
        int col = ((int) (strength * 255) << 24) | 0x100C06;
        for (int yy = y + 1; yy < y + h; yy += 3) c.fill(x, yy, x + w, yy + 1, col);
    }

    /** Segmented bar (like a GTFO health bar): 'segments' blocks filled up to 'value' (0..1). */
    public static void segBar(DrawContext c, int x, int y, int w, int h, float value, int segments, int on, int off) {
        int gap = 1;
        int sw = (w - gap * (segments - 1)) / segments;
        int filled = Math.round(Math.max(0f, Math.min(1f, value)) * segments);
        for (int i = 0; i < segments; i++) {
            int sx = x + i * (sw + gap);
            c.fill(sx, y, sx + sw, y + h, i < filled ? on : off);
        }
    }

    public static void bar(DrawContext c, int x, int y, int w, int h, float value, int color) {
        c.fill(x, y, x + w, y + h, 0x802A2219);
        int fw = (int) (w * Math.max(0f, Math.min(1f, value)));
        if (fw > 0) c.fill(x, y, x + fw, y + h, color);
        c.fill(x, y + h - 1, x + w, y + h, 0x55000000);
    }

    public static void text(DrawContext c, String s, int x, int y, int color) {
        c.drawText(font(), s, x, y, color, false);
    }

    public static void textShadow(DrawContext c, String s, int x, int y, int color) {
        c.drawTextWithShadow(font(), s, x, y, color);
    }

    public static void textRight(DrawContext c, String s, int right, int y, int color) {
        c.drawText(font(), s, right - font().getWidth(s), y, color, false);
    }

    public static void textScaled(DrawContext c, String s, int x, int y, float scale, int color) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(scale, scale, 1f);
        c.drawText(font(), s, 0, 0, color, false);
        c.getMatrices().pop();
    }

    /** Trims a string with an ellipsis so it never exceeds maxW pixels. */
    public static String fit(String s, int maxW) {
        if (font().getWidth(s) <= maxW) return s;
        String t = s;
        while (!t.isEmpty() && font().getWidth(t + "…") > maxW) t = t.substring(0, t.length() - 1);
        return t + "…";
    }

    public static String money(int v) {
        String s = Integer.toString(Math.abs(v));
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (i > 0 && (s.length() - i) % 3 == 0) out.append(' ');
            out.append(s.charAt(i));
        }
        return "$" + (v < 0 ? "-" : "") + out;
    }

    public static void circle(DrawContext c, int cx, int cy, int r, int color) {
        for (int a = 0; a < 360; a += 3) {
            int x = cx + (int) Math.round(Math.cos(Math.toRadians(a)) * r);
            int y = cy + (int) Math.round(Math.sin(Math.toRadians(a)) * r);
            c.fill(x, y, x + 1, y + 1, color);
        }
    }

    public static void line(DrawContext c, int x0, int y0, int x1, int y1, int color) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= steps; i++) {
            float t = steps == 0 ? 0 : i / (float) steps;
            int x = Math.round(x0 + (x1 - x0) * t), y = Math.round(y0 + (y1 - y0) * t);
            c.fill(x, y, x + 1, y + 1, color);
        }
    }
}
