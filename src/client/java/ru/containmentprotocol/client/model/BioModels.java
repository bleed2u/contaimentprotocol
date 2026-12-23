package ru.containmentprotocol.client.model;

import net.minecraft.client.model.ModelPart;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.MathHelper;

/** Procedural animations for each organism. */
public final class BioModels {
    private BioModels() {}

    // ------------------------------------------------------------------ BIO-01
    public static class Observer<T extends HostileEntity> extends BioModel<T> {
        public Observer(ModelPart root) { super(root, GeneratedModels.BIO_01_PARTS); }

        @Override
        protected void animate(T e, float limb, float dist, float age, float headYaw, float headPitch) {
            reset();
            int state = st(e);
            boolean frozenState = state == 1;
            float a = limb * 0.5f;
            if (state == 2) { a = Math.round(a * 2f) / 2f; jerky = true; }          // jerky, stop-motion gait while bursting
            float d = clamp(dist * 1.8f, 0f, 1f);
            if (frozenState) d = 0f;
            boolean moving = dist > 0.03f && !frozenState;
            boolean attack = e.isAttacking() || state == 3;
            gait("leg_l", "leg_l2", "leg_r", "leg_r2", a, d, 0.85f, 1.2f);
            move("body", 0, Math.abs(sin(a)) * 0.9f * d, 0);
            rot("body", 0, 0, cos(a) * 0.05f * d);
            if (attack) {
                float claw = sin(age * 0.9f) * 0.25f;
                rot("arm_l", -1.55f + claw, 0, -0.1f); rot("arm_l2", -0.35f, 0, 0); rot("arm_l3", 0.2f, 0, 0);
                rot("arm_r", -1.55f - claw, 0, 0.1f); rot("arm_r2", -0.35f, 0, 0); rot("arm_r3", 0.2f, 0, 0);
            } else if (moving) {
                rot("arm_l", cos(a + MathHelper.PI) * 0.35f * d - 0.1f, 0, -0.08f);
                rot("arm_r", cos(a) * 0.35f * d - 0.1f, 0, 0.08f);
                rot("arm_l2", -0.2f, 0, 0); rot("arm_r2", -0.2f, 0, 0);
            } else {
                // Frozen: an unsettling statue pose, one arm slightly raised, fingers splayed.
                rot("arm_l", -0.15f, 0, -0.22f); rot("arm_l2", -0.9f, 0, 0); rot("arm_l3", -0.3f, 0, 0);
                rot("arm_r", 0.05f, 0, 0.2f); rot("arm_r2", -0.12f, 0, 0);
                rot("neck", 0.1f, 0, 0);
            }
            float tilt = moving ? sin(age * 0.07f) * 0.12f : 0.32f;
            rot("head", clamp(rad(headPitch), -0.5f, 0.6f) * 0.6f - (moving ? 0.1f : 0f),
                    clamp(rad(headYaw), -1.0f, 1.0f) * 0.6f + (moving ? sin(age * 1.7f) * 0.04f : 0f), tilt);
        }
    }

    // ------------------------------------------------------------------ BIO-02
    public static class Echo<T extends HostileEntity> extends BioModel<T> {
        public Echo(ModelPart root) { super(root, GeneratedModels.BIO_02_PARTS); }

        @Override
        protected void animate(T e, float limb, float dist, float age, float headYaw, float headPitch) {
            reset();
            float a = limb * 0.62f;
            float d = clamp(dist * 1.6f, 0f, 1f);
            boolean attack = e.isAttacking();
            gait("leg_l", "leg_l2", "leg_r", "leg_r2", a, d, 0.95f, 1.0f);
            boolean mimic = (e.age % 160) < 34;
            float jaw = 0.12f + sin(age * 0.2f) * 0.05f;
            if (attack) jaw = 0.85f + sin(age * 1.4f) * 0.25f;
            else if (mimic) jaw = 0.65f + sin(age * 0.9f) * 0.12f;
            rot("jaw", jaw, 0, 0);
            float pulse = (mimic || attack) ? sin(age * 1.2f) * 0.8f : sin(age * 0.2f) * 0.25f;
            move("throat", 0, 0, -Math.abs(pulse) * 0.7f);
            if (attack) {
                rot("arm_l", -1.3f + sin(age * 1.1f) * 0.3f, 0, -0.15f); rot("arm_l2", -0.6f, 0, 0);
                rot("arm_r", -1.3f - sin(age * 1.1f) * 0.3f, 0, 0.15f); rot("arm_r2", -0.6f, 0, 0);
            } else {
                rot("arm_l", cos(a + MathHelper.PI) * 0.5f * d, 0, -0.12f - (mimic ? 0.5f : 0f));
                rot("arm_r", cos(a) * 0.5f * d, 0, 0.12f + (mimic ? 0.5f : 0f));
                rot("arm_l2", -0.3f, 0, 0); rot("arm_r2", -0.3f, 0, 0);
            }
            rot("head", clamp(rad(headPitch), -0.6f, 0.6f) * 0.5f - 0.1f, clamp(rad(headYaw), -1f, 1f) * 0.5f,
                sin(age * 0.05f) * 0.14f + (mimic ? 0.25f : 0f));
            rot("body", 0, 0, sin(a) * 0.04f * d);
        }
    }

