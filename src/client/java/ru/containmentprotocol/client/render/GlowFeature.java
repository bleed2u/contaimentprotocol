package ru.containmentprotocol.client.render;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;

/** Emissive overlay (full-bright) with an entity-driven pulsing intensity. */
public class GlowFeature<T extends LivingEntity, M extends EntityModel<T>> extends FeatureRenderer<T, M> {
    public interface Intensity<T> { float get(T entity, float animationProgress); }

    private final Identifier texture;
    private final Intensity<T> intensity;

    public GlowFeature(FeatureRendererContext<T, M> context, Identifier texture, Intensity<T> intensity) {
        super(context);
        this.texture = texture;
        this.intensity = intensity;
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, T entity,
                       float limbAngle, float limbDistance, float tickDelta, float animationProgress,
                       float headYaw, float headPitch) {
        if (entity.isInvisible()) return;
        float k = Math.max(0.0f, Math.min(1.0f, intensity.get(entity, animationProgress)));
        VertexConsumer consumer = vertexConsumers.getBuffer(RenderLayer.getEyes(texture));
        getContextModel().render(matrices, consumer, 0xF000F0, OverlayTexture.DEFAULT_UV, k, k, k, 1.0f);
    }
}
