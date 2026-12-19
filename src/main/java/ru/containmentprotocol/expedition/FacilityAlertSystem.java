package ru.containmentprotocol.expedition;

import net.minecraft.server.MinecraftServer;
import net.minecraft.text.Text;
import ru.containmentprotocol.data.ProtocolState;

/**
 * Announces major facility alert escalations as expedition threat increases.
 * Alert state is intentionally transient; the current threat tier is read
 * from persistent expedition data when exploration begins.
 */
public final class FacilityAlertSystem {
    private int announcedTier = -1;
    private boolean wasExploring;

    public void tick(MinecraftServer server) {
        ProtocolState state = ProtocolState.get(server);
        if (state.getPhase() != ExpeditionPhase.EXPLORATION) {
            wasExploring = false;
            announcedTier = -1;
            return;
        }

        int currentTier = Math.min(4, state.getThreatLevel() / 25);
        if (!wasExploring) {
            wasExploring = true;
            announcedTier = currentTier;
            return;
        }

        if (currentTier <= announcedTier) return;
        announcedTier = currentTier;

        String message;
        switch (currentTier) {
            case 1 -> message = "§e[CONTAINMENT] ALERT 1/4: Обнаружена повышенная биологическая активность.";
            case 2 -> message = "§6[CONTAINMENT] ALERT 2/4: Системы сдерживания нестабильны. Угроза растёт.";
            case 3 -> message = "§c[CONTAINMENT] ALERT 3/4: КРИТИЧЕСКИЙ УРОВЕНЬ. В комплексе зафиксировано множество угроз.";
            default -> message = "§4[CONTAINMENT] ALERT 4/4: КРИТИЧЕСКАЯ СИТУАЦИЯ. Немедленно завершите сбор и эвакуируйтесь.";
        }

        server.getPlayerManager().broadcast(Text.literal(message), false);
    }
}
