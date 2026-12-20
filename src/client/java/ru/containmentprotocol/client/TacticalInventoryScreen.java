package ru.containmentprotocol.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import ru.containmentprotocol.client.hud.HudData;
import ru.containmentprotocol.economy.SampleRegistry;
import ru.containmentprotocol.inventory.GridRules;
import ru.containmentprotocol.item.ModItems;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static ru.containmentprotocol.client.hud.Ui.*;

/**
 * 3D backpack inventory. The opened EIDOS bag is drawn in real perspective (own projection: a tilted floor plane,
 * walls, rim with zipper teeth); items lie on the floor of the bag as their real 3D item models, the cursor is
 * mapped back onto the floor plane. Grid: 9x3 cells; front pocket strip: three hand slots + head slot.
 * Everything is backed by the real player inventory (see {@link GridRules}). The world is not paused or dimmed.
 */
public class TacticalInventoryScreen extends HandledScreen<PlayerScreenHandler> {
    private static final int HEAD_ID = 5, HAND0_ID = 36, HANDS = 3;
    // plane layout (cell units): grid u 0..9, v 0..3 ; pocket strip v 3.55..5.05
    private static final float UC = 4.5f, VC = 2.45f;
    private static final float HAND_V = 3.55f, HAND_S = 1.5f, HAND_GAP = 0.35f, HAND_U0 = 0.15f;
    private static final float HEAD_U = HAND_U0 + 3 * (HAND_S + HAND_GAP) + 0.35f;
    private static final float ALPHA = (float) Math.toRadians(42);
    private static final float D = 10f;

    private final PlayerEntity player;
    private final int[][] owner = new int[GridRules.ROWS][GridRules.COLS];
    private float cx, cy, K, F;               // projection centre and scale
    private int panelX, panelW;
    private long openedAt, denyUntil;

    public TacticalInventoryScreen(PlayerEntity player) {
        super(player.playerScreenHandler, player.getInventory(), Text.literal("РЮКЗАК"));
        this.player = player;
    }

    @Override
    protected void init() {
        super.init();
        titleX = 10000;
        playerInventoryTitleX = 10000;
        panelW = Math.max(150, Math.min(210, (int) (width * 0.30f)));
        panelX = width - panelW - 10;
        float zoneW = panelX - 10;
        K = Math.max(14f, Math.min(zoneW / 12.2f, height / 8.6f));
        cx = zoneW / 2f + 2f;
        cy = height * 0.60f;
        F = K * D;
        openedAt = System.currentTimeMillis();
    }

