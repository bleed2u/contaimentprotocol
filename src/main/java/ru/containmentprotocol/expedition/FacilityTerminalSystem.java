package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Blocks;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import ru.containmentprotocol.data.ProtocolState;

/**
 * Temporary field-terminal interaction built on a lectern block.
 * Right-clicking a lectern displays the live facility dashboard to the player.
 */
public final class FacilityTerminalSystem {
    private FacilityTerminalSystem() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient || !(player instanceof ServerPlayerEntity serverPlayer)) {
                return ActionResult.PASS;
            }
            if (!world.getBlockState(hit.getBlockPos()).isOf(Blocks.LECTERN)) {
                return ActionResult.PASS;
            }

            ProtocolState state = ProtocolState.get(serverPlayer.getServer());
            serverPlayer.sendMessage(Text.literal("§8§m--------------------------------"), false);
            serverPlayer.sendMessage(Text.literal("§c§lCONTAINMENT PROTOCOL §7| §fFACILITY TERMINAL"), false);
            serverPlayer.sendMessage(Text.literal("§7Состояние: §f" + state.getPhase().id().toUpperCase()
                    + " §8| §7Экспедиция: §f#" + state.getExpeditionNumber()), false);
            serverPlayer.sendMessage(Text.literal("§7Питание: "
                    + (state.isFacilityPowerOnline() ? "§aONLINE" : "§cOFFLINE")
                    + " §8| §7Сложность: §e" + state.getDifficultyLevel() + "/10"), false);
            serverPlayer.sendMessage(Text.literal("§7Угроза комплекса: §c" + state.getThreatLevel()
                    + "% §8| §7Образцы в грузе: §b" + state.getSamples().values().stream()
                    .mapToInt(Integer::intValue).sum()), false);
            serverPlayer.sendMessage(Text.literal("§7Квота: §e$" + state.getQuota()
                    + " §8| §7Стоимость груза: §a$" + state.getCargoValue()
                    + " §8| §7Баланс: §6$" + state.getTeamMoney()), false);
            serverPlayer.sendMessage(Text.literal("§8Команды оператора: §f/cp status §8| §f/cp power status"
                    + " §8| §f/cp door set <x> <y> <z> <1-3>"), false);
            serverPlayer.sendMessage(Text.literal("§8§m--------------------------------"), false);
            return ActionResult.SUCCESS;
        });
    }
}