    // ------------------------------------------------------------------ BIO-03
    public static class Blind<T extends HostileEntity> extends BioModel<T> {
        public Blind(ModelPart root) { super(root, GeneratedModels.BIO_03_PARTS); }

        @Override
        protected void animate(T e, float limb, float dist, float age, float headYaw, float headPitch) {
            reset();
            float a = limb * 0.9f;
            float d = clamp(dist * 1.5f, 0f, 1f);
            boolean moving = dist > 0.03f;
            String[] legs = {"leg_fl", "leg_fr", "leg_bl", "leg_br"};
            float[] phase = {0f, MathHelper.PI, MathHelper.PI, 0f};
            for (int i = 0; i < 4; i++) {
                float p = a + phase[i];
                rot(legs[i], cos(p) * 0.75f * d + (moving ? 0 : sin(age * 0.3f + i) * 0.02f), 0, 0);
                rot(legs[i] + "2", Math.max(0f, sin(p)) * 0.9f * d, 0, 0);
            }
            move("body", 0, moving ? Math.abs(sin(a)) * 1.2f * d : 2.2f + sin(age * 0.1f) * 0.2f, 0);
            rot("body", 0, sin(a) * 0.08f * d, cos(a) * 0.04f * d);
            // Listening: the blind head sweeps from side to side and tips towards sounds.
            rot("head", 0.1f + sin(age * 0.11f) * 0.12f, sin(age * 0.07f) * 0.55f * (moving ? 0.4f : 1f),
                    sin(age * 0.09f) * 0.15f);
            float whip = e.isAttacking() ? 1.6f : 0.5f;
            rot("tail", sin(age * 0.25f) * 0.25f * whip, sin(age * 0.3f) * 0.5f * whip, 0);
            rot("tail2", sin(age * 0.25f - 0.8f) * 0.35f * whip, sin(age * 0.3f - 0.8f) * 0.5f * whip, 0);
            rot("tail3", sin(age * 0.25f - 1.6f) * 0.4f * whip, sin(age * 0.3f - 1.6f) * 0.5f * whip, 0);
        }
    }

    // ------------------------------------------------------------------ BIO-04
    public static class Loader<T extends HostileEntity> extends BioModel<T> {
        public Loader(ModelPart root) { super(root, GeneratedModels.BIO_04_PARTS); }

        @Override
        protected void animate(T e, float limb, float dist, float age, float headYaw, float headPitch) {
            reset();
            float a = limb * 0.45f;
            float d = clamp(dist * 2.2f, 0f, 1f);
            boolean attack = e.isAttacking();
            gait("leg_l", "leg_l2", "leg_r", "leg_r2", a, d, 0.6f, 0.8f);
            move("body", 0, Math.abs(cos(a)) * 1.4f * d + sin(age * 0.1f) * 0.35f, 0);
            rot("body", 0, sin(a) * 0.08f * d, cos(a) * 0.09f * d);
            if (attack) {
                float slam = sin(age * 0.55f);
                rot("arm_r", -2.3f + slam * 0.9f, 0, -0.1f); rot("arm_r2", -0.3f, 0, 0);
                rot("arm_l", -1.2f - slam * 0.4f, 0, 0.1f); rot("arm_l2", -0.5f, 0, 0);
                rot("body", 0.15f, 0, 0);
            } else {
                rot("arm_r", cos(a) * 0.25f * d + 0.05f, 0, -0.1f); rot("arm_r2", -0.1f, 0, 0);
                rot("arm_l", cos(a + MathHelper.PI) * 0.5f * d, 0, 0.08f); rot("arm_l2", -0.25f, 0, 0);
            }
            rot("head", clamp(rad(headPitch), -0.4f, 0.5f) * 0.5f, clamp(rad(headYaw), -0.9f, 0.9f) * 0.5f, 0);
        }
    }

