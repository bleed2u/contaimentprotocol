package ru.containmentprotocol.client.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.containmentprotocol.client.BagAnimation;
import ru.containmentprotocol.client.Immersion;
import ru.containmentprotocol.client.render.BagModel;
import ru.containmentprotocol.client.Viewmodel;

/** Sway / use animations for the held item and the "hands on the keyboard" pose while using a terminal. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @Shadow
    protected abstract void renderArmHoldingItem(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                                                 float equipProgress, float swingProgress, Arm arm);

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void cp$viewmodel(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress,
                              ItemStack item, float equipProgress, MatrixStack matrices,
                              VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        if (BagAnimation.active()) {
            if (hand == Hand.MAIN_HAND) renderBagScene(matrices, vertexConsumers, light);
            ci.cancel();
            return;
        }
        if (Immersion.handsActive()) {
            if (hand == Hand.MAIN_HAND) {
                float e = Immersion.hands();
                float t = Immersion.typingTime();
                for (Arm arm : new Arm[]{Arm.RIGHT, Arm.LEFT}) {
                    float f = arm == Arm.RIGHT ? 1f : -1f;
                    float key = Math.max(0f, MathHelper.sin(t * 13f + (arm == Arm.RIGHT ? 0f : 2.1f))) * 0.03f;
                    matrices.push();
                    // vanilla "map" pose anchors the arm at (f*0.64, -0.6, -0.72) and turns it 45 deg inwards (arms cross):
                    // undo that turn around the anchor, then slide both arms towards the centre, parallel
                    matrices.translate(-f * 0.30, 0.30 - (1f - e) * 0.6 - key, 0.05);
                    matrices.translate(f * 0.64, -0.6, -0.72);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-f * 48f));
                    matrices.translate(-f * 0.64, 0.6, 0.72);
                    renderArmHoldingItem(matrices, vertexConsumers, light, 0f, 0f, arm);
                    matrices.pop();
                }
            }
            ci.cancel();
            return;
        }
        Viewmodel.apply(matrices, hand, item);
    }

    /** First-person bag: it hangs at the belt below the view, the left hand holds it, the right hand zips it open. */
    private void renderBagScene(MatrixStack matrices, VertexConsumerProvider vcp, int light) {
        float e = BagAnimation.hands(), zip = BagAnimation.zip(), lid = BagAnimation.lid(), zoom = BagAnimation.zoom();
        float t = BagAnimation.time();
        // --- the bag
        matrices.push();
        matrices.translate(0.0, -0.60 - (1f - e) * 0.55 + zoom * 0.12, -0.78 + zoom * 0.18);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(38f));
        matrices.scale(-0.28f, -0.28f, 0.28f);
        BagModel.render(matrices, vcp, light, net.minecraft.client.render.OverlayTexture.DEFAULT_UV, lid, zip);
        matrices.pop();
        // --- hands (same "undo the inward turn" trick as the terminal pose)
        for (Arm arm : new Arm[]{Arm.LEFT, Arm.RIGHT}) {
            float f = arm == Arm.RIGHT ? 1f : -1f;
            float dx, dy, dz;
            if (arm == Arm.LEFT) {                       // holds the bag steady, tiny breathing movement
                dx = -f * 0.34f; dy = 0.16f + MathHelper.sin(t * 2f) * 0.004f; dz = 0.10f;
            } else {                                     // pulls the zipper from right to left with small tugs
                dx = -f * 0.34f + (1f - zip) * 0.10f - zip * 0.16f; dy = 0.20f + MathHelper.sin(zip * 22f) * 0.012f * (zip > 0f && zip < 1f ? 1f : 0f); dz = 0.0f;
            }
            matrices.push();
            matrices.translate(dx, dy - (1f - e) * 0.7, dz);
            matrices.translate(f * 0.64, -0.6, -0.72);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-f * 48f));
            matrices.translate(-f * 0.64, 0.6, 0.72);
            renderArmHoldingItem(matrices, vcp, light, 0f, 0f, arm);
            matrices.pop();
        }
    }
}
