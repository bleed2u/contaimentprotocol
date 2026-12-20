package ru.containmentprotocol.client.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.font.TextRenderer;

/** Shared drawing helpers: angular GTFO-style panels with Alien Isolation phosphor colours. */
public final class Ui {
    public static final int AMBER = 0xFFFFB347;
    public static final int AMBER_DIM = 0xFF8A5E22;
    public static final int WHITE = 0xFFE8ECEF;
    public static final int GREY = 0xFF8C96A0;
    public static final int DARK = 0xE0101418;
    public static final int RED = 0xFFFF4A4A;
    public static final int GREEN = 0xFF6BE39A;
    public static final int CYAN = 0xFF58D8E8;

    private Ui() {}

    public static TextRenderer font() { return MinecraftClient.getInstance().textRenderer; }

    public static int alpha(int color, float a) {
        int al = Math.max(0, Math.min(255, (int) (((color >>> 24) & 0xFF) * a)));
        return (al << 24) | (color & 0xFFFFFF);
    }

    /** Dark translucent panel with cut corners, a thin border and bright corner brackets. */
    public static void panel(DrawContext c, int x, int y, int w, int h, int accent) {
        c.fill(x + 2, y, x + w - 2, y + h, DARK);
        c.fill(x, y + 2, x + w, y + h - 2, DARK);
        c.fill(x + 2, y, x + w - 2, y + 1, alpha(accent, 0.35f));
        c.fill(x + 2, y + h - 1, x + w - 2, y + h, alpha(accent, 0.35f));
        c.fill(x, y + 2, x + 1, y + h - 2, alpha(accent, 0.35f));
        c.fill(x + w - 1, y + 2, x + w, y + h - 2, alpha(accent, 0.35f));
        int b = 6;
        c.fill(x, y + 2, x + 1, y + 2 + b, accent); c.fill(x + 2, y, x + 2 + b, y + 1, accent);
        c.fill(x + w - 1, y + h - 2 - b, x + w, y + h - 2, accent); c.fill(x + w - 2 - b, y + h - 1, x + w - 2, y + h, accent);
    }

    public static void scanlines(DrawContext c, int x, int y, int w, int h, float strength) {
        int col = (int) (strength * 255) << 24;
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
        c.fill(x, y, x + w, y + h, 0xFF1B2028);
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
