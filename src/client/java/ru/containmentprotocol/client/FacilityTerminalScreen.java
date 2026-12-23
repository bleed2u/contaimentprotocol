package ru.containmentprotocol.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import ru.containmentprotocol.expedition.FacilityTerminalSystem;

import ru.containmentprotocol.client.hud.Ui;

public class FacilityTerminalScreen extends Screen {
    private final BlockPos terminalPos;
    private final String phase;
    private final String facilityProfile;
    private final int expedition, difficulty, threat, samples, quota, cargo, balance, extractionSeconds, onlinePlayers;
    private final int[] sampleCounts;
    private final boolean powerOnline, lockdown;

    public FacilityTerminalScreen(BlockPos terminalPos, String phase, String facilityProfile, int expedition, int difficulty, int threat,
                                  int samples, int quota, int cargo, int balance,
                                  int extractionSeconds, boolean powerOnline, boolean lockdown, int onlinePlayers, int[] sampleCounts) {
        super(Text.literal("CONTAINMENT PROTOCOL — Facility Terminal"));
        this.terminalPos = terminalPos;
        this.phase = phase;
        this.facilityProfile = facilityProfile;
        this.expedition = expedition;
        this.difficulty = difficulty;
        this.threat = threat;
        this.samples = samples;
        this.quota = quota;
        this.cargo = cargo;
        this.balance = balance;
        this.extractionSeconds = extractionSeconds;
        this.powerOnline = powerOnline;
        this.lockdown = lockdown;
        this.onlinePlayers = onlinePlayers;
        this.sampleCounts = sampleCounts.clone();
    }

    @Override
    protected void init() {
        int left = (width - 336) / 2;
        int top = (height - 376) / 2;
        int buttonWidth = 150;
        int gap = 12;

        ButtonWidget refresh = ButtonWidget.builder(Text.literal("↻"), button -> sendAction("refresh"))
                .dimensions(left + 302, top + 10, 20, 20).build();
        addDrawableChild(refresh);

        ButtonWidget lowerDifficulty = ButtonWidget.builder(Text.literal("−"),
                button -> sendAction("difficulty_down"))
                .dimensions(left + 278, top + 58, 20, 20).build();
        lowerDifficulty.active = !isActivePhase();
        addDrawableChild(lowerDifficulty);

        ButtonWidget raiseDifficulty = ButtonWidget.builder(Text.literal("+"),
                button -> sendAction("difficulty_up"))
                .dimensions(left + 302, top + 58, 20, 20).build();
        raiseDifficulty.active = !isActivePhase();
        addDrawableChild(raiseDifficulty);

        ButtonWidget shop = ButtonWidget.builder(Text.literal("ОТКРЫТЬ АРСЕНАЛ / МАГАЗИН"),
                button -> MinecraftClient.getInstance().setScreen(new FacilityTerminalShopScreen(terminalPos, balance)))
                .dimensions(left + 14, top + 280, 150, 20).build();
        shop.active = !isActivePhase();
        addDrawableChild(shop);

        ButtonWidget profile = ButtonWidget.builder(Text.literal("КОМПЛЕКС: " + facilityProfile.toUpperCase() + " ▶"),
                button -> sendAction("profile_next"))
                .dimensions(left + 14 + buttonWidth + gap, top + 280, buttonWidth, 20).build();
        profile.active = !isActivePhase();
        addDrawableChild(profile);

        ButtonWidget start = ButtonWidget.builder(Text.literal("ЗАПУСТИТЬ ЭКСПЕДИЦИЮ"),
                button -> sendAction("start"))
                .dimensions(left + 14, top + 304, buttonWidth, 20).build();
        start.active = !isActivePhase();
        addDrawableChild(start);

        boolean results = "results".equals(phase);
        ButtonWidget explore = ButtonWidget.builder(Text.literal(results ? "СДАТЬ ОБРАЗЦЫ" : "НАЧАТЬ ИССЛЕДОВАНИЕ"),
                button -> sendAction(results ? "deliver" : "explore"))
                .dimensions(left + 14 + buttonWidth + gap, top + 304, buttonWidth, 20).build();
        explore.active = "deployment".equals(phase) || results;
        addDrawableChild(explore);

        ButtonWidget extract = ButtonWidget.builder(Text.literal("НАЧАТЬ ЭВАКУАЦИЮ"),
                button -> sendAction("extract"))
                .dimensions(left + 14, top + 328, buttonWidth, 20).build();
        extract.active = "exploration".equals(phase);
        addDrawableChild(extract);

        ButtonWidget power = ButtonWidget.builder(Text.literal(powerOnline ? "ОТКЛЮЧИТЬ ПИТАНИЕ" : "ВОССТАНОВИТЬ ПИТАНИЕ"),
                button -> sendAction("power"))
                .dimensions(left + 14 + buttonWidth + gap, top + 328, buttonWidth, 20).build();
        power.active = "exploration".equals(phase);
        addDrawableChild(power);

        ButtonWidget lockdownButton = ButtonWidget.builder(
                Text.literal(lockdown ? "СНЯТЬ БЛОКИРОВКУ КОМПЛЕКСА" : "АКТИВИРОВАТЬ БЛОКИРОВКУ"),
                button -> sendAction("lockdown"))
                .dimensions(left + 14, top + 352, 308, 20).build();
        lockdownButton.active = "exploration".equals(phase) && powerOnline;
        addDrawableChild(lockdownButton);
    }

    private boolean isActivePhase() {
        return "deployment".equals(phase) || "exploration".equals(phase) || "extraction".equals(phase);
    }

