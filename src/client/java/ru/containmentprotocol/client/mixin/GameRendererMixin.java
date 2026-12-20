package ru.containmentprotocol.client.mixin;

import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.containmentprotocol.client.CameraMotion;

/** Applies the extra camera motion (roll / lean / landing) to the world view matrix. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "renderWorld", at = @At("HEAD"))
    private void cp$cameraMotion(float tickDelta, long limitTime, MatrixStack matrices, CallbackInfo ci) {
        CameraMotion.apply(matrices, tickDelta);
    }
}
