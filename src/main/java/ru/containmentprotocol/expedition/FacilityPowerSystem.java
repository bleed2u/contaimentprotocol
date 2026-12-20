package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import ru.containmentprotocol.block.FacilityPowerSwitchBlock;
import ru.containmentprotocol.block.ModBlocks;
import ru.containmentprotocol.data.ProtocolState;

public final class FacilityPowerSystem {
    private FacilityPowerSystem() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            BlockPos pos = hit.getBlockPos();
            if (!world.getBlockState(pos).isOf(ModBlocks.FACILITY_POWER_SWITCH)) return ActionResult.PASS;
            if (world.isClient) return ActionResult.SUCCESS;
            if (!(player instanceof ServerPlayerEntity serverPlayer)) return ActionResult.PASS;

            ProtocolState state = ProtocolState.get(serverPlayer.getServer());
            // Switches within reach of a living ПЕРВОИСТОЧНИК are shield relays, not the facility mains.
            boolean nearBoss = !world.getEntitiesByClass(ru.containmentprotocol.entity.Bio09Entity.class,
                    new net.minecraft.util.math.Box(pos).expand(ru.containmentprotocol.entity.Bio09Entity.RELAY_RADIUS),
                    ru.containmentprotocol.entity.Bio09Entity::isAlive).isEmpty();
            if (nearBoss) {
                boolean on = !world.getBlockState(pos).get(FacilityPowerSwitchBlock.POWERED);
                world.setBlockState(pos, world.getBlockState(pos).with(FacilityPowerSwitchBlock.POWERED, on), 3);
                serverPlayer.sendMessage(Text.literal(on
                        ? "§c[РЕЛЕ ЯДРА] Контур защиты Первоисточника запитан."
                        : "§a[РЕЛЕ ЯДРА] Реле отключено."), true);
                ((ServerWorld) world).spawnParticles(ParticleTypes.ELECTRIC_SPARK,
                        pos.getX() + 0.5, pos.getY() + 0.65, pos.getZ() + 0.5, 12, 0.25, 0.2, 0.25, 0.02);
                return ActionResult.SUCCESS;
            }
            if (!state.getActiveMajorEvent().isEmpty()
                    && !state.getActiveMajorEvent().equals("power_outage")) {
                serverPlayer.sendMessage(Text.literal("§c[CONTAINMENT] Нельзя переключить питание во время другого аварийного события."), true);
                return ActionResult.FAIL;
            }
            if (state.getPhase() != ExpeditionPhase.EXPLORATION) {
                serverPlayer.sendMessage(Text.literal("§7[CONTAINMENT] Переключатель доступен только во время исследования."), true);
                return ActionResult.FAIL;
            }

            boolean restored = !state.isFacilityPowerOnline();
            state.setFacilityPowerOnline(restored);
            world.setBlockState(pos, world.getBlockState(pos)
                    .with(FacilityPowerSwitchBlock.POWERED, restored), 3);

            ServerWorld serverWorld = (ServerWorld) world;
            serverWorld.spawnParticles(restored ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SMOKE,
                    pos.getX() + 0.5, pos.getY() + 0.65, pos.getZ() + 0.5,
                    12, 0.25, 0.2, 0.25, 0.02);

            String message = restored
                    ? "§a[CONTAINMENT] ПИТАНИЕ ВОССТАНОВЛЕНО. Системы комплекса активны."
                    : "§4[CONTAINMENT] АВАРИЯ ПИТАНИЯ. Системы комплекса отключены.";
            serverPlayer.getServer().getPlayerManager().broadcast(Text.literal(message), false);
            return ActionResult.SUCCESS;
        });
    }
}
