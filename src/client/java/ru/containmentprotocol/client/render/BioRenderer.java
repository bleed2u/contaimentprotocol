package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;
import ru.containmentprotocol.client.model.BioModel;

/** Shared renderer for all organisms: custom texture, emissive layer, optional scale. */
public class BioRenderer<T extends HostileEntity, M extends BioModel<T>> extends MobEntityRenderer<T, M> {
    private final Identifier texture;
    private final float scale;

    public BioRenderer(EntityRendererFactory.Context ctx, M model, String name, float shadow, float scale,
                       GlowFeature.Intensity<T> glow) {
        super(ctx, model, shadow);
        this.texture = new Identifier(ContainmentProtocol.MOD_ID, "textures/entity/" + name + ".png");
        this.scale = scale;
        if (glow != null) {
            addFeature(new GlowFeature<>(this, new Identifier(ContainmentProtocol.MOD_ID,
                    "textures/entity/" + name + "_glow.png"), glow));
        }
    }

    @Override
    public Identifier getTexture(T entity) { return texture; }

    @Override
    protected void setupTransforms(T entity, MatrixStack matrices, float animationProgress, float bodyYaw, float tickDelta) {
        super.setupTransforms(entity, matrices, animationProgress, bodyYaw, tickDelta);
        if (entity instanceof ru.containmentprotocol.entity.Bio07Entity inc && inc.onCeiling()) {
            matrices.translate(0.0, entity.getHeight(), 0.0);
            matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(180f));
        }
        if (entity.deathTime > 0) {   // collapse: sag and twitch while falling
            float t = Math.min(entity.deathTime + tickDelta, 20f) / 20f;
            matrices.scale(1f + 0.12f * t, 1f - 0.3f * t, 1f + 0.12f * t);
            matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(
                    net.minecraft.util.math.MathHelper.sin(t * 18f) * 6f * (1f - t)));
        }
        if (entity.hurtTime > 0) {   // flinch
            matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(
                    net.minecraft.util.math.MathHelper.sin(entity.hurtTime * 1.9f) * 5f));
        }
    }

    @Override
    protected void scale(T entity, MatrixStack matrices, float amount) {
        if (scale != 1.0f) matrices.scale(scale, scale, scale);
    }
}
