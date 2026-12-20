package ru.containmentprotocol.client.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;
import ru.containmentprotocol.client.model.ModelLayers;

/**
 * EIDOS uniform + belt bag, drawn on top of every player's own skin (Steve and Alex models).
 * It is a render layer only: no armour slot, no stats, nothing to put on.
 */
public class UniformFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    public static final Identifier TEXTURE = new Identifier(ContainmentProtocol.MOD_ID, "textures/entity/uniform.png");
    private static PlayerEntityModel<AbstractClientPlayerEntity> classic, slim;

    public UniformFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
        super(context);
    }

    private static PlayerEntityModel<AbstractClientPlayerEntity> model(AbstractClientPlayerEntity p) {
        boolean thin = "slim".equals(p.getModel());
        if (thin) {
            if (slim == null) slim = new PlayerEntityModel<>(MinecraftClient.getInstance().getEntityModelLoader().getModelPart(ModelLayers.UNIFORM_SLIM), true);
            return slim;
        }
        if (classic == null) classic = new PlayerEntityModel<>(MinecraftClient.getInstance().getEntityModelLoader().getModelPart(ModelLayers.UNIFORM), false);
        return classic;
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vcp, int light, AbstractClientPlayerEntity player,
                       float limbAngle, float limbDistance, float tickDelta, float animationProgress,
                       float headYaw, float headPitch) {
        if (player.isInvisible() || player.isSpectator()) return;
        PlayerEntityModel<AbstractClientPlayerEntity> m = model(player);
        getContextModel().copyBipedStateTo(m);
        m.setAngles(player, limbAngle, limbDistance, animationProgress, headYaw, headPitch);
        m.setVisible(true);
        m.head.visible = false;
        m.hat.visible = false;
        int overlay = LivingEntityRenderer.getOverlay(player, 0f);
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE));
        m.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);

        // belt bag: front of the right hip, follows the animated body (walking, sneaking, ...)
        matrices.push();
        getContextModel().body.rotate(matrices);
        matrices.translate(-1.0 / 16.0, 8.4 / 16.0, -2.7 / 16.0);
        matrices.scale(0.25f, 0.25f, 0.25f);
        BagModel.render(matrices, vcp, light, overlay, 0f, 0f);
        matrices.pop();
    }

    /** First-person arm: vanilla draws only the bare arm, so the sleeve parts of the uniform are added on top. */
    public static void renderArm(MatrixStack matrices, VertexConsumerProvider vcp, int light, AbstractClientPlayerEntity player,
                                 boolean right, ModelPart refArm, ModelPart refSleeve) {
        if (player.isInvisible()) return;
        PlayerEntityModel<AbstractClientPlayerEntity> m = model(player);
        ModelPart arm = right ? m.rightArm : m.leftArm;
        ModelPart sleeve = right ? m.rightSleeve : m.leftSleeve;
        arm.copyTransform(refArm);
        sleeve.copyTransform(refSleeve);
        arm.pitch = 0f;
        sleeve.pitch = 0f;
        arm.visible = true;
        sleeve.visible = true;
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE));
        arm.render(matrices, vc, light, OverlayTexture.DEFAULT_UV);
        sleeve.render(matrices, vc, light, OverlayTexture.DEFAULT_UV);
    }
}
