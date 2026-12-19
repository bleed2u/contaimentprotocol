package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Blocks;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import ru.containmentprotocol.data.ProtocolState;

/**
 * The facility breaker network uses vanilla levers as physical power switches.
 * The shared grid state is persisted with the expedition.
 */
public final class FacilityPowerSystem {
    private FacilityPowerSystem() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient || !(player instanceof ServerPlayerEntity serverPlayer)
                    || !world.getBlockState(hit.getBlockPos()).isOf(Blocks.LEVER)) {
                return ActionResult.PASS;
            }

            ProtocolState state = ProtocolState.get(serverPlayer.getServer());
            if (state.getPhase() != ExpeditionPhase.EXPLORATION) {
                return ActionResult.PASS;
            }

            boolean restored = !state.isFacilityPowerOnline();
            state.setFacilityPowerOnline(restored);
            ServerWorld serverWorld = (ServerWorld) world;
            double x = hit.getBlockPos().getX() + 0.5;
            double y = hit.getBlockPos().getY() + 0.65;
            double z = hit.getBlockPos().getZ() + 0.5;
            serverWorld.spawnParticles(restored ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SMOKE,
                    x, y, z, 12, 0.25, 0.2, 0.25, 0.02);

            String message = restored
                    ? "§a[CONTAINMENT] ПИТАНИЕ ВОССТАНОВЛЕНО. Системы комплекса активны."
                    : "§4[CONTAINMENT] АВАРИЯ ПИТАНИЯ. Освещение и системы комплекса отключены.";
            serverPlayer.getServer().getPlayerManager().broadcast(Text.literal(message), false);
            return ActionResult.PASS;
        });
    }
}