    @Override public boolean shouldPause() { return false; }
    @Override protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) { }
    @Override protected void drawForeground(DrawContext context, int mouseX, int mouseY) { }

    // ------------------------------------------------------------------ projection
    private float k() {
        float a = MathHelper.clamp((System.currentTimeMillis() - openedAt) / 220f, 0f, 1f);
        return 0.9f + 0.1f * (a * a * (3f - 2f * a));
    }

    /** plane (u, v, height above the floor) -> screen (x, y, scale in px per cell). */
    private float[] pr(float u, float v, float h) {
        float x = u - UC, y = VC - v;
        float py = y * MathHelper.cos(ALPHA) + h * MathHelper.sin(ALPHA);
        float pz = y * MathHelper.sin(ALPHA) - h * MathHelper.cos(ALPHA);
        float depth = D + pz;
        float f = F * k();
        return new float[]{cx + f * x / depth, cy - f * py / depth, f / depth};
    }

    /** screen -> plane (u, v) on the floor. */
    private float[] unproject(double sx, double sy) {
        float f = F * k();
        float yp = cy - (float) sy;
        float den = f * MathHelper.cos(ALPHA) - yp * MathHelper.sin(ALPHA);
        if (den <= 0.001f) return new float[]{-99, -99};
        float y = yp * D / den;
        float x = ((float) sx - cx) * (D + y * MathHelper.sin(ALPHA)) / f;
        return new float[]{x + UC, VC - y};
    }

    // ------------------------------------------------------------------ geometry of the interactive areas
    private int cellCol(double[] uv) { return (int) Math.floor(uv[0]); }
    private int cellRow(double[] uv) { return (int) Math.floor(uv[1]); }
    private boolean inGrid(int col, int row) { return col >= 0 && row >= 0 && col < GridRules.COLS && row < GridRules.ROWS; }
    private float handU(int i) { return HAND_U0 + i * (HAND_S + HAND_GAP); }

    private int handAt(float u, float v) {
        for (int i = 0; i < HANDS; i++) if (u >= handU(i) && u < handU(i) + HAND_S && v >= HAND_V && v < HAND_V + HAND_S) return i;
        return -1;
    }

    private boolean overHead(float u, float v) { return u >= HEAD_U && u < HEAD_U + HAND_S && v >= HAND_V && v < HAND_V + HAND_S; }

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
        int ac = o % GridRules.COLS, ar = o / GridRules.COLS;
        if (ItemStack.canCombine(there, carried)) return ac == col && ar == row;
        int[] g = GridRules.footprint(there);
        return ac == col && ar == row && g[0] == f[0] && g[1] == f[1];
    }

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

    // ------------------------------------------------------------------ polygon batch
    private BufferBuilder bb;
    private Matrix4f mat;

    private void begin(DrawContext c) {
        mat = c.getMatrices().peek().getPositionMatrix();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        bb = Tessellator.getInstance().getBuffer();
        bb.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
    }

    private void end() {
        Tessellator.getInstance().draw();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private void vtx(float[] p, int argb) {
        bb.vertex(mat, p[0], p[1], 0f).color((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, (argb >>> 24) & 255).next();
    }

    private void quad(float[] a, float[] b, float[] c, float[] d, int col) { quad(a, b, c, d, col, col, col, col); }

    private void quad(float[] a, float[] b, float[] c, float[] d, int ca, int cb, int cc, int cd) {
        vtx(a, ca); vtx(b, cb); vtx(c, cc); vtx(d, cd);
    }

    /** Rectangle on the floor plane (optionally lifted). */
    private void planeRect(float u0, float v0, float u1, float v1, float h, int col) {
        quad(pr(u0, v0, h), pr(u1, v0, h), pr(u1, v1, h), pr(u0, v1, h), col);
    }

    /** Rectangle outline on the floor plane. */
    private void planeFrame(float u0, float v0, float u1, float v1, float h, float w, int col) {
        planeRect(u0, v0, u1, v0 + w, h, col);
        planeRect(u0, v1 - w, u1, v1, h, col);
        planeRect(u0, v0 + w, u0 + w, v1 - w, h, col);
        planeRect(u1 - w, v0 + w, u1, v1 - w, h, col);
    }

    // ------------------------------------------------------------------ render
    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        rebuildOwners();
        long now = System.currentTimeMillis();
        boolean denied = now < denyUntil;
        ItemStack cursor = handler.getCursorStack();
        float[] uvf = unproject(mx, my);
        double[] uv = {uvf[0], uvf[1]};
        int hc = cellCol(uv), hr = cellRow(uv);
        int hoverHand = handAt(uvf[0], uvf[1]);
        boolean hoverHead = overHead(uvf[0], uvf[1]);
        int hoverOwner = inGrid(hc, hr) ? owner[hr][hc] : -1;
        float fade = MathHelper.clamp((now - openedAt) / 220f, 0f, 1f);
        int A = (int) (fade * 255) << 24;

        final int LINING = 0x10161B, LINING_L = 0x20282F, FABRIC = 0x2E343B, FABRIC_L = 0x434B54;

        // ---- bag body: far wall, side walls, floor, near rim -------------------------------------------------
        float WL = -0.55f, WR = 9.55f, VF = -0.7f, VN = 5.45f, HW = 2.5f;
        begin(c);
        // far wall (gradient: lighter at the top)
        quad(pr(WL, VF, 0), pr(WR, VF, 0), pr(WR, VF, HW), pr(WL, VF, HW), A | LINING, A | LINING, A | LINING_L, A | LINING_L);
        // side walls
        quad(pr(WL, VF, 0), pr(WL, VN, 0), pr(WL, VN, HW * 0.55f), pr(WL, VF, HW), A | LINING, A | LINING, A | LINING_L, A | LINING_L);
        quad(pr(WR, VF, 0), pr(WR, VN, 0), pr(WR, VN, HW * 0.55f), pr(WR, VF, HW), A | LINING, A | LINING, A | LINING_L, A | LINING_L);
        // floor
        quad(pr(WL, VF, 0), pr(WR, VF, 0), pr(WR, VN, 0), pr(WL, VN, 0), A | 0x0C1014, A | 0x0C1014, A | 0x161C21, A | 0x161C21);
        // pockets sewn onto the far wall (graphite flaps with cyan stitching)
        for (int i = 0; i < 4; i++) {
            float u0 = 0.3f + i * 2.4f, u1 = u0 + 2.1f;
            quad(pr(u0, VF, 0.15f), pr(u1, VF, 0.15f), pr(u1, VF, 1.15f), pr(u0, VF, 1.15f), A | FABRIC);
            quad(pr(u0, VF, 1.0f), pr(u1, VF, 1.0f), pr(u1, VF, 1.15f), pr(u0, VF, 1.15f), A | FABRIC_L);
            quad(pr(u0, VF, 0.15f), pr(u1, VF, 0.15f), pr(u1, VF, 0.19f), pr(u0, VF, 0.19f), ((int) (fade * 170) << 24) | 0x2C7E8A);
        }
        // rim of the walls (fabric band) and zipper teeth along the far edge
        quad(pr(WL, VF, HW), pr(WR, VF, HW), pr(WR, VF, HW + 0.28f), pr(WL, VF, HW + 0.28f), A | FABRIC_L);
        quad(pr(WL, VF, HW), pr(WL, VN, HW * 0.55f), pr(WL, VN, HW * 0.55f + 0.28f), pr(WL, VF, HW + 0.28f), A | FABRIC_L);
        quad(pr(WR, VF, HW), pr(WR, VN, HW * 0.55f), pr(WR, VN, HW * 0.55f + 0.28f), pr(WR, VF, HW + 0.28f), A | FABRIC_L);
        int teeth = ((int) (fade * 200) << 24) | 0x5FD6E2;
        for (float u = WL + 0.2f; u < WR - 0.1f; u += 0.34f)
            quad(pr(u, VF, HW + 0.05f), pr(u + 0.14f, VF, HW + 0.05f), pr(u + 0.14f, VF, HW + 0.26f), pr(u, VF, HW + 0.26f), teeth);
        // near rim: the outside of the bag's front wall
        quad(pr(WL - 0.1f, VN, 0), pr(WR + 0.1f, VN, 0), pr(WR + 0.1f, VN + 0.55f, -0.0f), pr(WL - 0.1f, VN + 0.55f, 0), A | FABRIC);
        quad(pr(WL - 0.1f, VN, 0), pr(WR + 0.1f, VN, 0), pr(WR + 0.1f, VN, 0.5f), pr(WL - 0.1f, VN, 0.5f), A | FABRIC_L);
        // cell grid
        for (int r = 0; r < GridRules.ROWS; r++) {
            for (int col = 0; col < GridRules.COLS; col++) {
                boolean hot = col == hc && r == hr;
                planeRect(col + 0.04f, r + 0.04f, col + 0.96f, r + 0.96f, 0.01f, ((int) (fade * (hot ? 70 : 34)) << 24) | 0x5FD6E2);
                planeFrame(col + 0.04f, r + 0.04f, col + 0.96f, r + 0.96f, 0.012f, 0.035f, ((int) (fade * (hot ? 255 : 110)) << 24) | 0x5FD6E2);
            }
        }
        // pocket strip (hands + head)
        for (int i = 0; i < HANDS; i++) {
            boolean hot = hoverHand == i || i == player.getInventory().selectedSlot;
            float u = handU(i);
            planeRect(u, HAND_V, u + HAND_S, HAND_V + HAND_S, 0.01f, ((int) (fade * (hot ? 70 : 30)) << 24) | 0x5FD6E2);
            planeFrame(u, HAND_V, u + HAND_S, HAND_V + HAND_S, 0.012f, 0.045f, ((int) (fade * (hot ? 255 : 120)) << 24) | 0x5FD6E2);
        }
        planeRect(HEAD_U, HAND_V, HEAD_U + HAND_S, HAND_V + HAND_S, 0.01f, ((int) (fade * (hoverHead ? 70 : 30)) << 24) | 0x5FD6E2);
        planeFrame(HEAD_U, HAND_V, HEAD_U + HAND_S, HAND_V + HAND_S, 0.012f, 0.045f, ((int) (fade * (hoverHead ? 255 : 120)) << 24) | 0x5FD6E2);
        // ghost of the carried stack
        if (!cursor.isEmpty() && inGrid(hc, hr)) {
            int[] f = GridRules.footprint(cursor);
            boolean ok = canPlace(cursor, hc, hr);
            int gc = ((ok ? 0x6BE39A : 0xFF4A4A)) | (0x66 << 24);
            for (int r = hr; r < hr + f[1]; r++)
                for (int col = hc; col < hc + f[0]; col++)
                    if (inGrid(col, r)) planeRect(col + 0.06f, r + 0.06f, col + 0.94f, r + 0.94f, 0.02f, gc);
        }
        if (denied) planeRect(0, 0, GridRules.COLS, GridRules.ROWS, 0.02f, 0x22FF4A4A);
        // item shadows
        Set<Integer> shadow = new HashSet<>();
        for (int r = 0; r < GridRules.ROWS; r++)
            for (int col = 0; col < GridRules.COLS; col++) {
                int o = owner[r][col];
                if (o < 0 || !shadow.add(o)) continue;
                ItemStack st = slotById(GridRules.FIRST + o).getStack();
                int[] f = GridRules.footprint(st);
                planeRect(col + 0.14f, r + 0.2f, col + Math.min(f[0], GridRules.COLS - col) - 0.02f, r + Math.min(f[1], GridRules.ROWS - r) - 0.0f, 0.015f, 0x55000000);
            }
        end();

        // flat labels on the bag
        float[] lp = pr(UC, VF, HW * 0.62f);
        float ls = lp[2] / K * 0.9f;
        String logo = "EIDOS";
        c.getMatrices().push();
        c.getMatrices().translate(lp[0], lp[1], 0);
        c.getMatrices().scale(ls * 1.4f, ls * 1.4f, 1f);
        c.drawText(font(), logo, -font().getWidth(logo) / 2, -4, alpha(GREY, fade * 0.8f), false);
        c.getMatrices().pop();
        float[] hl = pr(handU(0), HAND_V - 0.28f, 0f);
        textScaled(c, "РУКИ  1 · 2 · 3", (int) hl[0], (int) hl[1], Math.max(0.7f, hl[2] / K * 0.8f), alpha(GREY, fade));
        float[] hd = pr(HEAD_U, HAND_V - 0.28f, 0f);
        textScaled(c, "ГОЛОВА", (int) hd[0], (int) hd[1], Math.max(0.7f, hd[2] / K * 0.8f), alpha(GREY, fade));
        float[] gl = pr(0, -0.28f, 0f);
        textScaled(c, "ОСНОВНОЕ ОТДЕЛЕНИЕ  9×3", (int) gl[0], (int) gl[1], Math.max(0.7f, gl[2] / K * 0.8f), alpha(GREY, fade));

        // ---- items (real 3D item models lying on the floor) ----------------------------------------------------
        Set<Integer> drawn = new HashSet<>();
        for (int r = 0; r < GridRules.ROWS; r++) {
            for (int col = 0; col < GridRules.COLS; col++) {
                int o = owner[r][col];
                if (o < 0 || !drawn.add(o)) continue;
                ItemStack st = slotById(GridRules.FIRST + o).getStack();
                int[] f = GridRules.footprint(st);
                drawFlat(c, st, col, r, Math.min(f[0], GridRules.COLS - col), Math.min(f[1], GridRules.ROWS - r), o == hoverOwner ? 0.32f : 0.14f);
            }
        }
        for (int i = 0; i < HANDS; i++) {
            ItemStack st = slotById(HAND0_ID + i).getStack();
            if (!st.isEmpty()) drawFlat(c, st, handU(i), HAND_V, HAND_S, HAND_S, hoverHand == i ? 0.3f : 0.14f);
        }
        ItemStack headStack = slotById(HEAD_ID).getStack();
        if (!headStack.isEmpty()) drawFlat(c, headStack, HEAD_U, HAND_V, HAND_S, HAND_S, hoverHead ? 0.3f : 0.14f);

        // ---- info panel ---------------------------------------------------------------------------------------
        drawPanel(c, hoverOwner, hoverHand, hoverHead);

        // ---- carried stack follows the cursor -----------------------------------------------------------------
        if (!cursor.isEmpty()) {
            int[] f = GridRules.footprint(cursor);
            float s = K * k();
            c.getMatrices().push();
            c.getMatrices().translate(0, 0, 400);
            iconAt(c, cursor, mx, my, s * (Math.min(f[0], f[1]) * 0.55f + Math.max(f[0], f[1]) * 0.40f), GridRules.rotated(cursor), 1f);
            c.getMatrices().pop();
        }
    }

    /** Draws a stack lying on the floor plane over the footprint u0,v0,w,h (cells). */
    private void drawFlat(DrawContext c, ItemStack st, float u0, float v0, float w, float h, float lift) {
        float[] p = pr(u0 + w / 2f, v0 + h / 2f, lift);
        float cell = p[2];
        float size = cell * (Math.min(w, h) * 0.55f + Math.max(w, h) * 0.40f);
        iconAt(c, st, p[0], p[1], size, GridRules.rotated(st), MathHelper.cos(ALPHA * 0.55f));
        if (st.getCount() > 1) {
            String n = "x" + st.getCount();
            float[] br = pr(u0 + w - 0.08f, v0 + h - 0.1f, lift);
            c.getMatrices().push();
            c.getMatrices().translate(0, 0, 300);
            textShadow(c, n, (int) br[0] - font().getWidth(n), (int) br[1] - 8, WHITE);
            c.getMatrices().pop();
        }
        if (st.isDamageable() && st.getDamage() > 0) {
            float v = 1f - st.getDamage() / (float) st.getMaxDamage();
            float[] a = pr(u0 + 0.1f, v0 + h - 0.08f, lift), b = pr(u0 + w - 0.1f, v0 + h - 0.08f, lift);
            c.getMatrices().push();
            c.getMatrices().translate(0, 0, 300);
            bar(c, (int) a[0], (int) a[1], Math.max(4, (int) (b[0] - a[0])), 2, v, v > 0.3f ? GREEN : RED);
            c.getMatrices().pop();
        }
    }

    private void iconAt(DrawContext c, ItemStack st, float sx, float sy, float size, boolean rotated, float squash) {
        c.getMatrices().push();
        c.getMatrices().translate(sx, sy, 0);
        float s = size / 16f;
        c.getMatrices().scale(s, s * squash, s);
        if (rotated) c.getMatrices().multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(90f));
        c.getMatrices().translate(-8, -8, 0);
        c.drawItem(st, 0, 0);
        c.getMatrices().pop();
    }

    // ------------------------------------------------------------------ info panel (HUD language)
    private static List<String> wrap(String text, int maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (font().getWidth(test) > maxW && line.length() > 0) { out.add(line.toString()); line = new StringBuilder(word); }
            else line = new StringBuilder(test);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    private void drawPanel(DrawContext c, int hoverOwner, int hoverHand, boolean hoverHead) {
        int x = panelX, w = panelW, y = 10, h = height - 20;
        panel(c, x, y, w, h, AMBER);
        header(c, "ИНВЕНТАРЬ", x + 10, y + 8, w - 20, AMBER);
        int ty = y + 24;
        text(c, "ГРУЗ", x + 10, ty, GREY);
        textRight(c, fit(money(carriedValue()), w - 70), x + w - 10, ty, GREEN);
        text(c, "ОБРАЗЦЫ", x + 10, ty + 12, GREY);
        textRight(c, Integer.toString(carriedCount()), x + w - 10, ty + 12, WHITE);
        text(c, "БАЛАНС", x + 10, ty + 24, GREY);
        textRight(c, fit(money(HudData.money), w - 70), x + w - 10, ty + 24, WARN);
        ty += 38;
        if (HudData.active() && HudData.quota > 0) {
            int total = HudData.cargo + HudData.carried;
            float q = Math.min(1f, total / (float) HudData.quota);
            text(c, "КВОТА", x + 10, ty, GREY);
            textRight(c, (int) (q * 100) + "%", x + w - 10, ty, q >= 1f ? GREEN : AMBER);
            bar(c, x + 10, ty + 11, w - 20, 4, q, q >= 1f ? GREEN : AMBER);
            ty += 24;
        }
        c.fill(x + 10, ty, x + w - 10, ty + 1, alpha(AMBER, 0.35f));
        ty += 8;

        ItemStack info = ItemStack.EMPTY;
        if (hoverOwner >= 0) info = slotById(GridRules.FIRST + hoverOwner).getStack();
        else if (hoverHand >= 0) info = slotById(HAND0_ID + hoverHand).getStack();
        else if (hoverHead) info = slotById(HEAD_ID).getStack();
        if (!info.isEmpty()) {
            int[] f = GridRules.footprint(info);
            String size = f[0] + "×" + f[1];
            textShadow(c, fit(info.getName().getString(), w - 20 - font().getWidth(size) - 8), x + 10, ty, WHITE);
            textRight(c, size, x + w - 10, ty, AMBER);
            ty += 14;
            String[] d = ItemInfo.description(info);
            if (d != null) {
                for (String line : d) {
                    for (String l : wrap(line, w - 20)) {
                        if (ty > y + h - 76) break;
                        text(c, l, x + 10, ty, GREY);
                        ty += 10;
                    }
                }
            }
        } else {
            text(c, "НАВЕДИТЕ КУРСОР НА ПРЕДМЕТ", x + 10, ty, 0xFF4C7A82);
        }
        // key hints
        int hy = y + h - 62;
        c.fill(x + 10, hy - 4, x + w - 10, hy - 3, alpha(AMBER, 0.25f));
        String[] hints = {"[ЛКМ] ВЗЯТЬ / ПОЛОЖИТЬ", "[R] ПОВЕРНУТЬ", "[SHIFT] В РУКУ", "[1-3] В СЛОТ РУКИ", "[Q] ВЫБРОСИТЬ"};
        for (int i = 0; i < hints.length; i++) text(c, fit(hints[i], w - 20), x + 10, hy + i * 10, 0xFF6FA0A8);
    }

    // ------------------------------------------------------------------ interaction
    private void click(Slot slot, int button, SlotActionType type) { onMouseClick(slot, slot.id, button, type); }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (client == null || client.interactionManager == null) return false;
        rebuildOwners();
        ItemStack cursor = handler.getCursorStack();
        boolean shift = hasShiftDown();
        float[] uv = unproject(mx, my);
        int col = (int) Math.floor(uv[0]), row = (int) Math.floor(uv[1]);
        if (inGrid(col, row)) {
            int o = owner[row][col];
            if (cursor.isEmpty()) {
                if (o < 0) return true;
                Slot s = slotById(GridRules.FIRST + o);
                if (shift) {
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
        int hand = handAt(uv[0], uv[1]);
        if (hand >= 0) { click(slotById(HAND0_ID + hand), button, SlotActionType.PICKUP); return true; }
        if (overHead(uv[0], uv[1])) { click(slotById(HEAD_ID), button, SlotActionType.PICKUP); return true; }
        if (!cursor.isEmpty() && mx > panelX) {
            return true;
        }
        if (!cursor.isEmpty() && (uv[1] > 6.2f || uv[1] < -2.2f || uv[0] < -1.5f || uv[0] > 10.5f)) {
            onMouseClick(null, ScreenHandler.EMPTY_SPACE_SLOT_INDEX, button, SlotActionType.PICKUP);
        }
        return true;
    }

    @Override public boolean mouseReleased(double mx, double my, int button) { return false; }
    @Override public boolean mouseDragged(double mx, double my, int button, double dx, double dy) { return false; }

    private void sendRotate(int slotId) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeInt(slotId);
        ClientPlayNetworking.send(GridRules.ROTATE, buf);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (client == null) return false;
        if (keyCode == 256 || client.options.inventoryKey.matchesKey(keyCode, scanCode)) { close(); return true; }
        rebuildOwners();
        for (int i = HANDS; i < 9; i++) if (client.options.hotbarKeys[i].matchesKey(keyCode, scanCode)) return true;
        double mx = client.mouse.getX() * width / (double) client.getWindow().getWidth();
        double my = client.mouse.getY() * height / (double) client.getWindow().getHeight();
        float[] uv = unproject(mx, my);
        int col = (int) Math.floor(uv[0]), row = (int) Math.floor(uv[1]);
        Slot target = null;
        int gridOwner = inGrid(col, row) ? owner[row][col] : -1;
        if (gridOwner >= 0) target = slotById(GridRules.FIRST + gridOwner);
        else if (handAt(uv[0], uv[1]) >= 0) target = slotById(HAND0_ID + handAt(uv[0], uv[1]));
        if (keyCode == 82) {       // R: rotate the carried stack, otherwise the one under the cursor
            if (!handler.getCursorStack().isEmpty()) sendRotate(-1);
            else if (gridOwner >= 0) sendRotate(GridRules.FIRST + gridOwner);
            return true;
        }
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
