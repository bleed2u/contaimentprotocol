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
    private static float equipT = 1f;
    private static boolean channel;
    private static net.minecraft.item.Item lastHeld;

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

    private static boolean timed(ItemStack s) {
        return s.getItem() instanceof ru.containmentprotocol.item.TimedUseItem
                || s.getItem() instanceof ru.containmentprotocol.item.TimedMaskItem
                || s.getItem() instanceof ru.containmentprotocol.item.FacilityDocumentItem;
    }

    private static void startItem(ItemStack s) {
        if (timed(s)) return;               // timed items follow the real use progress instead
        if (useT >= 0f && useT < 0.35f) return;
        useStack = s; press = false; useT = 0f;
        useDur = s.isOf(ModItems.SUPPRESSION_DEVICE) ? 0.7f : s.isOf(ModItems.MEDKIT) ? 0.9f
                : s.isOf(ModItems.PROTECTIVE_MASK) ? 0.8f : s.getItem() instanceof ru.containmentprotocol.item.FacilityDocumentItem ? 1.0f
                : ModItems.getSampleId(s.getItem()) != null ? 0.7f : isCard(s) ? 0.45f : 0.5f;
    }

    private static boolean isCard(ItemStack s) {
        return s.isOf(ModItems.ACCESS_CARD_1) || s.isOf(ModItems.ACCESS_CARD_2) || s.isOf(ModItems.ACCESS_CARD_3);
    }

    private static float ease(float t) { t = MathHelper.clamp(t, 0f, 1f); return t * t * (3f - 2f * t); }

    /** Out-back easing: a small overshoot when an item settles into the hand. */
    private static float back(float t) {
        t = MathHelper.clamp(t, 0f, 1f) - 1f;
        return 1f + t * t * (2.6f * t + 1.6f);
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
        net.minecraft.item.Item held = p.getMainHandStack().getItem();
        if (held != lastHeld) { lastHeld = held; equipT = 0f; }
        if (equipT < 1f) equipT = Math.min(1f, equipT + dt / 0.38f);
        if (p.isUsingItem() && timed(p.getActiveItem())) {
            ItemStack a = p.getActiveItem();
            int max = Math.max(1, a.getMaxUseTime());
            useStack = a; press = false; channel = true; useDur = max / 20f;
            useT = MathHelper.clamp((max - p.getItemUseTimeLeft()) / (float) max, 0f, 0.999f);
        } else if (channel) { channel = false; useT = -1f; }
        else if (useT >= 0f) { useT += dt / useDur; if (useT >= 1f) useT = -1f; }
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
        // Equip: the item is raised from below with a slight overshoot.
        if (equipT < 1f && !item.isEmpty()) {
            float e = 1f - back(equipT);
            m.translate(0.04 * e, -0.4 * e, -0.12 * e);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(45f * e));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-12f * e));
        }
        idle(m, item);
        if (useT >= 0f) pose(m, item);
    }

    /** Resting hold of each item: breathing, small characteristic motions. */
    private static void idle(MatrixStack m, ItemStack st) {
        float br = MathHelper.sin(time * 1.6f);
        if (st.isOf(ModItems.MOTION_DETECTOR) || st.isOf(ModItems.FIELD_SCANNER)) {
            m.translate(0, 0.004 * br, 0);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-6f + 1.2f * br));        // screen tilted towards the eyes
        } else if (st.isOf(ModItems.FLASHLIGHT)) {
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.sin(time * 0.9f) * 0.8f));
        } else if (ModItems.getSampleId(st.getItem()) != null) {
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(MathHelper.sin(time * 0.7f) * 7f));   // vial turning in the fingers
            m.translate(0, 0.005 * br, 0);
        } else if (st.getItem() instanceof ru.containmentprotocol.item.FacilityDocumentItem) {
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-14f));
            m.translate(0, 0.02, 0.02);
        } else if (st.isOf(ModItems.REINFORCED_CONTAINER)) {
            m.translate(0, 0.006 * br - 0.01, 0);                                         // heavy, slightly sagging
        } else if (st.isOf(ModItems.NOISE_LURE)) {
            m.translate(0, 0.003 * MathHelper.sin(time * 4f), 0);                         // the beacon hums
        }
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
            // aim (raise and brace), then the recoil kick at the end of the channel
            float aim = ease(Math.min(1f, t / 0.7f));
            float kick = t > 0.9f ? (t - 0.9f) / 0.1f : 0f;
            m.translate(0, 0.03 * aim, -0.05 * aim + 0.12 * kick);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-8f * aim - 10f * kick));
        } else if (st.isOf(ModItems.REINFORCED_CONTAINER)) {
            m.translate(0, -0.05 * s, -0.05 * s);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(20f * MathHelper.sin(t * (float) Math.PI * 2f)));
        } else if (st.isOf(ModItems.PROTECTIVE_MASK)) {
            // raise to the face, hold, lower
            float up = t < 0.35f ? ease(t / 0.35f) : t < 0.7f ? 1f : 1f - ease((t - 0.7f) / 0.3f);
            m.translate(-0.05 * up, 0.32 * up, 0.12 * up);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-55f * up));
        } else if (st.getItem() instanceof ru.containmentprotocol.item.FacilityDocumentItem) {
            // lift the page, tilt it into the light, flick
            float up = t < 0.3f ? ease(t / 0.3f) : t < 0.8f ? 1f : 1f - ease((t - 0.8f) / 0.2f);
            m.translate(0, 0.1 * up, 0.08 * up);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-18f * up));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(6f * MathHelper.sin(t * 9f) * up));
        } else if (isCard(st)) {
            // swipe through a reader: forward, sideways, back
            m.translate(0.14 * MathHelper.sin(t * (float) Math.PI * 2f), 0.02 * s, -0.12 * s);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-25f * MathHelper.sin(t * (float) Math.PI * 2f)));
        } else if (ModItems.getSampleId(st.getItem()) != null) {
            // hold the vial up and examine it
            m.translate(0, 0.07 * s, -0.04 * s);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(360f * ease(t)));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(14f * s));
        } else {
            m.translate(0, 0.02 * s, -0.08 * s);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-6f * s));
        }
    }
}
