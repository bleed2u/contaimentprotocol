package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import ru.containmentprotocol.block.ModBlocks;
import ru.containmentprotocol.data.ProtocolState;

public final class GenesisPurificationSystem {
    private GenesisPurificationSystem() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!world.getBlockState(hit.getBlockPos()).isOf(ModBlocks.GENESIS_PURIFICATION_CONSOLE)) {
                return ActionResult.PASS;
            }
            if (world.isClient) return ActionResult.SUCCESS;
            if (!(player instanceof ServerPlayerEntity serverPlayer)) return ActionResult.PASS;

            ProtocolState state = ProtocolState.get(serverPlayer.getServer());
            if (state.getPhase() != ExpeditionPhase.EXPLORATION
                    || state.getFacilityProfile() != FacilityProfile.GENESIS) {
                serverPlayer.sendMessage(Text.literal("§c[ГЕНЕЗИС] Система очистки доступна только во время исследования комплекса."), true);
                return ActionResult.FAIL;
            }
            if (!state.isFacilityPowerOnline()) {
                serverPlayer.sendMessage(Text.literal("§c[ГЕНЕЗИС] Нет питания. Невозможно запустить очистку."), true);
                return ActionResult.FAIL;
            }
            if (state.isGenesisPurificationActive()) {
                serverPlayer.sendMessage(Text.literal("§e[ГЕНЕЗИС] Цикл очистки уже выполняется: "
                        + state.getGenesisPurificationSeconds() + " сек."), true);
                return ActionResult.SUCCESS;
            }

            state.activateGenesisPurification(600);
            serverPlayer.getServer().getPlayerManager().broadcast(Text.literal(
                    "§a[ГЕНЕЗИС] СИСТЕМА ОЧИСТКИ АКТИВИРОВАНА. Рост биомассы временно остановлен."), false);
            return ActionResult.SUCCESS;
        });
    }
}
