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
import ru.containmentprotocol.client.Immersion;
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
        if (Immersion.handsActive()) {
            if (hand == Hand.MAIN_HAND) {
                float e = Immersion.hands();
                float t = Immersion.typingTime();
                for (Arm arm : new Arm[]{Arm.RIGHT, Arm.LEFT}) {
                    float f = arm == Arm.RIGHT ? 1f : -1f;
                    float key = Math.max(0f, MathHelper.sin(t * 13f + (arm == Arm.RIGHT ? 0f : 2.1f))) * 0.03f;
                    matrices.push();
                    matrices.translate(-f * 0.40, 0.26 - (1f - e) * 0.6 - key, 0.0);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(f * 12f));
                    renderArmHoldingItem(matrices, vertexConsumers, light, 0f, 0f, arm);
                    matrices.pop();
                }
            }
            ci.cancel();
            return;
        }
        Viewmodel.apply(matrices, hand, item);
    }
}