    private void sendAction(String action) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBlockPos(terminalPos);
        buf.writeString(action);
        ClientPlayNetworking.send(FacilityTerminalSystem.TERMINAL_ACTION, buf);
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        int left = (width - 336) / 2;
        int top = (height - 376) / 2;
        context.fill(left - 2, top - 2, left + 338, top + 378, Ui.BG);
        context.fill(left, top, left + 336, top + 376, Ui.SURFACE);
        context.fill(left, top, left + 336, top + 3, Ui.AMBER);
        context.fill(left + 14, top + 43, left + 322, top + 44, Ui.LINE);

        context.drawTextWithShadow(textRenderer, "CONTAINMENT PROTOCOL", left + 14, top + 12, Ui.WHITE);
        context.drawTextWithShadow(textRenderer, "FACILITY " + facilityProfile.toUpperCase() + "  /  EXPEDITION #" + expedition,
                left + 14, top + 28, Ui.GREY);
        context.drawTextWithShadow(textRenderer, "EXPEDITION STATUS", left + 14, top + 53, Ui.GREY);
        context.drawTextWithShadow(textRenderer, phase.replace('_', ' ').toUpperCase(), left + 14, top + 67, Ui.WHITE);
        context.drawTextWithShadow(textRenderer, "LEVEL  " + difficulty + " / 10", left + 190, top + 67, Ui.AMBER);

        context.drawTextWithShadow(textRenderer, "FACILITY POWER", left + 14, top + 91, Ui.GREY);
        context.drawTextWithShadow(textRenderer, powerOnline ? "ONLINE" : "OFFLINE", left + 14, top + 105,
                powerOnline ? Ui.GREEN : Ui.RED);
        context.drawTextWithShadow(textRenderer, "BIOLOGICAL THREAT  " + threat + "%",
                left + 190, top + 91, Ui.GREY);
        context.fill(left + 190, top + 108, left + 322, top + 114, Ui.TRACK);
        int threatWidth = (int)(132 * Math.max(0, Math.min(100, threat)) / 100.0);
        if (threatWidth > 0) context.fill(left + 190, top + 108, left + 190 + threatWidth, top + 114,
                threat >= 75 ? Ui.RED : Ui.AMBER_DIM);

        context.fill(left + 14, top + 126, left + 322, top + 127, Ui.LINE);
        context.drawTextWithShadow(textRenderer, "ОБРАЗЦЫ: " + samples, left + 14, top + 137, Ui.GREY);
        context.drawTextWithShadow(textRenderer, "СТОИМОСТЬ ГРУЗА: $" + cargo, left + 112, top + 137, Ui.GREEN);
        context.drawTextWithShadow(textRenderer, "КВОТА: $" + quota, left + 244, top + 137, Ui.AMBER);

        int quotaProgress = quota <= 0 ? 100 : (int)Math.max(0, Math.min(100, (long)cargo * 100 / quota));
        context.fill(left + 14, top + 158, left + 322, top + 165, Ui.TRACK);
        int quotaWidth = 308 * quotaProgress / 100;
        if (quotaWidth > 0) context.fill(left + 14, top + 158, left + 14 + quotaWidth, top + 165,
                quotaProgress >= 100 ? Ui.GREEN : Ui.AMBER_DIM);
        context.drawTextWithShadow(textRenderer, "ВЫПОЛНЕНИЕ КВОТЫ: " + quotaProgress + "%",
                left + 14, top + 170, Ui.GREY);

        context.drawTextWithShadow(textRenderer, "БАЛАНС КОМАНДЫ  $" + balance, left + 14, top + 188, Ui.WHITE);
        context.drawTextWithShadow(textRenderer, "СОТРУДНИКОВ В СЕТИ: " + onlinePlayers,
                left + 190, top + 188, Ui.GREY);
        context.drawTextWithShadow(textRenderer, lockdown ? "LOCKDOWN: ACTIVE" : "LOCKDOWN: INACTIVE",
                left + 14, top + 202, lockdown ? Ui.RED : Ui.GREEN);
        if ("extraction".equalsIgnoreCase(phase))
            context.drawTextWithShadow(textRenderer, "ЭВАКУАЦИЯ: " + extractionSeconds + " сек.",
                    left + 190, top + 202, Ui.RED);

        context.fill(left + 14, top + 216, left + 322, top + 217, Ui.LINE);
        context.drawTextWithShadow(textRenderer, "МАНИФЕСТ ОБРАЗЦОВ", left + 14, top + 222, Ui.GREY);
        drawManifestLine(context, left + 14, top + 237, "ТКАНЬ", sampleCounts[0], "КРОВЬ", sampleCounts[1]);
        drawManifestLine(context, left + 14, top + 250, "ПАРАЗИТ", sampleCounts[2], "ОРГАН", sampleCounts[3]);
        drawManifestLine(context, left + 14, top + 263, "ИНФИЦИРОВАННОЕ ЯДРО", sampleCounts[4], "КУЛЬТУРА", sampleCounts[5]);
        super.render(context, mouseX, mouseY, delta);
        Immersion.bootOverlay(context, width, height);
    }

    private void drawManifestLine(DrawContext context, int x, int y,
                                  String firstName, int firstCount, String secondName, int secondCount) {
        context.drawTextWithShadow(textRenderer, firstName + " x" + firstCount, x, y, Ui.WHITE);
        context.drawTextWithShadow(textRenderer, secondName + " x" + secondCount, x + 164, y, Ui.WHITE);
    }
}
