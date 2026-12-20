package ru.containmentprotocol.client;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import ru.containmentprotocol.client.hud.HudData;

/**
 * First-person camera motion: strafe roll, turn lean, manual lean (Z / C), landing impact, jump kick, hurt shake,
 * sprint pitch and breathing / heartbeat. Applied to the world matrix from {@code GameRendererMixin}; the vanilla
 * view bobbing is kept for walking.
 */
public final class CameraMotion {
    public static KeyBinding LEAN_LEFT, LEAN_RIGHT;

    private static float roll, strafeRoll, turnRoll, leanAmt, sprintPitch;
    private static float landD, landV;           // landing spring (blocks, positive = camera lowered)
    private static float shake;
    private static float lastYaw, lastHealth = -1f, lastVy;
    private static boolean wasGround = true, init;
    private static float time;

    private CameraMotion() {}

    public static void register() {
        LEAN_LEFT = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.containment_protocol.lean_left",
                InputUtil.Type.KEYSYM, 90, "category.containment_protocol"));
        LEAN_RIGHT = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.containment_protocol.lean_right",
                InputUtil.Type.KEYSYM, 67, "category.containment_protocol"));
    }

    private static float approach(float cur, float target, float rate, float dt) {
        return cur + (target - cur) * Math.min(1f, rate * dt);
    }

    public static void apply(MatrixStack m, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || !mc.options.getPerspective().isFirstPerson() || p.isSpectator()) { init = false; return; }
        float dt = Math.min(0.1f, Math.max(0.0005f, mc.getLastFrameDuration() / 20f));
        time += dt;
        Immersion.frame(mc, p, dt);
        BagAnimation.frame(mc, p, dt);
        Viewmodel.update(p, dt, MathHelper.lerpAngleDegrees(tickDelta, p.prevYaw, p.getYaw()), MathHelper.lerp(tickDelta, p.prevPitch, p.getPitch()));

        float yaw = MathHelper.lerpAngleDegrees(tickDelta, p.prevYaw, p.getYaw());
        if (!init) { lastYaw = yaw; lastHealth = p.getHealth(); lastVy = 0; wasGround = p.isOnGround(); init = true; }
        float yawRate = MathHelper.wrapDegrees(yaw - lastYaw) / dt;   // deg/s
        lastYaw = yaw;

        // velocity in the player's frame
        Vec3d v = p.getVelocity();
        double rad = Math.toRadians(yaw);
        double rx = -Math.cos(rad), rz = -Math.sin(rad);
        double strafe = (v.x * rx + v.z * rz) * 20.0;                // blocks/s, + = to the right
        double speed = Math.sqrt(v.x * v.x + v.z * v.z) * 20.0;

        // --- roll components
        float targetStrafe = (float) MathHelper.clamp(strafe * 0.55, -2.5, 2.5);
        strafeRoll = approach(strafeRoll, p.isOnGround() ? targetStrafe : targetStrafe * 0.4f, 9f, dt);
        float targetTurn = MathHelper.clamp(yawRate * 0.012f, -2.2f, 2.2f);
        turnRoll = approach(turnRoll, targetTurn, 10f, dt);

        float leanTarget = 0f;
        if (mc.currentScreen == null) {
            if (LEAN_LEFT != null && LEAN_LEFT.isPressed()) leanTarget -= 1f;
            if (LEAN_RIGHT != null && LEAN_RIGHT.isPressed()) leanTarget += 1f;
        }
        leanAmt = approach(leanAmt, leanTarget, 9f, dt);

        // --- landing / jump
        boolean ground = p.isOnGround();
        if (!wasGround && ground) {
            float impact = MathHelper.clamp(-lastVy * 20f / 14f, 0f, 1.4f);   // normalised 0..1.4
            if (impact > 0.12f) landV += impact * 2.2f;
        }
        if (wasGround && !ground && v.y > 0.1) landV -= 0.9f;
        wasGround = ground;
        lastVy = (float) v.y;
        // damped spring
        landV += (-70f * landD - 11f * landV) * dt;
        landD += landV * dt;
        landD = MathHelper.clamp(landD, -0.3f, 0.45f);

        // --- hurt shake
        if (lastHealth >= 0 && p.getHealth() < lastHealth - 0.01f) shake = Math.min(1.2f, shake + 0.5f + (lastHealth - p.getHealth()) * 0.08f);
        lastHealth = p.getHealth();
        shake = Math.max(0f, shake - dt * 2.2f);

        // --- sprint / breathing / heartbeat
        sprintPitch = approach(sprintPitch, p.isSprinting() && speed > 1 ? 1.1f : 0f, 6f, dt);
        float hp = p.getHealth() / p.getMaxHealth();
        float low = Math.max(0f, 0.5f - hp) / 0.5f;
        float threat = HudData.active() ? HudData.threatSmooth / 100f : 0f;
        float breath = (0.12f + 0.12f * threat + 0.25f * low) * MathHelper.sin(time * (1.3f + threat * 1.2f + low * 1.4f));
        float beat = 0f;
        if (low > 0.1f || threat > 0.6f) {
            float rate = 1.2f + low * 1.6f + threat * 0.8f;
            float ph = (time * rate) % 1f;
            beat = (ph < 0.12f ? MathHelper.sin(ph / 0.12f * (float) Math.PI) : 0f) * 0.35f * Math.max(low, (threat - 0.6f) * 2f);
        }

        float shakeRoll = shake * MathHelper.sin(time * 47f) * 2.6f;
        float shakePitch = shake * MathHelper.sin(time * 39f + 1f) * 1.4f;

        float totalRoll = strafeRoll + turnRoll + leanAmt * 9f + shakeRoll + breath * 0.5f;
        float pitch = sprintPitch + landD * 7f + breath + beat * 2f + shakePitch;

        // view-space transforms: roll about the screen axis, small sideways shift for the lean, vertical landing dip
        if (Immersion.active()) m.translate(0, 0, Immersion.dolly());
        if (BagAnimation.active()) m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(BagAnimation.dip()));
        m.translate(-leanAmt * 0.28, landD * 0.55 + beat * 0.02, 0);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(totalRoll));
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitch));
        roll = totalRoll;
    }

    public static float roll() { return roll; }
}
