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
 * Holographic grid inventory (Dead Space style, first person): a translucent panel floats over the live world.
 * The game is NOT paused and the world is NOT dimmed. The backpack is a 9x3 grid where items occupy several cells
 * (see {@link GridRules}); on the left sit the head slot and the single hand slot.
 */
public class TacticalInventoryScreen extends HandledScreen<PlayerScreenHandler> {
    private static final int CS = 20;               // cell size
    private static final int PW = 372, PH = 196;    // panel size
    private static final int HEAD_ID = 5, HAND_ID = 36;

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
        px = (width - PW) / 2;
        py = (height - PH) / 2;
        gx = px + 70;
        gy = py + 36;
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

    private int headX() { return px + 14; }
    private int headY() { return py + 36; }
    private int handX() { return px + 12; }
    private int handY() { return py + 96; }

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

    // ------------------------------------------------------------------ render
    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        rebuildOwners();
        long now = System.currentTimeMillis();
        boolean denied = now < denyUntil;
        ItemStack cursor = handler.getCursorStack();

        panel(c, px, py, PW, PH, AMBER);
        text(c, "РЮКЗАК СОТРУДНИКА", px + 12, py + 8, WHITE);
        textRight(c, "СЕКТОР-0  //  " + player.getName().getString().toUpperCase(), px + PW - 12, py + 8, AMBER_DIM);
        c.fill(px + 10, py + 20, px + PW - 10, py + 21, alpha(AMBER, 0.35f));

        // --- left column: head + the single hand slot
        header(c, "ГОЛОВА", px + 12, py + 24, 52, AMBER_DIM);
        Slot head = slotById(HEAD_ID);
        cell(c, headX(), headY(), 24, 24, AMBER, over(mx, my, headX(), headY(), 24, 24));
        if (!head.getStack().isEmpty()) c.drawItem(head.getStack(), headX() + 4, headY() + 4);
        header(c, "РУКА", px + 12, py + 76, 52, AMBER_DIM);
        Slot hand = slotById(HAND_ID);
        boolean overHand = over(mx, my, handX(), handY(), 32, 32);
        cell(c, handX(), handY(), 32, 32, AMBER, overHand || !hand.getStack().isEmpty());
        if (!hand.getStack().isEmpty()) {
            float s = 1.5f;
            c.getMatrices().push();
            c.getMatrices().translate(handX() + 4, handY() + 4, 0);
            c.getMatrices().scale(s, s, 1f);
            c.drawItem(hand.getStack(), 0, 0);
            c.getMatrices().pop();
            if (hand.getStack().getCount() > 1) textShadow(c, "x" + hand.getStack().getCount(), handX() + 18, handY() + 22, WHITE);
        }
        text(c, "ЕДИНСТВЕННЫЙ", px + 8, py + 134, 0xFF4C7A82);
        text(c, "СЛОТ РУКИ", px + 8, py + 144, 0xFF4C7A82);

