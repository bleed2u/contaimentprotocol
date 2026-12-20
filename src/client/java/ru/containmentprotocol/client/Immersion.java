package ru.containmentprotocol.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import static ru.containmentprotocol.client.hud.Ui.*;

/**
 * Terminal immersion: the camera turns to the screen and zooms in, both hands go to the keyboard and type, and
 * when the terminal UI opens the screen "boots" like a CRT. Closing the terminal pulls the camera back.
 */
public final class Immersion {
    private enum State { IDLE, IN, HOLD, OUT }

    private static State state = State.IDLE;
    private static float t;                 // progress of IN / OUT, 0..1
    private static float typing;
    private static float startYaw, startPitch, targetYaw, targetPitch;
    private static Runnable opener;
    private static BlockPos pos;
    private static long bootStart = -1;
    private static float clickTimer;

    private Immersion() {}

    public static boolean isTerminalScreen(net.minecraft.client.gui.screen.Screen s) {
        return s instanceof FacilityTerminalScreen || s instanceof FacilityTerminalShopScreen;
    }

    /** Called when the server asks to open the terminal. */
    public static void open(MinecraftClient mc, BlockPos terminal, Runnable openScreen) {
        ClientPlayerEntity p = mc.player;
        if (p == null || state == State.IN) { openScreen.run(); return; }
        if (state == State.HOLD || isTerminalScreen(mc.currentScreen)) { openScreen.run(); return; }   // refresh
        pos = terminal;
        opener = openScreen;
        Vec3d eye = p.getEyePos();
        Vec3d target = Vec3d.ofCenter(terminal).add(0, 0.55, 0);
        double dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
        startYaw = p.getYaw();
        startPitch = p.getPitch();
        targetYaw = startYaw + MathHelper.wrapDegrees((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0) - startYaw);
        targetPitch = MathHelper.clamp((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))), -40f, 40f);
        state = State.IN;
        t = 0f;
    }

    public static boolean active() { return state != State.IDLE; }
    public static boolean handsActive() { return state != State.IDLE; }

    public static float ease() { return t * t * (3f - 2f * t); }
    public static float typingTime() { return typing; }
    public static float hands() { return state == State.IN || state == State.OUT ? ease() : 1f; }

    /** Zoom factor for the field of view. */
    public static float fovScale() { return 1f - 0.30f * (state == State.HOLD ? 1f : ease()); }

    /** Extra forward dolly of the camera, blocks. */
    public static float dolly() { return 0.28f * (state == State.HOLD ? 1f : ease()); }

    public static void frame(MinecraftClient mc, ClientPlayerEntity p, float dt) {
        if (state == State.IDLE) return;
        typing += dt;
        if (pos != null && p.squaredDistanceTo(Vec3d.ofCenter(pos)) > 49.0) reset();
        switch (state) {
            case IN -> {
                t = Math.min(1f, t + dt / 0.95f);
                float e = ease();
                float y = startYaw + (targetYaw - startYaw) * e, pt = startPitch + (targetPitch - startPitch) * e;
                p.setYaw(y); p.prevYaw = y; p.setPitch(pt); p.prevPitch = pt;
                clickTimer -= dt;
                if (clickTimer <= 0f && t > 0.35f) {
                    clickTimer = 0.07f + (float) Math.random() * 0.06f;
                    mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_WOODEN_BUTTON_CLICK_ON, 1.5f + (float) Math.random() * 0.4f, 0.35f));
                }
                if (t >= 1f) {
                    state = State.HOLD;
                    bootStart = System.currentTimeMillis();
                    mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.7f, 0.6f));
                    if (opener != null) { opener.run(); opener = null; }
                }
            }
            case HOLD -> {
                if (!isTerminalScreen(mc.currentScreen)) { state = State.OUT; t = 1f; }
            }
            case OUT -> {
                t = Math.max(0f, t - dt / 0.6f);
                if (t <= 0f) reset();
            }
            default -> { }
        }
    }

    private static void reset() { state = State.IDLE; t = 0f; opener = null; pos = null; }

    // ------------------------------------------------------------------ CRT boot overlay (drawn by terminal screens)
    public static void bootOverlay(DrawContext c, int w, int h) {
        if (bootStart < 0) return;
        float s = (System.currentTimeMillis() - bootStart) / 1000f;
        if (s > 1.6f) { bootStart = -1; return; }
        int cy = h / 2;
        // CRT switch-on: black bars retreat from the centre line
        float open = MathHelper.clamp(s / 0.4f, 0f, 1f);
        open = open * open * (3f - 2f * open);
        if (open < 1f) {
            int half = Math.max(1, (int) (open * h / 2f));
            c.fill(0, 0, w, cy - half, 0xFF000000);
            c.fill(0, cy + half, w, h, 0xFF000000);
            c.fill(0, cy - 1, w, cy + 1, alpha(WHITE, 1f - open * 0.6f));
        }
        // sweeping scan line
        if (s > 0.2f && s < 1.2f) {
            int sy = (int) (h * ((s - 0.2f) / 1.0f));
            c.fill(0, sy, w, sy + 2, alpha(AMBER, 0.55f));
            c.fillGradient(0, sy - 24, w, sy, 0x00000000, alpha(AMBER, 0.12f));
        }
        // boot log
        String[] lines = {
                "ЭЙДОС // СЕКТОР-0",
                "ТЕРМИНАЛ ДОСТУПА  v4.1",
                "ПРОВЕРКА ДОПУСКА ............ OK",
                "СИНХРОНИЗАЦИЯ ЭКСПЕДИЦИИ ..... OK"
        };
        float fade = s > 1.15f ? Math.max(0f, 1f - (s - 1.15f) / 0.45f) : 1f;
        int chars = (int) (Math.max(0f, s - 0.25f) * 70f);
        int y = 14;
        for (String line : lines) {
            if (chars <= 0) break;
            String part = line.substring(0, Math.min(line.length(), chars));
            chars -= line.length();
            text(c, part, 14, y, alpha(AMBER, fade));
            y += 11;
        }
        if (s < 0.25f) c.fill(0, 0, w, h, alpha(WHITE, (0.25f - s) * 1.2f));   // phosphor flash
    }
}
