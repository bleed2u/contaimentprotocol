package ru.containmentprotocol.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import ru.containmentprotocol.client.hud.HudData;
import ru.containmentprotocol.economy.SampleRegistry;
import ru.containmentprotocol.item.ModItems;

import static ru.containmentprotocol.client.hud.Ui.*;

/**
 * Tactical inventory: GTFO-style dark panels, SCP:SL-like slot grid, a paper-doll of the employee on the left and
 * a data panel on the right with live cargo value and a description of the item under the cursor.
 */
public class TacticalInventoryScreen extends HandledScreen<PlayerScreenHandler> {
    private final PlayerEntity player;

    public TacticalInventoryScreen(PlayerEntity player) {
        super(player.playerScreenHandler, player.getInventory(), Text.literal("СНАРЯЖЕНИЕ"));
        this.player = player;
    }

    @Override
    protected void init() {
        super.init();
        titleX = 10000; // hide vanilla titles
        playerInventoryTitleX = 10000;
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) { }

    @Override
    public boolean shouldPause() { return false; }

    private int carriedValue() {
        int total = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            String id = ModItems.getSampleId(s.getItem());
            if (id == null) continue;
            SampleRegistry.SampleType t = SampleRegistry.get(id);
            if (t != null) total += t.value() * s.getCount();
        }
        return total;
    }

    private int carriedCount() {
        int n = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (ModItems.getSampleId(s.getItem()) != null) n += s.getCount();
        }
        return n;
    }

    @Override
    protected void drawBackground(DrawContext c, float delta, int mouseX, int mouseY) {
        int x = this.x, y = this.y, w = backgroundWidth, h = backgroundHeight;
        float time = player.age + delta;

        // ---- centre: slot grid ------------------------------------------------------------
        panel(c, x - 6, y - 6, w + 12, h + 12, AMBER);
        text(c, "СНАРЯЖЕНИЕ", x + 2, y - 1, AMBER_DIM);
        text(c, "ГРУЗ", x + 2, y + 72, AMBER_DIM);
        text(c, "БЫСТРЫЙ ДОСТУП", x + 2, y + 130, AMBER_DIM);
        text(c, "ПОЯС", x + 98, y - 1, AMBER_DIM);
        for (Slot s : handler.slots) {
            int sx = x + s.x - 1, sy = y + s.y - 1;
            boolean hotbar = s.id >= 36 && s.id <= 44;
            boolean armor = s.id >= 5 && s.id <= 8;
            int bg = hotbar ? 0xFF1B1608 : 0xFF14181E;
            int edge = hotbar ? AMBER_DIM : 0xFF2B323B;
            c.fill(sx, sy, sx + 18, sy + 18, bg);
            c.fill(sx, sy, sx + 18, sy + 1, edge); c.fill(sx, sy + 17, sx + 18, sy + 18, edge);
            c.fill(sx, sy, sx + 1, sy + 18, edge); c.fill(sx + 17, sy, sx + 18, sy + 18, edge);
            if (armor) c.fill(sx + 1, sy + 1, sx + 3, sy + 3, AMBER_DIM);
            if (hotbar) text(c, Integer.toString(s.id - 35), sx + 2, sy + 1, 0xFF6B5A33);
        }

        // ---- left: paper doll --------------------------------------------------------------
        int lx = x - 6 - 4 - 120;
        panel(c, lx, y - 6, 120, h + 12, AMBER_DIM);
        text(c, "СОТРУДНИК", lx + 8, y - 1, GREY);
        text(c, player.getName().getString(), lx + 8, y + 10, WHITE);
        c.fill(lx + 8, y + 22, lx + 112, y + 23, 0xFF39434F);
        // scanning frame behind the model
        for (int i = 0; i < 4; i++) {
            int bx = lx + 12, by = y + 30, bw = 96, bh = 104;
            c.fill(bx, by, bx + 8, by + 1, AMBER); c.fill(bx, by, bx + 1, by + 8, AMBER);
            c.fill(bx + bw - 8, by, bx + bw, by + 1, AMBER); c.fill(bx + bw - 1, by, bx + bw, by + 8, AMBER);
            c.fill(bx, by + bh - 1, bx + 8, by + bh, AMBER); c.fill(bx, by + bh - 8, bx + 1, by + bh, AMBER);
            c.fill(bx + bw - 8, by + bh - 1, bx + bw, by + bh, AMBER); c.fill(bx + bw - 1, by + bh - 8, bx + bw, by + bh, AMBER);
        }
        int scan = y + 30 + (int) ((time * 1.2f) % 104);
        c.fill(lx + 12, scan, lx + 108, scan + 1, alpha(AMBER, 0.35f));
        InventoryScreen.drawEntity(c, lx + 60, y + 124, 44, (float) (lx + 60) - mouseX, (float) (y + 124 - 60) - mouseY, client.player);
        float hp = player.getHealth() / player.getMaxHealth();
        text(c, "СОСТОЯНИЕ", lx + 8, y + 141, GREY);
        segBar(c, lx + 8, y + 152, 104, 5, hp, 20, hp < 0.35f ? RED : GREEN, 0xFF1B2028);

        // ---- right: data panel -----------------------------------------------------------
        int rx = x + w + 6 + 4, rw = 150;
        panel(c, rx, y - 6, rw, h + 12, AMBER_DIM);
        text(c, "ДАННЫЕ ГРУЗА", rx + 8, y - 1, GREY);
        textScaled(c, money(carriedValue()), rx + 8, y + 10, 1.5f, GREEN);
        text(c, "ОБРАЗЦОВ ПРИ СЕБЕ: " + carriedCount(), rx + 8, y + 28, WHITE);
        if (HudData.active()) {
            float q = HudData.quota <= 0 ? 1f : Math.min(1f, (HudData.cargo + carriedValue()) / (float) HudData.quota);
            text(c, "КВОТА КОМАНДЫ", rx + 8, y + 42, GREY);
            bar(c, rx + 8, y + 53, rw - 16, 4, q, q >= 1f ? GREEN : AMBER);
            text(c, money(HudData.cargo + carriedValue()) + " / " + money(HudData.quota), rx + 8, y + 61, q >= 1f ? GREEN : AMBER);
        } else {
            text(c, "ЭКСПЕДИЦИЯ НЕ АКТИВНА", rx + 8, y + 45, GREY);
            text(c, "БАЛАНС: " + money(HudData.money), rx + 8, y + 57, AMBER);
        }
        c.fill(rx + 8, y + 76, rx + rw - 8, y + 77, 0xFF39434F);
        text(c, "ВЫБРАННЫЙ ПРЕДМЕТ", rx + 8, y + 82, GREY);
        Slot focus = focusedSlot;
        ItemStack st = focus != null && focus.hasStack() ? focus.getStack() : ItemStack.EMPTY;
        if (st.isEmpty()) {
            text(c, "—", rx + 8, y + 96, 0xFF55595E);
        } else {
            c.drawItem(st, rx + 8, y + 94);
            text(c, trim(st.getName().getString(), 17), rx + 30, y + 91, WHITE);
            String id = ModItems.getSampleId(st.getItem());
            if (id != null && SampleRegistry.get(id) != null)
                text(c, money(SampleRegistry.get(id).value() * st.getCount()), rx + 30, y + 101, GREEN);
            String[] d = ItemInfo.description(st);
            if (d != null) {
                int yy = y + 118;
                for (String line : d) for (String part : wrap(line, 26)) { text(c, part, rx + 8, yy, 0xFFB3BCC6); yy += 10; }
            }
        }
        float pulse = 0.5f + 0.5f * MathHelper.sin(time * 0.15f);
        c.fill(rx + rw - 14, y - 1, rx + rw - 8, y + 1 + 4, alpha(AMBER, 0.4f + 0.6f * pulse));
    }

    private static String trim(String s, int max) { return s.length() <= max ? s : s.substring(0, max - 1) + "…"; }

    private static java.util.List<String> wrap(String s, int width) {
        java.util.List<String> out = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            if (line.length() + word.length() + 1 > width && line.length() > 0) { out.add(line.toString()); line.setLength(0); }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }
}
