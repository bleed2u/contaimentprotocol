package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.server.network.ServerPlayerEntity;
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
                return ActionResult.FAIL;
            }
            if (!state.isFacilityPowerOnline()) {
                return ActionResult.FAIL;
            }
            if (state.isGenesisPurificationActive()) {
                return ActionResult.SUCCESS;
            }

            state.activateGenesisPurification(600);
            return ActionResult.SUCCESS;
        });
    }
}
