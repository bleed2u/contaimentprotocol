package ru.containmentprotocol.client.hud;

import net.minecraft.network.PacketByteBuf;

import java.util.ArrayList;
import java.util.List;

/** Client-side mirror of the mission state streamed by HudSyncSystem. */
public final class HudData {
    public record Member(String name, float health, int state, int carried) {}

    public static String phase = "idle";
    public static String facility = "bios";
    public static int expedition, quota, cargo, carried, money, threat, extractionSeconds, eventSeconds, downedSeconds, level;
    public static boolean power = true, lockdown, camera = true, purification, bossDefeated;
    public static String event = "";
    public static String codeWord = "";
    public static List<Member> team = new ArrayList<>();
    public static long lastUpdate;
    /** Smoothed values for animation. */
    public static float threatSmooth, healthFlash;

    private HudData() {}

    public static boolean active() {
        return "deployment".equals(phase) || "exploration".equals(phase) || "extraction".equals(phase);
    }

    public static void read(PacketByteBuf buf) {
        phase = buf.readString(24);
        facility = buf.readString(16);
        expedition = buf.readInt();
        quota = buf.readInt();
        cargo = buf.readInt();
        carried = buf.readInt();
        money = buf.readInt();
        threat = buf.readInt();
        extractionSeconds = buf.readInt();
        power = buf.readBoolean();
        lockdown = buf.readBoolean();
        camera = buf.readBoolean();
        event = buf.readString(24);
        eventSeconds = buf.readInt();
        downedSeconds = buf.readInt();
        level = buf.readInt();
        purification = buf.readBoolean();
        bossDefeated = buf.readBoolean();
        codeWord = buf.readString(24);
        int n = buf.readVarInt();
        List<Member> list = new ArrayList<>();
        for (int i = 0; i < n; i++) list.add(new Member(buf.readString(32), buf.readFloat(), buf.readByte(), buf.readInt()));
        team = list;
        lastUpdate = System.currentTimeMillis();
    }

    public static String eventTitle(String id) {
        return switch (id) {
            case "power_outage" -> "ОТКАЗ ЭЛЕКТРОПИТАНИЯ";
            case "lockdown" -> "АВТОМАТИЧЕСКАЯ БЛОКИРОВКА";
            case "gas_leak" -> "УТЕЧКА ГАЗА — НУЖНА МАСКА";
            case "camera_failure" -> "СБОЙ НАБЛЮДЕНИЯ";
            default -> id.toUpperCase();
        };
    }

    public static String facilityName(String id) {
        return switch (id) {
            case "bios" -> "№01 БИОС";
            case "genesis" -> "№02 ГЕНЕЗИС";
            case "medea" -> "№03 МЕДЕЯ";
            case "zero" -> "№04 НУЛЬ";
            default -> id.toUpperCase();
        };
    }

    public static String phaseName(String id) {
        return switch (id) {
            case "idle" -> "ОЖИДАНИЕ";
            case "deployment" -> "ПОДГОТОВКА";
            case "exploration" -> "ИССЛЕДОВАНИЕ";
            case "extraction" -> "ЭВАКУАЦИЯ";
            case "results" -> "ИТОГИ";
            case "team_wipe" -> "ГРУППА УТРАЧЕНА";
            default -> id.toUpperCase();
        };
    }
}