    // ------------------------------------------------------------------ BIO-05
    public static class Hollow<T extends HostileEntity> extends BioModel<T> {
        public Hollow(ModelPart root) { super(root, GeneratedModels.BIO_05_PARTS); }

        private static float snap(float v) { return Math.round(v * 4f) / 4f; }
        private static int state05(HostileEntity e) { return st(e); }

        @Override
        protected void animate(T e, float limb, float dist, float age, float headYaw, float headPitch) {
            reset();
            jerky = true;
            boolean moving = dist > 0.03f && st(e) != 0;
            if (moving) {
                float a = limb * 0.7f;
                float d = clamp(dist * 1.6f, 0f, 1f);
                // Puppet-like stepping: angles snap to a coarse grid.
                rot("leg_l", snap(cos(a) * 0.9f * d), 0, 0); rot("leg_r", snap(cos(a + MathHelper.PI) * 0.9f * d), 0, 0);
                rot("leg_l2", snap(Math.max(0f, -cos(a + 1f)) * 0.9f * d), 0, 0);
                rot("leg_r2", snap(Math.max(0f, -cos(a + 1f + MathHelper.PI)) * 0.9f * d), 0, 0);
                rot("arm_l", snap(cos(a + MathHelper.PI) * 0.5f * d), 0, -0.05f);
                rot("arm_r", snap(cos(a) * 0.5f * d), 0, 0.05f);
                rot("head", 0, snap(sin(age * 0.2f) * 0.5f), snap(sin(age * 0.13f) * 0.4f));
            } else {
                // A "pose" derived from the entity id and time slice — it changes while unseen.
                int slot = state05(e) == 3 ? 3 : Math.floorMod(var(e) + e.getId(), 4);
                float s = slot * 0.5f;
                rot("arm_l", -0.1f - s * 0.6f, 0, -0.15f - (slot == 2 ? 1.0f : 0f));
                rot("arm_r", -0.1f + s * 0.2f, 0, 0.15f + (slot == 1 ? 0.9f : 0f));
                rot("arm_l2", slot == 3 ? -1.3f : -0.1f, 0, 0);
                rot("arm_r2", slot == 0 ? -0.9f : -0.1f, 0, 0);
                rot("head", clamp(rad(headPitch), -0.5f, 0.5f) * 0.3f, slot == 1 ? 0.9f : (slot == 3 ? -0.6f : 0f),
                        slot == 2 ? 0.5f : 0f);
                rot("leg_l", slot == 2 ? -0.3f : 0f, 0, 0);
            }
        }
    }

    // ------------------------------------------------------------------ BIO-07
    public static class Incubator<T extends HostileEntity> extends BioModel<T> {
        public Incubator(ModelPart root) { super(root, GeneratedModels.BIO_07_PARTS); }

        @Override
        protected void animate(T e, float limb, float dist, float age, float headYaw, float headPitch) {
            reset();
            float breathe = sin(age * 0.09f);
            move("sac", 0, breathe * 0.6f, 0);
            rot("maw", sin(age * 0.2f) * 0.06f, 0, 0);
            for (int i = 0; i < 6; i++) {
                String n = "tendril" + i;
                float ph = i * 1.1f;
                rot(n, sin(age * 0.07f + ph) * 0.18f, 0, cos(age * 0.06f + ph) * 0.18f);
                rot(n + "2", sin(age * 0.09f + ph + 1f) * 0.3f, 0, cos(age * 0.08f + ph) * 0.3f);
                rot(n + "3", sin(age * 0.11f + ph + 2f) * 0.4f, 0, cos(age * 0.1f + ph) * 0.4f);
            }
            for (int i = 0; i < 8; i++) move("pod" + i, 0, sin(age * 0.12f + i * 0.8f) * 0.7f, 0);
        }
    }

