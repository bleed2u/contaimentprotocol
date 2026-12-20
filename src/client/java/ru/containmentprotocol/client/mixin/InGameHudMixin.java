package ru.containmentprotocol.client.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.containmentprotocol.client.hud.HudRenderer;

/** Hides the vanilla hotbar / health / hunger / XP: the mod draws its own tactical HUD. */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
    private void cp$hotbar(float tickDelta, DrawContext context, CallbackInfo ci) {
        if (HudRenderer.enabled()) ci.cancel();
    }

    @Inject(method = "renderStatusBars", at = @At("HEAD"), cancellable = true)
    private void cp$status(DrawContext context, CallbackInfo ci) {
        if (HudRenderer.enabled()) ci.cancel();
    }

    @Inject(method = "renderExperienceBar", at = @At("HEAD"), cancellable = true)
    private void cp$xp(DrawContext context, int x, CallbackInfo ci) {
        if (HudRenderer.enabled()) ci.cancel();
    }
}
