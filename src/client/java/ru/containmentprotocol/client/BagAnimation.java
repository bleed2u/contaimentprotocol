package ru.containmentprotocol.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;

/**
 * Inventory open / close sequence (about 0.75 s): the camera tilts down to the belt, both hands come up, the left
 * hand holds the bag while the right hand pulls the zipper, the flap opens and the camera moves closer; then the 3D
 * inventory opens. Closing plays the same thing backwards, a little faster. The world is never darkened.
 */
public final class BagAnimation {
    private enum State { IDLE, IN, HOLD, OUT }

    private static State state = State.IDLE;
    private static float t;
    private static float time;

    private BagAnimation() {}

    public static boolean active() { return state != State.IDLE; }

    public static void open(MinecraftClient mc) {
        if (mc.player == null) return;
        if (state == State.IN || state == State.HOLD) return;
        if (state == State.IDLE) t = 0f;
        state = State.IN;
        mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 1.2f, 0.5f));
    }

    public static void frame(MinecraftClient mc, ClientPlayerEntity p, float dt) {
        if (state == State.IDLE) return;
        time += dt;
        if (!p.isAlive() || Immersion.active()) { reset(); return; }
        switch (state) {
            case IN -> {
                float before = t;
                t = Math.min(1f, t + dt / 0.75f);
                if (before < 0.35f && t >= 0.35f) zipSound(mc, 0.9f);
                if (t >= 1f) {
                    state = State.HOLD;
                    if (!(mc.currentScreen instanceof TacticalInventoryScreen)) mc.setScreen(new TacticalInventoryScreen(p));
                }
            }
            case HOLD -> {
                if (!(mc.currentScreen instanceof TacticalInventoryScreen)) {
                    state = State.OUT;
                    zipSound(mc, 1.2f);
                }
            }
            case OUT -> {
                t = Math.max(0f, t - dt / 0.5f);
                if (t <= 0f) reset();
            }
            default -> { }
        }
    }

    private static void zipSound(MinecraftClient mc, float pitch) {
        mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_CHAIN_STEP, pitch, 0.9f));
    }

    private static void reset() { state = State.IDLE; t = 0f; }

    private static float smooth(float x) { x = MathHelper.clamp(x, 0f, 1f); return x * x * (3f - 2f * x); }

    /** Hands + bag appear (0..1). */
    public static float hands() { return smooth(t / 0.4f); }
    public static float zip() { return smooth((t - 0.3f) / 0.3f); }
    public static float lid() { return smooth((t - 0.5f) / 0.35f); }
    public static float zoom() { return smooth((t - 0.6f) / 0.4f); }
    public static float time() { return time; }

    /** Camera pitch added in view space while the bag is open (degrees). */
    public static float dip() { return 30f * hands() + 10f * zoom(); }
    public static float fovScale() { return 1f - 0.16f * zoom(); }
}
