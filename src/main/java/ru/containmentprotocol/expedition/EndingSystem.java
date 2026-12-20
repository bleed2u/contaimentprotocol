package ru.containmentprotocol.expedition;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.entity.ModEntities;

/** The three endings of campaign "Инцидент 09" — available after ПЕРВОИСТОЧНИК has fallen. */
public final class EndingSystem {
    private EndingSystem() {}

    public static void register(CommandDispatcher<ServerCommandSource> d) {
        d.register(CommandManager.literal("ending")
                .then(CommandManager.literal("purge").executes(c -> choose(c.getSource(), "purge")))
                .then(CommandManager.literal("preserve").executes(c -> choose(c.getSource(), "preserve")))
                .then(CommandManager.literal("spread").executes(c -> choose(c.getSource(), "spread"))));
    }

    private static int choose(ServerCommandSource src, String id) {
        ProtocolState state = ProtocolState.get(src.getServer());
        if (!state.isBossDefeated() || state.getPhase() != ExpeditionPhase.EXPLORATION) {
            src;
            return 0;
        }
        if (!state.getEnding().isEmpty()) {
            src;
            return 0;
        }
        state.setEnding(id);
        var pm = src.getServer().getPlayerManager();
        switch (id) {
            case "purge" -> {
                pm;
                state.startEndingExtraction(2400);
            }
            case "preserve" -> {
                pm;
                state.addMoney(20000);
                state.startEndingExtraction(200);
            }
            default -> {
                pm;
                state.raiseThreat(100);
                for (ServerPlayerEntity p : src.getServer().getPlayerManager().getPlayerList()) {
                    if (p.isSpectator() || !p.isAlive()) continue;
                    for (int i = 0; i < 2; i++) {
                        var e = ModEntities.BIO_PARASITE.create(p.getServerWorld());
                        if (e == null) continue;
                        e.refreshPositionAndAngles(p.getX() + (i * 2 - 1), p.getY(), p.getZ() + 2, 0, 0);
                        p.getServerWorld().spawnEntity(e);
                    }
                }
                state.startEndingExtraction(600);
            }
        }
        return 1;
    }
}
