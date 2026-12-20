package ru.containmentprotocol.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import ru.containmentprotocol.client.hud.HudData;
import ru.containmentprotocol.economy.SampleRegistry;
import ru.containmentprotocol.inventory.GridRules;
import ru.containmentprotocol.item.ModItems;

import java.util.HashSet;
import java.util.Set;

import static ru.containmentprotocol.client.hud.Ui.*;

/**
 * Backpack inventory: a canvas rucksack seen from the first person, floating over the live world (not paused, no dimming).
 * The main compartment is a 9x3 grid where items occupy several cells (see {@link GridRules}); the front pocket holds
 * the three hand slots and the head slot.
 */
public class TacticalInventoryScreen extends HandledScreen<PlayerScreenHandler> {
    private static final int CS = 22;               // cell size (logical units)
    private static final int PW = 384, PH = 236;    // backpack size (logical units)
    private static final int HEAD_ID = 5, HAND0_ID = 36, HANDS = 3;
    private static final int BAG = 0xF02E3326, BAG2 = 0xF03C4331, STRAP = 0xF0232719, LINING = 0xF00E100B;
    private static final int STITCH = 0xFF8C9070, METAL = 0xFFB4B8AA, GLOW = 0xFFE3C679;
    private float scale = 1f;

    private final PlayerEntity player;
    private int px, py, gx, gy;
    private long denyUntil;
    private final int[][] owner = new int[GridRules.ROWS][GridRules.COLS];

    public TacticalInventoryScreen(PlayerEntity player) {
        super(player.playerScreenHandler, player.getInventory(), Text.literal("РЮКЗАК"));
        this.player = player;
    }

