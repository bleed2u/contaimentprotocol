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

        // The HUD floats: it lags behind camera turns and rolls slightly with the camera; layers have different depth.
        float sx = MathHelper.clamp(-Viewmodel.yawLag() * 0.35f, -10f, 10f);
        float sy = MathHelper.clamp(Viewmodel.pitchLag() * 0.35f, -8f, 8f);
        c.getMatrices().push();
        c.getMatrices().translate(w / 2f, h / 2f, 0);
        c.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.clamp(CameraMotion.roll() * 0.3f, -3f, 3f)));
        c.getMatrices().translate(-w / 2f, -h / 2f, 0);
        layer(c, sx, sy, 1.0f); status(c, p, 12, h - 62, time, hp); unlayer(c);
        layer(c, sx, sy, 0.6f); handSlots(c, p, w, h, tickDelta); unlayer(c);
        layer(c, sx, sy, 0.8f); mission(c, 12, 12, time); squad(c, w - 12, 12); unlayer(c);
        layer(c, sx, sy, 0.9f); tracker(c, p, w - 12, h - 12, time); unlayer(c);
        layer(c, sx, sy, 0.5f); banner(c, w, time); unlayer(c);
        c.getMatrices().pop();
        downed(c, w, h, time);
    }

    private static void layer(DrawContext c, float dx, float dy, float depth) {
        c.getMatrices().push();
        c.getMatrices().translate(dx * depth, dy * depth, 0);
    }

    private static void unlayer(DrawContext c) { c.getMatrices().pop(); }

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
        int w = 168, h = 50;
        boolean danger = hp < 0.35f || HudData.downedSeconds > 0;
        int accent = danger ? RED : AMBER;
        panel(c, x, y, w, h, accent);
        text(c, "ЗДОРОВЬЕ", x + 8, y + 5, GREY);
        String hpText = HudData.downedSeconds > 0 ? "КРИТИЧНО" : Math.round(p.getHealth()) + " / " + Math.round(p.getMaxHealth());
        textRight(c, hpText, x + w - 8, y + 5, danger ? RED : AMBER);
        segBar(c, x + 8, y + 17, w - 16, 7, hp, 20, danger ? RED : AMBER, 0xFF123038);
        // ECG trace
        int ex = x + 8, ey = y + 33, ew = w - 16;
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
        // status chips
        int cx = x + 8;
        if (p.getAir() < p.getMaxAir()) {
            bar(c, x + w - 54, y + 40, 46, 3, p.getAir() / (float) p.getMaxAir(), CYAN);
        }
        ItemStack head = p.getEquippedStack(net.minecraft.entity.EquipmentSlot.HEAD);
        if (head.isOf(ModItems.PROTECTIVE_MASK)) { text(c, "МАСКА", cx, y + 40, GREEN); }
    }

    // ============================================================ three hand slots (bottom-centre)
    private static void handSlots(DrawContext c, ClientPlayerEntity p, int w, int h, float tickDelta) {
        int slot = 30, gap = 6, n = 3;
        int total = n * slot + (n - 1) * gap;
        int x0 = (w - total) / 2, y0 = h - slot - 14;
        panel(c, x0 - 8, y0 - 8, total + 16, slot + 16, AMBER_DIM);
        for (int i = 0; i < n; i++) {
            int sx = x0 + i * (slot + gap);
            ItemStack st = p.getInventory().getStack(i);
            boolean sel = i == p.getInventory().selectedSlot;
            cell(c, sx, y0, slot, slot, sel ? AMBER : AMBER_DIM, sel);
            if (!st.isEmpty()) {
                c.getMatrices().push();
                c.getMatrices().translate(sx + 3, y0 + 3, 0);
                c.getMatrices().scale(1.5f, 1.5f, 1f);
                c.drawItem(st, 0, 0);
                c.getMatrices().pop();
                c.drawItemInSlot(Ui.font(), st, sx + 7, y0 + 7);
                float cd = p.getItemCooldownManager().getCooldownProgress(st.getItem(), tickDelta);
                if (cd > 0f) c.fill(sx + 1, y0 + 1 + Math.round((slot - 2) * (1f - cd)), sx + slot - 1, y0 + slot - 1, 0x99000000);
            }
            text(c, Integer.toString(i + 1), sx + 3, y0 + 2, sel ? WHITE : 0xFF4C7A82);
            if (sel) c.fill(sx + slot / 2 - 4, y0 - 5, sx + slot / 2 + 4, y0 - 4, AMBER);
        }
        ItemStack held = p.getInventory().getStack(p.getInventory().selectedSlot);
        if (!held.isEmpty()) {
            String name = fit(held.getName().getString(), 220);
            textShadow(c, name, (w - font().getWidth(name)) / 2, y0 - 26, WHITE);
            String detail = detail(held);
            if (detail != null) {
                detail = fit(detail, 260);
                textShadow(c, detail, (w - font().getWidth(detail)) / 2, y0 - 16, AMBER);
            }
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
        if (st.isOf(ModItems.MEDKIT)) return "ПКМ — ПРИМЕНИТЬ  |  +4 HP";
        if (st.isOf(ModItems.NOISE_LURE)) return "ПКМ — УСТАНОВИТЬ ПРИМАНКУ";
        if (st.isOf(ModItems.SUPPRESSION_DEVICE)) return "ПКМ ПО ОБЪЕКТУ — ПОДАВЛЕНИЕ";
        if (st.isOf(ModItems.REINFORCED_CONTAINER)) return "ПКМ — УПАКОВАТЬ ОБРАЗЕЦ ИЗ РЮКЗАКА";
        return null;
    }

    // ============================================================ mission feed (top-left, GTFO objective)
    private static void mission(DrawContext c, int x, int y, float time) {
        if (!HudData.active() && !"results".equals(HudData.phase) && !"team_wipe".equals(HudData.phase)) return;
        int w = 178, h = 84;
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
            String code = "КОД ГРУППЫ: " + HudData.codeWord;
            textRight(c, fit(code, w), x + w, y + h + 4, AMBER_DIM);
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
        int w = 150, rowH = 16;
        int h = 22 + HudData.team.size() * rowH;
        int x = right - w;
        panel(c, x, y, w, h, AMBER_DIM);
        text(c, "ГРУППА СБОРА", x + 8, y + 5, GREY);
        int yy = y + 18;
        for (HudData.Member m : HudData.team) {
            int col = m.state() == 2 ? 0xFF55595E : (m.state() == 1 ? RED : (m.health() < 0.35f ? AMBER : GREEN));
            c.fill(x + 8, yy + 2, x + 11, yy + 10, col);
            String name = fit(m.name(), 62);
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
        int r = 46, size = r * 2 + 16;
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
        textRight(c, contacts > 0 ? "КОНТАКТЫ " + contacts : "ЧИСТО", x + size - 8, y + size, contacts > 0 ? RED : GREEN);
    }

    // ============================================================ event banner (top-centre, SCP:SL style)
    private static void banner(DrawContext c, int w, float time) {
        if (!HudData.active() || HudData.event.isEmpty()) return;
        String title = "! " + HudData.eventTitle(HudData.event);
        int bw = Math.max(220, font().getWidth(title) + 60), bh = 30;
        int x = (w - bw) / 2, y = 10;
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
