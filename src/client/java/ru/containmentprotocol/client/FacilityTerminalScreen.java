package ru.containmentprotocol.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class FacilityTerminalScreen extends Screen {
    private final String phase;
    private final int expedition, difficulty, threat, samples, quota, cargo, balance, extractionSeconds;
    private final boolean powerOnline;

    public FacilityTerminalScreen(String phase, int expedition, int difficulty, int threat,
                                  int samples, int quota, int cargo, int balance,
                                  int extractionSeconds, boolean powerOnline) {
        super(Text.literal("CONTAINMENT PROTOCOL — Facility Terminal"));
        this.phase = phase;
        this.expedition = expedition;
        this.difficulty = difficulty;
        this.threat = threat;
        this.samples = samples;
        this.quota = quota;
        this.cargo = cargo;
        this.balance = balance;
        this.extractionSeconds = extractionSeconds;
        this.powerOnline = powerOnline;
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        int left = (width - 300) / 2;
        int top = (height - 204) / 2;
        context.fill(left - 2, top - 2, left + 302, top + 206, 0xFF080B10);
        context.fill(left, top, left + 300, top + 204, 0xFF151B23);
        context.fill(left, top, left + 300, top + 3, 0xFFB52B36);
        context.fill(left + 12, top + 43, left + 288, top + 44, 0xFF39434F);

        context.drawTextWithShadow(textRenderer, "CONTAINMENT PROTOCOL", left + 14, top + 12, 0xFFE7E9EC);
        context.drawTextWithShadow(textRenderer, "FACILITY TERMINAL  /  #" + expedition, left + 14, top + 28, 0xFF9AA6B2);
        context.drawTextWithShadow(textRenderer, "EXPEDITION STATUS", left + 14, top + 53, 0xFF8F9BA8);
        context.drawTextWithShadow(textRenderer, phase.replace('_', ' ').toUpperCase(), left + 14, top + 67, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, "DIFFICULTY  " + difficulty + " / 10", left + 164, top + 67, 0xFFE6C66B);

        context.drawTextWithShadow(textRenderer, "FACILITY POWER", left + 14, top + 91, 0xFF8F9BA8);
        context.drawTextWithShadow(textRenderer, powerOnline ? "ONLINE" : "OFFLINE", left + 14, top + 105,
                powerOnline ? 0xFF72D69A : 0xFFFF626B);
        context.drawTextWithShadow(textRenderer, "BIOLOGICAL THREAT  " + threat + "%", left + 164, top + 91, 0xFF8F9BA8);
        context.fill(left + 164, top + 108, left + 286, top + 114, 0xFF303943);
        int threatWidth = (int)(122 * Math.max(0, Math.min(100, threat)) / 100.0);
        if (threatWidth > 0) context.fill(left + 164, top + 108, left + 164 + threatWidth, top + 114,
                threat >= 75 ? 0xFFE34B55 : 0xFFC58A45);

        context.fill(left + 14, top + 126, left + 286, top + 127, 0xFF39434F);
        context.drawTextWithShadow(textRenderer, "RECOVERED SAMPLES", left + 14, top + 137, 0xFF8F9BA8);
        context.drawTextWithShadow(textRenderer, String.valueOf(samples), left + 14, top + 151, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, "CARGO VALUE", left + 91, top + 137, 0xFF8F9BA8);
        context.drawTextWithShadow(textRenderer, "$" + cargo, left + 91, top + 151, 0xFF72D69A);
        context.drawTextWithShadow(textRenderer, "QUOTA", left + 190, top + 137, 0xFF8F9BA8);
        context.drawTextWithShadow(textRenderer, "$" + quota, left + 190, top + 151, 0xFFE6C66B);

        context.drawTextWithShadow(textRenderer, "TEAM BALANCE  $" + balance, left + 14, top + 174, 0xFFD8DDE3);
        if ("extraction".equalsIgnoreCase(phase))
            context.drawTextWithShadow(textRenderer, "EVACUATION  " + extractionSeconds + "s", left + 174, top + 174, 0xFFFF7777);
        context.drawCenteredTextWithShadow(textRenderer, "ESC  —  CLOSE", width / 2, top + 190, 0xFF7E8995);
        super.render(context, mouseX, mouseY, delta);
    }
}
