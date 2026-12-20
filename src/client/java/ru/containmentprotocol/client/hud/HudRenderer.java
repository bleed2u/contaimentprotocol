package ru.containmentprotocol.client.hud;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.entity.LivingEntity;
import ru.containmentprotocol.client.CameraMotion;
import ru.containmentprotocol.client.Viewmodel;
import ru.containmentprotocol.economy.SampleRegistry;
import ru.containmentprotocol.expedition.FlashlightSystem;
import ru.containmentprotocol.item.ModItems;

import static ru.containmentprotocol.client.hud.Ui.*;

/**
 * Custom HUD. Layout language: Alien Isolation (amber phosphor, motion tracker, heartbeat), GTFO (objective feed,
 * squad roster, segmented health) and SCP:SL (compact tactical hotbar, notification banners).
 */
public final class HudRenderer {
    private static float damageFlash;
    private static float lastHealth = -1f;

    private HudRenderer() {}

    public static void register() {
        HudRenderCallback.EVENT.register(HudRenderer::render);
    }

    /** True when the vanilla hotbar / status bars should be replaced by the mod HUD. */
    public static boolean enabled() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && !mc.player.isSpectator() && !mc.options.hudHidden;
    }

    private static void render(DrawContext c, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.options.hudHidden) return;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        float time = (p.age + tickDelta);

        // ---- edge effects -------------------------------------------------------------------
        if (lastHealth < 0) lastHealth = p.getHealth();
        if (p.getHealth() < lastHealth - 0.01f) damageFlash = 1f;
        lastHealth = p.getHealth();
        damageFlash = Math.max(0f, damageFlash - 0.04f);
        float hp = p.getHealth() / p.getMaxHealth();
        HudData.threatSmooth += (HudData.threat - HudData.threatSmooth) * 0.05f;
        vignette(c, w, h, hp, time);

        if (!enabled()) return;

        // The whole HUD is bigger and "floats": it lags behind camera turns, rolls with the camera and
        // each layer has its own depth, like a visor overlay.
        final float S = 1.3f;
        int lw = (int) (w / S), lh = (int) (h / S);
        float sx = MathHelper.clamp(-Viewmodel.yawLag() * 0.45f, -14f, 14f);
        float sy = MathHelper.clamp(Viewmodel.pitchLag() * 0.45f, -10f, 10f);
        c.getMatrices().push();
        c.getMatrices().scale(S, S, 1f);
        c.getMatrices().translate(lw / 2f, lh / 2f, 0);
        c.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.clamp(CameraMotion.roll() * 0.3f, -3f, 3f)));
        c.getMatrices().translate(-lw / 2f, -lh / 2f, 0);

        layer(c, sx, sy, 1.0f); status(c, p, 14, lh - 96, time, hp); unlayer(c);
        layer(c, sx, sy, 0.6f); handSlot(c, p, lw, lh, tickDelta); unlayer(c);
        layer(c, sx, sy, 0.8f); mission(c, 14, 14, time); telemetry(c, p, 14, 14 + 106, time); unlayer(c);
        layer(c, sx, sy, 0.8f); squad(c, lw - 14, 14); unlayer(c);
        layer(c, sx, sy, 0.9f); tracker(c, p, lw - 14, lh - 14, time); unlayer(c);
        layer(c, sx, sy, 0.5f); compass(c, p, lw, time); banner(c, lw, time); unlayer(c);
        layer(c, sx * 0.3f, sy * 0.3f, 1f); target(c, lw, lh); unlayer(c);
        c.getMatrices().pop();
        downed(c, w, h, time);
    }

    private static void layer(DrawContext c, float dx, float dy, float depth) {
        c.getMatrices().push();
        c.getMatrices().translate(dx * depth, dy * depth, 0);
    }

    private static void unlayer(DrawContext c) { c.getMatrices().pop(); }

    // ============================================================ compass strip (top-centre)
    private static final String[] DIRS = {"С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ"};

    private static void compass(DrawContext c, ClientPlayerEntity p, int w, float time) {
        int cw = 240, x = (w - cw) / 2, y = 6;
        float heading = ((MathHelper.wrapDegrees(p.getYaw()) + 180f) % 360f + 360f) % 360f;   // 0 = north
        panel(c, x, y, cw, 22, AMBER_DIM);
        int cx = x + cw / 2;
        for (int d = -60; d <= 60; d += 1) {
            float b = heading + d;
            int bi = Math.round(b);
            if (Math.abs(b - bi) > 0.5f || bi % 5 != 0) continue;
            int bearing = ((bi % 360) + 360) % 360;
            int tx = cx + Math.round(d / 60f * (cw / 2f - 10));
            boolean major = bearing % 45 == 0;
            int hgt = major ? 7 : (bearing % 15 == 0 ? 5 : 3);
            int col = alpha(major ? AMBER : AMBER_DIM, 1f - Math.abs(d) / 70f);
            c.fill(tx, y + 4, tx + 1, y + 4 + hgt, col);
            if (major) {
                String l = DIRS[bearing / 45];
                text(c, l, tx - font().getWidth(l) / 2, y + 12, alpha(WHITE, 1f - Math.abs(d) / 70f));
            }
        }
        c.fill(cx, y + 1, cx + 1, y + 4, WARN);
        String hd = String.format("%03d°", Math.round(heading) % 360);
        text(c, hd, cx - font().getWidth(hd) / 2, y + 24, AMBER);
    }

    // ============================================================ target read-out (under the crosshair)
    private static void target(DrawContext c, int w, int h) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Entity e = mc.targetedEntity;
        if (!(e instanceof LivingEntity le) || !le.isAlive()) return;
        boolean bio = e.getClass().getName().startsWith("ru.containmentprotocol.entity.Bio");
        int col = bio ? RED : AMBER;
        String name = fit(e.getName().getString(), 150);
        int x = w / 2, y = h / 2 + 18;
        textShadow(c, name, x - font().getWidth(name) / 2, y, col);
        bar(c, x - 40, y + 11, 80, 3, le.getHealth() / Math.max(1f, le.getMaxHealth()), col);
        String tag = bio ? "ОБЪЕКТ СОДЕРЖАНИЯ" : "ЦЕЛЬ";
        text(c, tag, x - font().getWidth(tag) / 2, y + 17, alpha(col, 0.7f));
    }

    // ============================================================ telemetry (under the mission panel)
    private static void telemetry(DrawContext c, ClientPlayerEntity p, int x, int y, float time) {
        int w = 214, h = 44;
        panel(c, x, y, w, h, AMBER_DIM);
        text(c, "ТЕЛЕМЕТРИЯ", x + 8, y + 5, GREY);
        MinecraftClient mc = MinecraftClient.getInstance();
        long tod = mc.world == null ? 0 : mc.world.getTimeOfDay();
        int mins = (int) (((tod + 6000) % 24000) / 24000.0 * 1440);
        textRight(c, String.format("%02d:%02d", mins / 60, mins % 60), x + w - 8, y + 5, AMBER);
        String pos = String.format("X %d  Y %d  Z %d", p.getBlockX(), p.getBlockY(), p.getBlockZ());
        text(c, fit(pos, w - 16), x + 8, y + 17, WHITE);
        int light = mc.world == null ? 0 : mc.world.getLightLevel(p.getBlockPos());
        text(c, "ОСВЕЩЁННОСТЬ", x + 8, y + 29, GREY);
        segBar(c, x + 90, y + 30, w - 98, 5, light / 15f, 15, light < 5 ? RED : AMBER, 0xFF123038);
    }

    // ============================================================ vignette / damage / threat
    private static void vignette(DrawContext c, int w, int h, float hp, float time) {
        float low = Math.max(0f, 0.55f - hp) / 0.55f;
        float pulse = 0.5f + 0.5f * MathHelper.sin(time * (0.25f + low * 0.35f));
        float red = Math.max(damageFlash * 0.55f, low * (0.18f + 0.22f * pulse));
        float threat = HudData.active() ? HudData.threatSmooth / 100f : 0f;
        float dark = threat * 0.22f + (HudData.active() && !HudData.power ? 0.25f : 0f);
        edge(c, w, h, 0xFF8A0000, red);
        edge(c, w, h, 0xFF000000, dark);
    }

    private static void edge(DrawContext c, int w, int h, int rgb, float strength) {
        if (strength <= 0.01f) return;
        int t = Math.max(24, h / 5);
        int top = alpha(rgb, Math.min(1f, strength)), none = rgb & 0x00FFFFFF;
        c.fillGradient(0, 0, w, t, top, none);
        c.fillGradient(0, h - t, w, h, none, top);
        int s = Math.max(24, w / 7);
        c.fillGradient(0, 0, s, h, top, none);
        // horizontal gradient for right edge via stacked columns
        for (int i = 0; i < s; i += 2) {
            float a = strength * (1f - i / (float) s);
            c.fill(w - i - 2, 0, w - i, h, alpha(rgb, Math.min(1f, a)));
        }
    }

    // ============================================================ vitals (bottom-left)
    private static void status(DrawContext c, ClientPlayerEntity p, int x, int y, float time, float hp) {
        int w = 214, h = 82;
        boolean danger = hp < 0.35f || HudData.downedSeconds > 0;
        int accent = danger ? RED : AMBER;
        panel(c, x, y, w, h, accent);
        text(c, "ВИТАЛЬНЫЕ ПОКАЗАТЕЛИ", x + 8, y + 5, GREY);
        String hpText = HudData.downedSeconds > 0 ? "КРИТ." : Math.round(p.getHealth() * 5) + "%";
        textRight(c, hpText, x + w - 8, y + 5, danger ? RED : AMBER);
        segBar(c, x + 8, y + 17, w - 16, 7, hp, 24, danger ? RED : AMBER, 0xFF123038);
        // ECG trace
        int ex = x + 8, ey = y + 36, ew = w - 16;
        float speed = danger ? 0.22f : 0.1f;
        int prev = ey;
        for (int i = 0; i < ew; i++) {
            float ph = ((i * 0.045f) - time * speed) % 1.0f;
            if (ph < 0) ph += 1.0f;
            float v;
            if (ph < 0.06f) v = -5f * (ph / 0.06f);
            else if (ph < 0.12f) v = -5f + 14f * ((ph - 0.06f) / 0.06f);
            else if (ph < 0.18f) v = 9f - 9f * ((ph - 0.12f) / 0.06f);
            else v = 0f;
            if (hp <= 0.001f || p.isDead()) v = 0f;
            int yy = ey + Math.round(v);
            int lo = Math.min(prev, yy), hi = Math.max(prev, yy);
            c.fill(ex + i, lo, ex + i + 1, hi + 1, alpha(accent, 0.45f + 0.55f * (i / (float) ew)));
            prev = yy;
        }
        // energy + visibility
        float food = p.getHungerManager().getFoodLevel() / 20f;
        text(c, "ЭНЕРГИЯ", x + 8, y + 50, GREY);
        bar(c, x + 66, y + 51, w - 74, 4, food, food < 0.3f ? RED : GREEN);
        float vis = 0.15f;
        if (p.getVelocity().horizontalLengthSquared() > 0.0004) vis += 0.25f;
        if (p.isSprinting()) vis += 0.3f;
        if (p.isSneaking()) vis -= 0.12f;
        for (int i = 0; i < p.getInventory().size(); i++) {
            if (FlashlightSystem.isOn(p.getInventory().getStack(i))) { vis += 0.3f; break; }
        }
        vis = MathHelper.clamp(vis, 0f, 1f);
        text(c, "ЗАМЕТНОСТЬ", x + 8, y + 62, GREY);
        bar(c, x + 66, y + 63, w - 74, 4, vis, vis > 0.65f ? RED : (vis > 0.35f ? WARN : GREEN));
        // chips
        int cx = x + 8;
        ItemStack head = p.getEquippedStack(net.minecraft.entity.EquipmentSlot.HEAD);
        text(c, head.isOf(ModItems.PROTECTIVE_MASK) ? "МАСКА: ДА" : "МАСКА: НЕТ", cx, y + 73, head.isOf(ModItems.PROTECTIVE_MASK) ? GREEN : 0xFF4C7A82);
        if (p.getAir() < p.getMaxAir()) bar(c, x + w - 62, y + 74, 54, 3, p.getAir() / (float) p.getMaxAir(), CYAN);
    }

    // ============================================================ single hand slot (bottom-centre)
    private static void handSlot(DrawContext c, ClientPlayerEntity p, int w, int h, float tickDelta) {
        int slot = 34;
        int x0 = (w - slot) / 2, y0 = h - slot - 18;
        ItemStack st = p.getInventory().getStack(0);
        boolean has = !st.isEmpty();
        panel(c, x0 - 8, y0 - 8, slot + 16, slot + 16, has ? AMBER : AMBER_DIM);
        cell(c, x0, y0, slot, slot, AMBER, has);
        text(c, "РУКА", x0 + slot / 2 - font().getWidth("РУКА") / 2, y0 - 19, AMBER_DIM);
        if (has) {
            c.getMatrices().push();
            c.getMatrices().translate(x0 + 3, y0 + 3, 0);
            c.getMatrices().scale(1.5f, 1.5f, 1f);
            c.drawItem(st, 0, 0);
            c.getMatrices().pop();
            c.drawItemInSlot(Ui.font(), st, x0 + 7, y0 + 7);
            float cd = p.getItemCooldownManager().getCooldownProgress(st.getItem(), tickDelta);
            if (cd > 0f) c.fill(x0 + 1, y0 + 1 + Math.round((slot - 2) * (1f - cd)), x0 + slot - 1, y0 + slot - 1, 0x99000000);
            String name = st.getName().getString();
            textShadow(c, name, (w - font().getWidth(name)) / 2, y0 - 42 + 10, WHITE);
            String detail = detail(st);
            if (detail != null) textShadow(c, detail, (w - font().getWidth(detail)) / 2, y0 - 31 + 10, AMBER);
        } else {
            String hint = "ПУСТО  —  [E] РЮКЗАК";
            text(c, hint, x0 + slot / 2 - font().getWidth(hint) / 2, y0 + slot + 10, AMBER_DIM);
        }
    }

    private static String detail(ItemStack st) {
        Item item = st.getItem();
        if (st.isOf(ModItems.FLASHLIGHT)) {
            int pct = Math.round(FlashlightSystem.charge(st) * 100f / ModItems.FLASHLIGHT_CHARGE);
            return (FlashlightSystem.isOn(st) ? "ВКЛ" : "ВЫКЛ") + "  |  БАТАРЕЯ " + pct + "%";
        }
        String id = ModItems.getSampleId(item);
        if (id != null) {
            SampleRegistry.SampleType t = SampleRegistry.get(id);
            if (t != null) return money(t.value() * st.getCount()) + (st.getCount() > 1 ? "  (x" + st.getCount() + ")" : "");
        }
        if (st.isOf(ModItems.MOTION_DETECTOR)) return "ПКМ — ИМПУЛЬС  |  24 м";
        if (st.isOf(ModItems.FIELD_SCANNER)) return "ПКМ ПО КОНТЕЙНЕРУ — СКАНИРОВАНИЕ";
        if (st.isOf(ModItems.MEDKIT)) return "ПКМ — ПРИМЕНИТЬ  |  +4 ❤";
        if (st.isOf(ModItems.NOISE_LURE)) return "ПКМ — УСТАНОВИТЬ ПРИМАНКУ";
        if (st.isOf(ModItems.SUPPRESSION_DEVICE)) return "ПКМ ПО ОБЪЕКТУ — ПОДАВЛЕНИЕ";
        if (st.isOf(ModItems.REINFORCED_CONTAINER)) return "ПКМ — УПАКОВАТЬ ОБРАЗЕЦ ИЗ РЮКЗАКА";
        return null;
    }

    // ============================================================ mission feed (top-left, GTFO objective)
    private static void mission(DrawContext c, int x, int y, float time) {
        if (!HudData.active() && !"results".equals(HudData.phase) && !"team_wipe".equals(HudData.phase)) return;
        int w = 214, h = 100;
        boolean extraction = "extraction".equals(HudData.phase);
        int accent = extraction ? RED : AMBER;
        panel(c, x, y, w, h, accent);
        text(c, fit("ЭКСПЕДИЦИЯ №" + HudData.expedition + " / " + HudData.facilityName(HudData.facility), w - 16), x + 8, y + 5, GREY);
        String ph = HudData.phaseName(HudData.phase);
        textShadow(c, ph, x + 8, y + 16, extraction && (int) (time / 6) % 2 == 0 ? RED : WHITE);
        if (extraction) textRight(c, HudData.extractionSeconds + " с", x + w - 8, y + 16, RED);
        else textRight(c, "УР. " + HudData.level, x + w - 8, y + 16, AMBER);

        int total = HudData.cargo + HudData.carried;
        float q = HudData.quota <= 0 ? 1f : Math.min(1f, total / (float) HudData.quota);
        text(c, "КВОТА", x + 8, y + 30, GREY);
        textRight(c, money(total) + " / " + money(HudData.quota), x + w - 8, y + 30, q >= 1f ? GREEN : AMBER);
        bar(c, x + 8, y + 41, w - 16, 4, q, q >= 1f ? GREEN : AMBER);
        // quota tick marks
        for (int i = 1; i < 4; i++) c.fill(x + 8 + (w - 16) * i / 4, y + 41, x + 9 + (w - 16) * i / 4, y + 45, 0xFF10141A);

        if (!HudData.codeWord.isEmpty()) {
            String code = "КОД: " + HudData.codeWord;
            text(c, fit(code, w - 16), x + 8, y + 86, AMBER_DIM);
        }
        text(c, "УГРОЗА", x + 8, y + 51, GREY);
        float th = HudData.threatSmooth / 100f;
        segBar(c, x + 48, y + 52, w - 56, 5, th, 20, th > 0.7f ? RED : (th > 0.4f ? AMBER : GREEN), 0xFF123038);

        text(c, "БАЛАНС " + money(HudData.money), x + 8, y + 64, 0xFF7C8792);
        int cx = x + w - 8;
        String pw = HudData.power ? "ПИТАНИЕ" : "НЕТ ПИТАНИЯ";
        textRight(c, pw, cx, y + 64, HudData.power ? GREEN : RED);
        text(c, (HudData.lockdown ? "■ БЛОКИРОВКА" : "□ БЛОКИРОВКА"), x + 8, y + 74, HudData.lockdown ? RED : 0xFF4C7A82);
        textRight(c, HudData.camera ? "КАМЕРЫ" : "КАМЕРЫ ОТКЛ.", cx, y + 74, HudData.camera ? 0xFF7C8792 : RED);
    }

    // ============================================================ squad roster (top-right)
    private static void squad(DrawContext c, int right, int y) {
        if (HudData.team.isEmpty() || !HudData.active()) return;
        int w = 190, rowH = 16;
        int h = 22 + HudData.team.size() * rowH;
        int x = right - w;
        panel(c, x, y, w, h, AMBER_DIM);
        text(c, "ГРУППА СБОРА", x + 8, y + 5, GREY);
        int yy = y + 18;
        for (HudData.Member m : HudData.team) {
            int col = m.state() == 2 ? 0xFF55595E : (m.state() == 1 ? RED : (m.health() < 0.35f ? AMBER : GREEN));
            c.fill(x + 8, yy + 2, x + 11, yy + 10, col);
            String name = fit(m.name(), w - 100);
            text(c, name, x + 15, yy + 2, m.state() == 2 ? 0xFF55595E : WHITE);
            if (m.state() == 2) textRight(c, "УТРАЧЕН", x + w - 8, yy + 2, 0xFF55595E);
            else if (m.state() == 1) textRight(c, "РАНЕН!", x + w - 8, yy + 2, RED);
            else segBar(c, x + w - 62, yy + 3, 54, 5, m.health(), 10, col, 0xFF123038);
            yy += rowH;
        }
    }

    // ============================================================ motion tracker (bottom-right)
    private static void tracker(DrawContext c, ClientPlayerEntity p, int right, int bottom, float time) {
        boolean has = p.getMainHandStack().isOf(ModItems.MOTION_DETECTOR) || p.getOffHandStack().isOf(ModItems.MOTION_DETECTOR);
        int r = 54, size = r * 2 + 16;
        int x = right - size, y = bottom - size - 40;
        if (!has) return;
        panel(c, x, y, size, size + 12, CYAN);
        int cx = x + size / 2, cy = y + r + 8;
        c.fill(cx - r, cy - r, cx + r + 1, cy + r + 1, 0x66021016);
        circle(c, cx, cy, r, alpha(CYAN, 0.55f));
        circle(c, cx, cy, r * 2 / 3, alpha(CYAN, 0.28f));
        circle(c, cx, cy, r / 3, alpha(CYAN, 0.28f));
        c.fill(cx - r, cy, cx + r + 1, cy + 1, alpha(CYAN, 0.18f));
        c.fill(cx, cy - r, cx + 1, cy + r + 1, alpha(CYAN, 0.18f));
        float sweep = (time * 0.07f) % MathHelper.TAU;
        for (int i = 0; i < 18; i++) {
            float a = sweep - i * 0.045f;
            int ex = cx + Math.round(MathHelper.cos(a) * (r - 1)), ey = cy + Math.round(MathHelper.sin(a) * (r - 1));
            line(c, cx, cy, ex, ey, alpha(CYAN, (1f - i / 18f) * 0.55f));
        }
        c.fill(cx - 1, cy - 1, cx + 2, cy + 2, WHITE);

        MinecraftClient mc = MinecraftClient.getInstance();
        float yaw = p.getYaw() * MathHelper.RADIANS_PER_DEGREE;
        int contacts = 0;
        double range = 24.0;
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof HostileEntity) || !e.getClass().getName().startsWith("ru.containmentprotocol.entity.Bio")) continue;
            double dx = e.getX() - p.getX(), dz = e.getZ() - p.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > range) continue;
            // like the film tracker: only things that move (or are very close) show up
            boolean moving = Math.abs(e.getX() - e.prevX) + Math.abs(e.getZ() - e.prevZ) > 0.012 || dist < 4.0;
            if (!moving) continue;
            // project onto the player's frame: forward = (-sin yaw, cos yaw), right = (-cos yaw, -sin yaw)
            double sx = -dx * Math.cos(yaw) - dz * Math.sin(yaw);
            double sz = -dx * Math.sin(yaw) + dz * Math.cos(yaw);
            int bx = cx + (int) Math.round(sx / range * (r - 3));
            int by = cy - (int) Math.round(sz / range * (r - 3));
            float ang = (float) Math.atan2(by - cy, bx - cx);
            float behind = (sweep - ang) % MathHelper.TAU;
            if (behind < 0) behind += MathHelper.TAU;
            float fade = 1f - Math.min(1f, behind / MathHelper.TAU);
            if (fade < 0.12f) continue;
            c.fill(bx - 1, by - 1, bx + 2, by + 2, alpha(RED, 0.4f + fade * 0.6f));
            c.fill(bx - 2, by, bx + 3, by + 1, alpha(RED, fade * 0.5f));
            contacts++;
        }
        text(c, "ТРЕКЕР", x + 8, y + size, CYAN);
        textRight(c, contacts > 0 ? "КОНТАКТЫ: " + contacts : "ЧИСТО", x + size - 8, y + size, contacts > 0 ? RED : GREEN);
    }

    // ============================================================ event banner (top-centre, SCP:SL style)
    private static void banner(DrawContext c, int w, float time) {
        if (!HudData.active() || HudData.event.isEmpty()) return;
        String title = "! " + HudData.eventTitle(HudData.event);
        int bw = Math.max(220, font().getWidth(title) + 60), bh = 30;
        int x = (w - bw) / 2, y = 40;
        boolean flash = (int) (time / 8) % 2 == 0;
        panel(c, x, y, bw, bh, flash ? RED : 0xFF8A2A2A);
        c.fill(x + 3, y + 3, x + bw - 3, y + 4, alpha(RED, 0.35f));
        textShadow(c, title, (w - font().getWidth(title)) / 2, y + 7, flash ? WHITE : 0xFFFFC0C0);
        if (HudData.eventSeconds > 0) {
            String t = HudData.eventSeconds + " с";
            text(c, t, (w - font().getWidth(t)) / 2, y + 18, 0xFFFFA0A0);
        } else {
            String hint = switch (HudData.event) {
                case "power_outage" -> "НАЙДИТЕ РАСПРЕДЕЛИТЕЛЬНЫЙ ЩИТ";
                case "lockdown" -> "СНИМИТЕ БЛОКИРОВКУ НА ТЕРМИНАЛЕ";
                default -> "";
            };
            text(c, hint, (w - font().getWidth(hint)) / 2, y + 18, 0xFFFFA0A0);
        }
    }

    // ============================================================ downed overlay
    private static void downed(DrawContext c, int w, int h, float time) {
        if (HudData.downedSeconds <= 0) return;
        c.fill(0, 0, w, h, alpha(0xFF300000, 0.45f + 0.15f * MathHelper.sin(time * 0.3f)));
        String a = "КРИТИЧЕСКОЕ РАНЕНИЕ";
        textScaled(c, a, (w - font().getWidth(a) * 3) / 2, h / 2 - 34, 3f, RED);
        String b = "ЖДИТЕ ПОМОЩИ НАПАРНИКА  —  " + HudData.downedSeconds + " с";
        textShadow(c, b, (w - font().getWidth(b)) / 2, h / 2 + 4, WHITE);
        bar(c, w / 2 - 80, h / 2 + 18, 160, 4, HudData.downedSeconds / 30f, RED);
    }
}
