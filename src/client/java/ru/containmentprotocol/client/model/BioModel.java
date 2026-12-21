package ru.containmentprotocol.client.model;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.Map;

/**
 * Base class for the code-animated organism models. Part names/hierarchy come from
 * {@link GeneratedModels}; every frame {@link #reset()} restores the rest pose and the
 * subclass applies its procedural animation on top of it.
 */
public abstract class BioModel<T extends HostileEntity> extends SinglePartEntityModel<T> {
    protected final ModelPart root;
    private final Map<String, ModelPart> parts = new HashMap<>();
    private final Map<String, float[]> rest = new HashMap<>();

    protected BioModel(ModelPart root, String[] paths) {
        this.root = root;
        for (String path : paths) {
            ModelPart current = root;
            for (String segment : path.split("/")) current = current.getChild(segment);
            String name = path.substring(path.lastIndexOf('/') + 1);
            parts.put(name, current);
            rest.put(name, new float[]{current.pivotX, current.pivotY, current.pivotZ,
                    current.pitch, current.yaw, current.roll});
        }
    }

    @Override
    public ModelPart getPart() { return root; }

    protected boolean has(String name) { return parts.containsKey(name); }

    /** Restore every animated part to its generated rest pose. */
    protected void reset() {
        for (Map.Entry<String, ModelPart> e : parts.entrySet()) {
            float[] r = rest.get(e.getKey());
            ModelPart p = e.getValue();
            p.pivotX = r[0]; p.pivotY = r[1]; p.pivotZ = r[2];
            p.pitch = r[3]; p.yaw = r[4]; p.roll = r[5];
        }
    }

    /** Set rotation = rest rotation + delta. */
    protected void rot(String name, float dx, float dy, float dz) {
        ModelPart p = parts.get(name);
        float[] r = rest.get(name);
        p.pitch = r[3] + dx; p.yaw = r[4] + dy; p.roll = r[5] + dz;
    }

    /** Set pivot = rest pivot + delta. */
    protected void move(String name, float dx, float dy, float dz) {
        ModelPart p = parts.get(name);
        float[] r = rest.get(name);
        p.pivotX = r[0] + dx; p.pivotY = r[1] + dy; p.pivotZ = r[2] + dz;
    }

    /** Two-segment legs; {@code a} is the gait phase, {@code d} the stride amplitude 0..1. */
    protected void gait(String l, String l2, String r, String r2, float a, float d, float amp, float knee) {
        rot(l, MathHelper.cos(a) * amp * d, 0, 0);
        rot(l2, Math.max(0f, -MathHelper.cos(a + 1.1f)) * knee * d, 0, 0);
        rot(r, MathHelper.cos(a + MathHelper.PI) * amp * d, 0, 0);
        rot(r2, Math.max(0f, -MathHelper.cos(a + MathHelper.PI + 1.1f)) * knee * d, 0, 0);
    }

    /** Synced AI state of the organism (-1 when the entity is not a BioBase). */
    protected static int st(HostileEntity e) { return e instanceof ru.containmentprotocol.entity.BioBase b ? b.bioState() : -1; }
    protected static int var(HostileEntity e) { return e instanceof ru.containmentprotocol.entity.BioBase b ? b.variant() : 0; }

    protected static float rad(float degrees) { return degrees * 0.017453292F; }
    protected static float sin(float v) { return MathHelper.sin(v); }
    protected static float cos(float v) { return MathHelper.cos(v); }
    protected static float clamp(float v, float lo, float hi) { return MathHelper.clamp(v, lo, hi); }
}
