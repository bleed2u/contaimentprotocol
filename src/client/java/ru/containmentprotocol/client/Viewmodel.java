package ru.containmentprotocol.client;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import ru.containmentprotocol.ContainmentProtocol;
import ru.containmentprotocol.item.ModItems;

/**
 * First-person hand animation: inertia sway when turning, stride sway while walking, a lowered sprint pose,
 * breathing, plus a per-item "use" animation and a "press" animation for mod blocks.
 */
public final class Viewmodel {
    private static float useT = -1f, useDur = 0.5f;
    private static boolean press;
    private static ItemStack useStack = ItemStack.EMPTY;

    private static float yawLag, pitchLag, lastYaw, lastPitch, sprint, move, phase, time;
    private static boolean init;

    private Viewmodel() {}

    public static void register() {
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack s = player.getStackInHand(hand);
            if (world.isClient && hand == Hand.MAIN_HAND && !s.isEmpty()) startItem(s);
            return TypedActionResult.pass(s);
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient && hand == Hand.MAIN_HAND
                    && Registries.BLOCK.getId(world.getBlockState(hit.getBlockPos()).getBlock()).getNamespace().equals(ContainmentProtocol.MOD_ID)) {
                startPress();
            }
            return ActionResult.PASS;
        });
    }

    private static void startItem(ItemStack s) {
        if (useT >= 0f && useT < 0.35f) return;
        useStack = s; press = false; useT = 0f;
        useDur = s.isOf(ModItems.SUPPRESSION_DEVICE) ? 0.7f : s.isOf(ModItems.MEDKIT) ? 0.9f : 0.5f;
    }

    private static void startPress() {
        if (useT >= 0f && useT < 0.3f) return;
        press = true; useT = 0f; useDur = 0.55f;
    }

    public static float yawLag() { return yawLag; }
    public static float pitchLag() { return pitchLag; }
    public static float sprintAmt() { return sprint; }

    private static float approach(float cur, float target, float rate, float dt) {
        return cur + (target - cur) * Math.min(1f, rate * dt);
    }

    /** Once per frame (from CameraMotion). */
    public static void update(ClientPlayerEntity p, float dt, float yaw, float pitch) {
        time += dt;
        if (!init) { lastYaw = yaw; lastPitch = pitch; init = true; }
        yawLag = MathHelper.clamp(approach(yawLag + MathHelper.wrapDegrees(yaw - lastYaw) * 0.9f, 0f, 8f, dt), -25f, 25f);
        pitchLag = MathHelper.clamp(approach(pitchLag + (pitch - lastPitch) * 0.9f, 0f, 8f, dt), -25f, 25f);
        lastYaw = yaw; lastPitch = pitch;
        double speed = Math.sqrt(p.getVelocity().x * p.getVelocity().x + p.getVelocity().z * p.getVelocity().z) * 20.0;
        move = approach(move, p.isOnGround() ? (float) Math.min(1.0, speed / 4.3) : 0.2f, 8f, dt);
        sprint = approach(sprint, p.isSprinting() && speed > 1 ? 1f : 0f, 7f, dt);
        phase += dt * (5.5f + 3f * sprint) * (0.3f + move);
        if (useT >= 0f) { useT += dt / useDur; if (useT >= 1f) useT = -1f; }
    }

    /** Applies sway + use animation to the view-model matrix of the main hand. */
    public static void apply(MatrixStack m, Hand hand, ItemStack item) {
        if (hand != Hand.MAIN_HAND) return;
        m.translate(-yawLag * 0.004, pitchLag * 0.004 + MathHelper.sin(time * 1.3f) * 0.003, 0);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yawLag * 0.25f));
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitchLag * 0.25f));
        m.translate(MathHelper.sin(phase) * 0.012 * move, -Math.abs(MathHelper.cos(phase)) * 0.012 * move, 0);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.sin(phase) * 1.2f * move));
        if (sprint > 0.01f) {
            m.translate(0.03 * sprint, -0.06 * sprint, 0.04 * sprint);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(14f * sprint));
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-8f * sprint));
        }
        if (useT >= 0f) pose(m, item);
    }

    private static void pose(MatrixStack m, ItemStack held) {
        float t = useT;
        float s = MathHelper.sin(t * (float) Math.PI);              // 0 -> 1 -> 0
        float snap = t < 0.15f ? t / 0.15f : (float) Math.exp(-(t - 0.15f) * 6f);  // quick kick, slow settle
        if (press) {
            m.translate(0, 0.04 * s, -0.22 * s);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-22f * s));
            return;
        }
        ItemStack st = useStack;
        if (st.isOf(ModItems.FLASHLIGHT)) {
            m.translate(0, 0.05 * s, 0.05 * s);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-10f * s));
        } else if (st.isOf(ModItems.MOTION_DETECTOR)) {
            m.translate(0, 0.03 * s, -0.14 * snap);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-12f * snap));
        } else if (st.isOf(ModItems.FIELD_SCANNER)) {
            m.translate(0, 0, -0.07 * s);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(MathHelper.sin(t * (float) Math.PI * 2f) * 20f));
        } else if (st.isOf(ModItems.MEDKIT)) {
            float pull = t < 0.5f ? t * 2f : 1f - (t - 0.5f) * 2f;
            m.translate(0.1 * pull, 0.12 * pull, 0.06 * pull - 0.1 * (float) Math.exp(-Math.abs(t - 0.55f) * 20f));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(25f * pull));
        } else if (st.isOf(ModItems.NOISE_LURE)) {
            m.translate(0, -0.15 * s, -0.1 * s);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(35f * s));
        } else if (st.isOf(ModItems.SUPPRESSION_DEVICE)) {
            m.translate(0, 0, 0.12 * snap);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-14f * snap));
        } else if (st.isOf(ModItems.REINFORCED_CONTAINER)) {
            m.translate(0, -0.05 * s, -0.05 * s);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(20f * MathHelper.sin(t * (float) Math.PI * 2f)));
        } else {
            m.translate(0, 0.02 * s, -0.08 * s);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-6f * s));
        }
    }
}