    @Override
    protected void init() {
        super.init();
        titleX = 10000;
        playerInventoryTitleX = 10000;
        scale = Math.max(0.5f, Math.min(2.0f, Math.min(width / (PW + 24f), height / (PH + 36f))));
        float lw = width / scale, lh = height / scale;
        px = (int) ((lw - PW) / 2);
        py = (int) ((lh - PH) / 2) + 6;
        gx = px + (PW - GridRules.COLS * CS) / 2;
        gy = py + 54;
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) { }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) { }

    // ------------------------------------------------------------------ helpers
    private Slot slotById(int id) { return handler.getSlot(id); }

    private void rebuildOwners() {
        for (int[] row : owner) java.util.Arrays.fill(row, -1);
        for (int i = 0; i < GridRules.COLS * GridRules.ROWS; i++) {
            ItemStack s = slotById(GridRules.FIRST + i).getStack();
            if (s.isEmpty()) continue;
            int[] f = GridRules.footprint(s);
            int col = i % GridRules.COLS, row = i / GridRules.COLS;
            for (int r = row; r < Math.min(GridRules.ROWS, row + f[1]); r++)
                for (int c = col; c < Math.min(GridRules.COLS, col + f[0]); c++)
                    if (owner[r][c] < 0) owner[r][c] = i;
        }
    }

    private int cellCol(double mx) { return (int) Math.floor((mx - gx) / CS); }
    private int cellRow(double my) { return (int) Math.floor((my - gy) / CS); }
    private boolean inGrid(int col, int row) { return col >= 0 && row >= 0 && col < GridRules.COLS && row < GridRules.ROWS; }

    private int headX() { return px + 170; }
    private int headY() { return py + 152; }
    private int handX(int i) { return px + 26 + i * 40; }
    private int handY() { return py + 152; }
    private static final int HS = 34;

    private int handAt(double mx, double my) {
        for (int i = 0; i < HANDS; i++) if (over(mx, my, handX(i), handY(), HS, HS)) return i;
        return -1;
    }

    private boolean over(double mx, double my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

    private boolean inPanel(double mx, double my) { return over(mx, my, px, py, PW, PH); }

    private void deny() {
        denyUntil = System.currentTimeMillis() + 250;
        if (client != null) client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_DISPENSER_FAIL, 1.4f));
    }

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

    /** Draws a stack scaled to fill a footprint of w x h cells starting at (x, y). */
    private void drawStack(DrawContext c, ItemStack st, int x, int y, int w, int h) {
        float scale = Math.max(1f, Math.min(w, h));
        int bw = w * CS, bh = h * CS;
        c.getMatrices().push();
        c.getMatrices().translate(x + (bw - 16 * scale) / 2f, y + (bh - 16 * scale) / 2f, 0);
        c.getMatrices().scale(scale, scale, 1f);
        c.drawItem(st, 0, 0);
        c.getMatrices().pop();
        if (st.getCount() > 1) {
            String n = "x" + st.getCount();
            c.getMatrices().push();
            c.getMatrices().translate(0, 0, 200);
            textShadow(c, n, x + bw - font().getWidth(n) - 2, y + bh - 10, WHITE);
            c.getMatrices().pop();
        }
        if (st.isDamageable() && st.getDamage() > 0) {
            float v = 1f - st.getDamage() / (float) st.getMaxDamage();
            bar(c, x + 2, y + bh - 3, bw - 4, 2, v, v > 0.3f ? GREEN : RED);
        }
    }

    // ------------------------------------------------------------------ drawing helpers
    private static void fabric(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 3, y, x + w - 3, y + h, color);
        c.fill(x, y + 3, x + w, y + h - 3, color);
        c.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
    }

    private static void stitch(DrawContext c, int x, int y, int w, int h) {
        for (int i = 0; i < w; i += 6) {
            c.fill(x + i, y, x + Math.min(w, i + 3), y + 1, STITCH);
            c.fill(x + i, y + h - 1, x + Math.min(w, i + 3), y + h, STITCH);
        }
        for (int i = 0; i < h; i += 6) {
            c.fill(x, y + i, x + 1, y + Math.min(h, i + 3), STITCH);
            c.fill(x + w - 1, y + i, x + w, y + Math.min(h, i + 3), STITCH);
        }
    }

    private static void pocketCell(DrawContext c, int x, int y, int w, int h, boolean hot) {
        c.fill(x, y, x + w, y + h, hot ? 0x60E3C679 : 0x50000000);
        int o = hot ? GLOW : 0xFF5E6448;
        c.fill(x, y, x + w, y + 1, o);
        c.fill(x, y + h - 1, x + w, y + h, o);
        c.fill(x, y, x + 1, y + h, o);
        c.fill(x + w - 1, y, x + w, y + h, o);
    }

    private void drawBig(DrawContext c, ItemStack st, int x, int y, int size) {
        c.getMatrices().push();
        c.getMatrices().translate(x + (size - 24) / 2f, y + (size - 24) / 2f, 0);
        c.getMatrices().scale(1.5f, 1.5f, 1f);
        c.drawItem(st, 0, 0);
        c.getMatrices().pop();
        if (st.getCount() > 1) {
            String n = "x" + st.getCount();
            textShadow(c, n, x + size - font().getWidth(n) - 2, y + size - 10, WHITE);
        }
    }

    // ------------------------------------------------------------------ render
    @Override
    public void render(DrawContext c, int rawX, int rawY, float delta) {
        double mx = rawX / (double) scale, my = rawY / (double) scale;
        rebuildOwners();
        long now = System.currentTimeMillis();
        boolean denied = now < denyUntil;
        ItemStack cursor = handler.getCursorStack();

        c.getMatrices().push();
        c.getMatrices().scale(scale, scale, 1f);

        // --- the rucksack itself
        fabric(c, px + PW / 2 - 34, py - 12, 68, 16, STRAP);                       // carry handle
        fabric(c, px + PW / 2 - 24, py - 8, 48, 8, 0x80000000);
        fabric(c, px, py, PW, PH, BAG);
        fabric(c, px, py, 12, PH, STRAP);                                          // shoulder straps
        fabric(c, px + PW - 12, py, 12, PH, STRAP);
        for (int yy = py + 6; yy < py + PH - 6; yy += 8) {
            c.fill(px + 6, yy, px + 7, yy + 4, STITCH);
            c.fill(px + PW - 7, yy, px + PW - 6, yy + 4, STITCH);
        }
        stitch(c, px + 15, py + 3, PW - 30, PH - 6);
        // top flap with the buckle
        fabric(c, px + 14, py + 6, PW - 28, 28, BAG2);
        stitch(c, px + 18, py + 9, PW - 36, 22);
        fabric(c, px + PW / 2 - 9, py + 26, 18, 14, METAL);
        c.fill(px + PW / 2 - 6, py + 29, px + PW / 2 + 6, py + 37, 0xFF3A3D30);
        text(c, "РЮКЗАК", px + 26, py + 15, WHITE);
        textRight(c, fit(player.getName().getString().toUpperCase(), 120), px + PW - 26, py + 15, 0xFFB8BC9C);

        // --- main compartment (grid)
        c.fill(px + 20, py + 44, px + PW - 20, py + 130, LINING);
        text(c, "ОСНОВНОЕ ОТДЕЛЕНИЕ  9×3", px + 26, py + 46, 0xFF8C9070);
        for (int r = 0; r < GridRules.ROWS; r++)
            for (int col = 0; col < GridRules.COLS; col++)
                pocketCell(c, gx + col * CS, gy + r * CS, CS, CS, false);

        int hc = cellCol(mx), hr = cellRow(my);
        Set<Integer> drawn = new HashSet<>();
        int hoverOwner = inGrid(hc, hr) ? owner[hr][hc] : -1;
        for (int r = 0; r < GridRules.ROWS; r++) {
            for (int col = 0; col < GridRules.COLS; col++) {
                int o = owner[r][col];
                if (o < 0 || !drawn.add(o)) continue;
                ItemStack st = slotById(GridRules.FIRST + o).getStack();
                int[] f = GridRules.footprint(st);
                int w = Math.min(f[0], GridRules.COLS - col), h = Math.min(f[1], GridRules.ROWS - r);
                int x = gx + col * CS, y = gy + r * CS;
                pocketCell(c, x, y, w * CS, h * CS, o == hoverOwner);
                drawStack(c, st, x, y, w, h);
            }
        }
        if (!cursor.isEmpty() && inGrid(hc, hr)) {
            int[] f = GridRules.footprint(cursor);
            boolean ok = canPlace(cursor, hc, hr);
            int col = ok ? GREEN : RED;
            for (int r = hr; r < hr + f[1]; r++)
                for (int cc = hc; cc < hc + f[0]; cc++)
                    if (inGrid(cc, r)) c.fill(gx + cc * CS + 1, gy + r * CS + 1, gx + (cc + 1) * CS - 1, gy + (r + 1) * CS - 1, alpha(col, 0.4f));
        }
        if (denied) c.fill(gx, gy, gx + GridRules.COLS * CS, gy + GridRules.ROWS * CS, alpha(RED, 0.15f));

        // --- front pocket: hands, head, numbers
        fabric(c, px + 18, py + 136, PW - 36, 58, BAG2);
        stitch(c, px + 21, py + 139, PW - 42, 52);
        text(c, "РУКИ", px + 26, py + 142, 0xFFB8BC9C);
        text(c, "ГОЛОВА", headX(), py + 142, 0xFFB8BC9C);
        int selected = player.getInventory().selectedSlot;
        for (int i = 0; i < HANDS; i++) {
            Slot hs = slotById(HAND0_ID + i);
            pocketCell(c, handX(i), handY(), HS, HS, handAt(mx, my) == i || i == selected);
            if (!hs.getStack().isEmpty()) drawBig(c, hs.getStack(), handX(i), handY(), HS);
            text(c, Integer.toString(i + 1), handX(i) + 3, handY() + 2, i == selected ? GLOW : 0xFF6E7458);
        }
        Slot head = slotById(HEAD_ID);
        boolean overHead = over(mx, my, headX(), headY(), HS, HS);
        pocketCell(c, headX(), headY(), HS, HS, overHead);
        if (!head.getStack().isEmpty()) drawBig(c, head.getStack(), headX(), headY(), HS);

        // --- data (right side of the pocket)
        int rx = px + 224, rw = PW - 26 - 224;
        text(c, "ГРУЗ", rx, py + 144, 0xFF8C9070);
        textRight(c, fit(money(carriedValue()), rw - 40), rx + rw, py + 144, GREEN);
        text(c, "ОБРАЗЦЫ", rx, py + 156, 0xFF8C9070);
        textRight(c, Integer.toString(carriedCount()), rx + rw, py + 156, WHITE);
        text(c, "БАЛАНС", rx, py + 168, 0xFF8C9070);
        textRight(c, fit(money(HudData.money), rw - 46), rx + rw, py + 168, GLOW);
        if (HudData.active() && HudData.quota > 0) {
            int total = HudData.cargo + HudData.carried;
            float q = Math.min(1f, total / (float) HudData.quota);
            text(c, "КВОТА", rx, py + 180, 0xFF8C9070);
            bar(c, rx + 44, py + 182, rw - 74, 4, q, q >= 1f ? GREEN : GLOW);
            textRight(c, (int) (q * 100) + "%", rx + rw, py + 180, q >= 1f ? GREEN : GLOW);
        }

        // --- description strip
        ItemStack info = ItemStack.EMPTY;
        int hh = handAt(mx, my);
        if (hoverOwner >= 0) info = slotById(GridRules.FIRST + hoverOwner).getStack();
        else if (hh >= 0) info = slotById(HAND0_ID + hh).getStack();
        else if (overHead) info = head.getStack();
        int by = py + 200, bw = PW - 52;
        c.fill(px + 20, by, px + PW - 20, by + 32, LINING);
        if (!info.isEmpty()) {
            int[] f = GridRules.footprint(info);
            String size = "РАЗМЕР " + f[0] + "×" + f[1];
            textShadow(c, fit(info.getName().getString(), bw - font().getWidth(size) - 10), px + 26, by + 3, WHITE);
            textRight(c, size, px + PW - 26, by + 3, GLOW);
            String[] d = ItemInfo.description(info);
            if (d != null) for (int i = 0; i < Math.min(2, d.length); i++) text(c, fit(d[i], bw), px + 26, by + 13 + i * 9, 0xFFA0A488);
        } else {
            text(c, fit("[ЛКМ] ВЗЯТЬ/ПОЛОЖИТЬ   [SHIFT] В РУКУ   [1-3] В СЛОТ   [Q] ВЫБРОСИТЬ", bw), px + 26, by + 12, 0xFF8C9070);
        }

        // --- carried stack follows the cursor
        if (!cursor.isEmpty()) {
            int[] f = GridRules.footprint(cursor);
            c.getMatrices().push();
            c.getMatrices().translate(0, 0, 300);
            int cx = (int) mx, cy = (int) my;
            c.fill(cx - 2, cy - 2, cx + f[0] * CS - 2, cy + f[1] * CS - 2, 0x40E3C679);
            drawStack(c, cursor, cx - 2, cy - 2, f[0], f[1]);
            c.getMatrices().pop();
        }
        c.getMatrices().pop();
    }

    // ------------------------------------------------------------------ placement logic
    /** Can the carried stack be put with its top-left corner on (col,row)? */
    private boolean canPlace(ItemStack carried, int col, int row) {
        int[] f = GridRules.footprint(carried);
        if (!GridRules.fits(new boolean[GridRules.ROWS][GridRules.COLS], col, row, f[0], f[1])) return false;
        Set<Integer> owners = new HashSet<>();
        for (int r = row; r < row + f[1]; r++)
            for (int c = col; c < col + f[0]; c++)
                if (owner[r][c] >= 0) owners.add(owner[r][c]);
        if (owners.isEmpty()) return true;
        if (owners.size() > 1) return false;
        int o = owners.iterator().next();
        ItemStack there = slotById(GridRules.FIRST + o).getStack();
        int anchorCol = o % GridRules.COLS, anchorRow = o / GridRules.COLS;
        if (ItemStack.canCombine(there, carried)) return anchorCol == col && anchorRow == row;
        int[] g = GridRules.footprint(there);
        return anchorCol == col && anchorRow == row && g[0] == f[0] && g[1] == f[1];
    }

    private void click(Slot slot, int button, SlotActionType type) {
        onMouseClick(slot, slot.id, button, type);
    }

    @Override
    public boolean mouseClicked(double rawX, double rawY, int button) {
        if (client == null || client.interactionManager == null) return false;
        double mx = rawX / scale, my = rawY / scale;
        rebuildOwners();
        ItemStack cursor = handler.getCursorStack();
        boolean shift = hasShiftDown();

        int col = cellCol(mx), row = cellRow(my);
        if (inGrid(col, row)) {
            int o = owner[row][col];
            if (cursor.isEmpty()) {
                if (o < 0) return true;
                Slot s = slotById(GridRules.FIRST + o);
                if (shift) {
                    // equip: first empty hand slot, otherwise swap with the selected one
                    int target = player.getInventory().selectedSlot;
                    for (int i = 0; i < HANDS; i++) if (slotById(HAND0_ID + i).getStack().isEmpty()) { target = i; break; }
                    click(s, target, SlotActionType.SWAP);
                } else {
                    click(s, button, SlotActionType.PICKUP);
                }
            } else {
                if (!canPlace(cursor, col, row)) { deny(); return true; }
                click(slotById(GridRules.FIRST + row * GridRules.COLS + col), button, SlotActionType.PICKUP);
            }
            return true;
        }
        int hand = handAt(mx, my);
        if (hand >= 0) { click(slotById(HAND0_ID + hand), button, SlotActionType.PICKUP); return true; }
        if (over(mx, my, headX(), headY(), HS, HS)) { click(slotById(HEAD_ID), button, SlotActionType.PICKUP); return true; }
        if (!cursor.isEmpty() && !inPanel(mx, my)) {
            onMouseClick(null, ScreenHandler.EMPTY_SPACE_SLOT_INDEX, button, SlotActionType.PICKUP);
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) { return false; }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) { return false; }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (client == null) return false;
        if (keyCode == 256 || client.options.inventoryKey.matchesKey(keyCode, scanCode)) { close(); return true; }
        rebuildOwners();
        for (int i = HANDS; i < 9; i++) if (client.options.hotbarKeys[i].matchesKey(keyCode, scanCode)) return true;
        double mx = client.mouse.getX() * width / client.getWindow().getWidth() / scale;
        double my = client.mouse.getY() * height / client.getWindow().getHeight() / scale;
        int col = cellCol(mx), row = cellRow(my);
        Slot target = null;
        if (inGrid(col, row) && owner[row][col] >= 0) target = slotById(GridRules.FIRST + owner[row][col]);
        else if (handAt(mx, my) >= 0) target = slotById(HAND0_ID + handAt(mx, my));
        if (target == null) return true;
        for (int i = 0; i < HANDS; i++) {
            if (client.options.hotbarKeys[i].matchesKey(keyCode, scanCode)) {
                if (target.id != HAND0_ID + i) click(target, i, SlotActionType.SWAP);
                return true;
            }
        }
        if (client.options.dropKey.matchesKey(keyCode, scanCode)) click(target, hasControlDown() ? 1 : 0, SlotActionType.THROW);
        return true;
    }
}
