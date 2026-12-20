package ru.containmentprotocol.client.mixin;

import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.containmentprotocol.client.CameraMotion;
import ru.containmentprotocol.client.Immersion;

/** Applies the extra camera motion (roll / lean / landing) to the world view matrix. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "renderWorld", at = @At("HEAD"))
    private void cp$cameraMotion(float tickDelta, long limitTime, MatrixStack matrices, CallbackInfo ci) {
        CameraMotion.apply(matrices, tickDelta);
    }

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void cp$fov(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Double> cir) {
        if (!changingFov) return;
        double f = cir.getReturnValue();
        if (Immersion.active()) f *= Immersion.fovScale();
        if (ru.containmentprotocol.client.BagAnimation.active()) f *= ru.containmentprotocol.client.BagAnimation.fovScale();
        cir.setReturnValue(f);
    }
}
