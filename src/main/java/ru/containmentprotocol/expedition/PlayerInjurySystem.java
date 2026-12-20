package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import ru.containmentprotocol.data.ProtocolState;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Critical injury, teammate revival and final death handling for expeditions.
 */
public final class PlayerInjurySystem {
    private static final int BLEEDOUT_TICKS = 600;
    private static final Map<UUID, Integer> DOWNED = new HashMap<>();
    private static final Set<UUID> FINAL_DEATHS = new HashSet<>();

    private PlayerInjurySystem() {}

    public static void register() {
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity player)) return true;
            MinecraftServer server = player.getServer();
            if (server == null || !ProtocolState.get(server).getPhase().isActive() || player.isSpectator()) return true;

            UUID id = player.getUuid();
            if (FINAL_DEATHS.remove(id)) return true;

            // A downed employee cannot be killed instantly by follow-up damage.
            if (!DOWNED.containsKey(id)) {
                DOWNED.put(id, BLEEDOUT_TICKS);
                player.setSwimming(true);
                server.getPlayerManager().broadcast(Text.literal(
                        "§c[МЕДЭВАК] " + player.getName().getString()
                                + " критически ранен! Подойдите и взаимодействуйте, чтобы оказать помощь."), false);
            }
            player.setHealth(1.0f);
            player.setVelocity(Vec3d.ZERO);
            player.setSprinting(false);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 8, true, false));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 80, 4, true, false));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 80, 0, true, false));
            return false;
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient || !(player instanceof ServerPlayerEntity rescuer)
                    || !(entity instanceof ServerPlayerEntity downedPlayer)) return ActionResult.PASS;
            if (!DOWNED.containsKey(downedPlayer.getUuid()) || rescuer.getUuid().equals(downedPlayer.getUuid())) {
                return ActionResult.PASS;
            }
            if (!ProtocolState.get(rescuer.getServer()).getPhase().isActive()) return ActionResult.PASS;

            DOWNED.remove(downedPlayer.getUuid());
            downedPlayer.setHealth(Math.min(8.0f, downedPlayer.getMaxHealth()));
            downedPlayer.setSwimming(false);
            downedPlayer.removeStatusEffect(StatusEffects.SLOWNESS);
            downedPlayer.removeStatusEffect(StatusEffects.WEAKNESS);
            downedPlayer.removeStatusEffect(StatusEffects.BLINDNESS);
            downedPlayer.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 60, 1, true, false));
            rescuer.getServer().getPlayerManager().broadcast(Text.literal(
                    "§a[МЕДЭВАК] " + rescuer.getName().getString() + " стабилизировал сотрудника "
                            + downedPlayer.getName().getString() + "."), false);
            return ActionResult.SUCCESS;
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (ProtocolState.get(newPlayer.getServer()).getPhase().isActive()) {
                newPlayer.changeGameMode(GameMode.SPECTATOR);
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(PlayerInjurySystem::tick);
    }

    private static void tick(MinecraftServer server) {
        if (!ProtocolState.get(server).getPhase().isActive()) {
            for (UUID id : DOWNED.keySet()) {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(id);
                if (player != null) {
                    player.setSwimming(false);
                    player.removeStatusEffect(StatusEffects.SLOWNESS);
                    player.removeStatusEffect(StatusEffects.WEAKNESS);
                    player.removeStatusEffect(StatusEffects.BLINDNESS);
                }
            }
            DOWNED.clear();
            FINAL_DEATHS.clear();
            return;
        }

        var iterator = DOWNED.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            if (player == null || !player.isAlive()) {
                iterator.remove();
                continue;
            }

            int remaining = entry.getValue() - 1;
            if (remaining <= 0) {
                UUID id = player.getUuid();
                iterator.remove();
                FINAL_DEATHS.add(id);
                player.damage(player.getServerWorld().getDamageSources().genericKill(), 1000.0f);
                server.getPlayerManager().broadcast(Text.literal(
                        "§4[МЕДЭВАК] Сотрудник " + player.getName().getString()
                                + " скончался от полученных ран."), false);
            } else {
                entry.setValue(remaining);
                player.setVelocity(Vec3d.ZERO);
                if (remaining % 20 == 0) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 8, true, false));
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 30, 4, true, false));
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 30, 0, true, false));
                }
                if (remaining % 100 == 0) {
                    player.sendMessage(Text.literal("§c[МЕДЭВАК] Критическое состояние. До гибели: "
                            + (remaining / 20) + " сек. Позовите напарника!"), true);
                }
            }
        }
    }

    /** Remaining bleed-out ticks, or 0 when the employee is not critically wounded. */
    public static int downedTicks(java.util.UUID id) {
        return DOWNED.getOrDefault(id, 0);
    }

    public static boolean isDowned(ServerPlayerEntity player) {
        return DOWNED.containsKey(player.getUuid());
    }
}