        // --- grid
        header(c, "ОТСЕК ХРАНЕНИЯ  9×3", gx, py + 24, GridRules.COLS * CS, AMBER_DIM);
        for (int r = 0; r < GridRules.ROWS; r++)
            for (int col = 0; col < GridRules.COLS; col++)
                cell(c, gx + col * CS, gy + r * CS, CS, CS, AMBER_DIM, false);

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
                cell(c, x, y, w * CS, h * CS, AMBER, o == hoverOwner);
                drawStack(c, st, x, y, w, h);
            }
        }

        // --- ghost footprint of the carried stack
        if (!cursor.isEmpty() && inGrid(hc, hr)) {
            int[] f = GridRules.footprint(cursor);
            boolean ok = canPlace(cursor, hc, hr);
            int col = ok ? GREEN : RED;
            for (int r = hr; r < hr + f[1]; r++)
                for (int cc = hc; cc < hc + f[0]; cc++)
                    if (inGrid(cc, r)) c.fill(gx + cc * CS + 1, gy + r * CS + 1, gx + (cc + 1) * CS - 1, gy + (r + 1) * CS - 1, alpha(col, 0.35f));
        }
        if (denied) c.fill(gx, gy, gx + GridRules.COLS * CS, gy + GridRules.ROWS * CS, alpha(RED, 0.12f));

        // --- right: data panel
        int rx = gx + GridRules.COLS * CS + 14;
        int rw = px + PW - 12 - rx;
        header(c, "ДАННЫЕ", rx, py + 24, rw, AMBER_DIM);
        text(c, "ГРУЗ", rx, py + 38, GREY);
        textRight(c, money(carriedValue()), rx + rw, py + 38, GREEN);
        text(c, "ОБРАЗЦЫ", rx, py + 50, GREY);
        textRight(c, Integer.toString(carriedCount()), rx + rw, py + 50, WHITE);
        if (HudData.active() && HudData.quota > 0) {
            int total = HudData.cargo + HudData.carried;
            float q = Math.min(1f, total / (float) HudData.quota);
            text(c, "КВОТА", rx, py + 66, GREY);
            bar(c, rx, py + 78, rw, 4, q, q >= 1f ? GREEN : AMBER);
            textRight(c, (int) (q * 100) + "%", rx + rw, py + 66, q >= 1f ? GREEN : AMBER);
        }
        text(c, "БАЛАНС", rx, py + 94, GREY);
        textRight(c, money(HudData.money), rx + rw, py + 94, WARN);
        text(c, "[ЛКМ] ВЗЯТЬ/ПОЛОЖИТЬ", rx, py + 124, 0xFF4C7A82);
        text(c, "[SHIFT] В РУКУ", rx, py + 134, 0xFF4C7A82);
        text(c, "[1] ОБМЕН С РУКОЙ", rx, py + 144, 0xFF4C7A82);
        text(c, "[Q] ВЫБРОСИТЬ", rx, py + 154, 0xFF4C7A82);

        // --- description bar
        ItemStack info = ItemStack.EMPTY;
        if (hoverOwner >= 0) info = slotById(GridRules.FIRST + hoverOwner).getStack();
        else if (over(mx, my, handX(), handY(), 32, 32)) info = hand.getStack();
        else if (over(mx, my, headX(), headY(), 24, 24)) info = head.getStack();
        int by = py + PH - 40;
        c.fill(px + 10, by - 2, px + PW - 10, by - 1, alpha(AMBER, 0.35f));
        if (!info.isEmpty()) {
            int[] f = GridRules.footprint(info);
            textShadow(c, info.getName().getString(), px + 12, by + 3, WHITE);
            textRight(c, "РАЗМЕР " + f[0] + "×" + f[1], px + PW - 12, by + 3, AMBER);
            String[] d = ItemInfo.description(info);
            if (d != null) for (int i = 0; i < Math.min(2, d.length); i++) text(c, d[i], px + 12, by + 14 + i * 10, GREY);
        } else {
            text(c, "НАВЕДИТЕ КУРСОР НА ПРЕДМЕТ", px + 12, by + 3, 0xFF4C7A82);
        }

        // --- carried stack follows the cursor
        if (!cursor.isEmpty()) {
            int[] f = GridRules.footprint(cursor);
            c.getMatrices().push();
            c.getMatrices().translate(0, 0, 300);
            c.fill(mx - 2, my - 2, mx + f[0] * CS - 2, my + f[1] * CS - 2, alpha(AMBER, 0.15f));
            drawStack(c, cursor, mx - 2, my - 2, f[0], f[1]);
            c.getMatrices().pop();
        }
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
    public boolean mouseClicked(double mx, double my, int button) {
        if (client == null || client.interactionManager == null) return false;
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
                    // equip: swap with the hand slot
                    click(s, 0, SlotActionType.SWAP);
                } else {
                    click(s, button, SlotActionType.PICKUP);
                }
            } else {
                if (!canPlace(cursor, col, row)) { deny(); return true; }
                click(slotById(GridRules.FIRST + row * GridRules.COLS + col), button, SlotActionType.PICKUP);
            }
            return true;
        }
        if (over(mx, my, handX(), handY(), 32, 32)) { click(slotById(HAND_ID), button, SlotActionType.PICKUP); return true; }
        if (over(mx, my, headX(), headY(), 24, 24)) { click(slotById(HEAD_ID), button, SlotActionType.PICKUP); return true; }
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
        // Only hotbar key 1 is meaningful (there is a single hand slot). Keys 2..9 are swallowed.
        for (int i = 1; i < 9; i++) if (client.options.hotbarKeys[i].matchesKey(keyCode, scanCode)) return true;
        double mx = client.mouse.getX() * width / client.getWindow().getWidth();
        double my = client.mouse.getY() * height / client.getWindow().getHeight();
        int col = cellCol(mx), row = cellRow(my);
        Slot target = null;
        if (inGrid(col, row) && owner[row][col] >= 0) target = slotById(GridRules.FIRST + owner[row][col]);
        else if (over(mx, my, handX(), handY(), 32, 32)) target = slotById(HAND_ID);
        if (target == null) return true;
        if (client.options.hotbarKeys[0].matchesKey(keyCode, scanCode) && target.id != HAND_ID) {
            click(target, 0, SlotActionType.SWAP);
        } else if (client.options.dropKey.matchesKey(keyCode, scanCode)) {
            click(target, hasControlDown() ? 1 : 0, SlotActionType.THROW);
        }
        return true;
    }
}
