package ru.containmentprotocol.client;

import ru.containmentprotocol.client.hud.Ui;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import ru.containmentprotocol.expedition.FacilityTerminalSystem;

public final class FacilityTerminalShopScreen extends Screen {
    private final BlockPos terminalPos;
    private int balance;

    private static final String[] NAMES = {
            "ФОНАРИК", "АПТЕЧКА", "ДАТЧИК ДВИЖЕНИЯ", "ЗАЩИТНАЯ МАСКА",
            "УСТРОЙСТВО ПОДАВЛЕНИЯ", "ШУМОВАЯ ПРИМАНКА", "УСИЛЕННЫЙ КОНТЕЙНЕР",
            "БИОСКАНЕР", "КАРТА ДОСТУПА I", "КАРТА ДОСТУПА II", "КАРТА ДОСТУПА III"
    };
    private static final String[] IDS = {
            "buy_flashlight", "buy_medkit", "buy_motion_detector", "buy_protective_mask",
            "buy_suppression_device", "buy_noise_lure", "buy_reinforced_container",
            "buy_field_scanner", "buy_access_card_1", "buy_access_card_2", "buy_access_card_3"
    };
    private static final int[] PRICES = {100, 250, 350, 400, 900, 300, 450, 500, 600, 600, 600};

    public FacilityTerminalShopScreen(BlockPos terminalPos, int balance) {
        super(Text.literal("EIDOS // FACILITY ARMORY"));
        this.terminalPos = terminalPos;
        this.balance = balance;
    }

    @Override
    protected void init() {
        clearChildren();
        int left = (width - 390) / 2;
        int top = (height - 300) / 2;
        for (int i = 0; i < NAMES.length; i++) {
            final int index = i;
            int x = left + 14 + (i % 2) * 184;
            int y = top + 64 + (i / 2) * 27;
            addDrawableChild(ButtonWidget.builder(
                    Text.literal(NAMES[i] + "  /  $" + PRICES[i]),
                    button -> {
                        if (balance >= PRICES[index]) {
                            send(IDS[index]);
                            balance -= PRICES[index];
                        }
                    }).dimensions(x, y, 176, 22).build());
        }
        String[] upNames = {"УЛУЧШ.: СТИМУЛЯТОРЫ", "УЛУЧШ.: ЭКЗОСКЕЛЕТ"};
        String[] upIds = {"upgrade_bleedout", "upgrade_carry"};
        for (int u = 0; u < 2; u++) {
            final String id = upIds[u];
            addDrawableChild(ButtonWidget.builder(Text.literal(upNames[u] + "  /  от $700"), button -> send(id))
                    .dimensions(left + 14 + u * 184, top + 64 + 6 * 27, 176, 22).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("НАЗАД К ТЕРМИНАЛУ"),
                button -> close()).dimensions(left + 14, top + 252, 362, 22).build());
    }

    private void send(String action) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBlockPos(terminalPos);
        buf.writeString(action);
        ClientPlayNetworking.send(FacilityTerminalSystem.TERMINAL_ACTION, buf);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        int left = (width - 390) / 2;
        int top = (height - 300) / 2;
        context.fill(left - 2, top - 2, left + 392, top + 302, Ui.BG);
        context.fill(left, top, left + 390, top + 300, Ui.SURFACE);
        context.fill(left, top, left + 390, top + 3, Ui.AMBER);
        context.drawTextWithShadow(textRenderer, "EIDOS  /  АРСЕНАЛ КОМПЛЕКСА", left + 14, top + 14, Ui.WHITE);
        context.drawTextWithShadow(textRenderer, "СНАРЯЖЕНИЕ ДЛЯ СЛЕДУЮЩЕЙ ЭКСПЕДИЦИИ", left + 14, top + 31, Ui.GREY);
        context.drawTextWithShadow(textRenderer, "БАЛАНС КОМАНДЫ: $" + balance, left + 14, top + 48, Ui.GREEN);
        super.render(context, mouseX, mouseY, delta);
        Immersion.bootOverlay(context, width, height);
    }

    @Override
    public boolean shouldPause() { return false; }
}