    // ------------------------------------------------------------------ BIO-08
    public static class Carrier<T extends HostileEntity> extends BioModel<T> {
        public Carrier(ModelPart root) { super(root, GeneratedModels.BIO_08_PARTS); }

        @Override
        protected void animate(T e, float limb, float dist, float age, float headYaw, float headPitch) {
            reset();
            float a = limb * 0.6662f;
            float d = clamp(dist * 1.6f, 0f, 1f);
            boolean attack = e.isAttacking();
            // A limp: the left leg drags and lags behind.
            rot("leg_r", cos(a) * 1.0f * d, 0, 0);
            rot("leg_r2", Math.max(0f, -cos(a + 1.1f)) * 1.0f * d, 0, 0);
            rot("leg_l", cos(a + MathHelper.PI) * 0.55f * d, 0, 0);
            rot("leg_l2", 0.25f * d, 0, 0);
            rot("body", 0, 0, sin(a) * 0.06f * d);
            if (attack) {
                rot("arm_l", -1.5f + sin(age * 0.8f) * 0.25f, 0, 0); rot("arm_l2", -0.2f, 0, 0);
                rot("arm_r", -1.5f - sin(age * 0.8f) * 0.25f, 0, 0);
            } else {
                rot("arm_r", cos(a) * 0.5f * d, 0, 0.06f);
                rot("arm_l", cos(a + MathHelper.PI) * 0.4f * d - 0.1f + sin(age * 2.7f) * 0.05f, 0, -0.05f);
                rot("arm_l2", -0.15f + sin(age * 3.1f) * 0.08f, 0, 0);
            }
            rot("head", clamp(rad(headPitch), -0.5f, 0.5f) * 0.6f, clamp(rad(headYaw), -1f, 1f) * 0.6f,
                    0.12f + sin(age * 0.5f) * 0.03f + (((e.age + e.getId() * 13) % 90) < 4 ? 0.25f : 0f));
        }
    }

    // ------------------------------------------------------------------ BIO-09
    public static class Source<T extends HostileEntity> extends BioModel<T> {
        public Source(ModelPart root) { super(root, GeneratedModels.BIO_09_PARTS); }

        @Override
        protected void animate(T e, float limb, float dist, float age, float headYaw, float headPitch) {
            reset();
            float rage = e.isAttacking() ? 1.7f : 1f;
            move("mass", 0, sin(age * 0.07f * rage) * 0.8f, 0);
            rot("crown", clamp(rad(headPitch), -0.3f, 0.3f) * 0.4f, clamp(rad(headYaw), -0.9f, 0.9f) * 0.4f,
                    sin(age * 0.05f) * 0.05f);
            for (int i = 0; i < 10; i++) {
                String n = "t" + i;
                float ph = i * 0.9f;
                rot(n, sin(age * 0.06f * rage + ph) * 0.18f, 0, cos(age * 0.055f * rage + ph) * 0.18f);
                rot(n + "2", sin(age * 0.08f * rage + ph + 1f) * 0.28f, 0, cos(age * 0.07f * rage + ph) * 0.28f);
                rot(n + "3", sin(age * 0.1f * rage + ph + 2f) * 0.34f, 0, cos(age * 0.09f * rage + ph) * 0.34f);
                rot(n + "4", sin(age * 0.12f * rage + ph + 3f) * 0.4f, 0, cos(age * 0.11f * rage + ph) * 0.4f);
            }
        }
    }

    // ------------------------------------------------------------------ parasite
    public static class Parasite<T extends HostileEntity> extends BioModel<T> {
        public Parasite(ModelPart root) { super(root, GeneratedModels.BIO_PARASITE_PARTS); }

        @Override
        protected void animate(T e, float limb, float dist, float age, float headYaw, float headPitch) {
            reset();
            float amp = 0.25f + clamp(dist * 3f, 0f, 1f) * 0.45f;
            float speed = 0.5f + clamp(dist * 3f, 0f, 1f) * 0.9f;
            for (int i = 0; i < 6; i++) {
                rot("s" + i, 0, sin(age * speed - i * 0.9f) * amp, 0);
            }
            rot("head", 0, rad(headYaw) * 0.4f, 0);
        }
    }
}
