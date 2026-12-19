package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import ru.containmentprotocol.block.FacilityEmergencyLightBlock;
import ru.containmentprotocol.block.ModBlocks;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.entity.Bio01Entity;
import ru.containmentprotocol.entity.Bio02Entity;
import ru.containmentprotocol.entity.Bio03Entity;
import ru.containmentprotocol.expedition.ExpeditionPhase;

import java.util.List;

public final class FacilityAtmosphereSystem {
    private static int ambientTicks = 1800;
    private static int lightSyncTicks;

    private FacilityAtmosphereSystem() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!world.getBlockState(hit.getBlockPos()).isOf(ModBlocks.FACILITY_CAMERA)) return ActionResult.PASS;
            if (world.isClient) return ActionResult.SUCCESS;
            if (!(player instanceof ServerPlayerEntity operator)) return ActionResult.PASS;

            ProtocolState state = ProtocolState.get(operator.getServer());
            if (!state.isCameraSystemOnline()) {
                operator.sendMessage(Text.literal("§c[SECURITY CAMERA] Система наблюдения отключена."), true);
                return ActionResult.SUCCESS;
            }
            BlockPos camera = hit.getBlockPos();
            Box view = new Box(camera).expand(32.0, 16.0, 32.0);
            List<ServerPlayerEntity> personnel = operator.getServerWorld().getPlayers(p ->
                    !p.isSpectator() && p.getBoundingBox().intersects(view));
            List<HostileEntity> bio = operator.getServerWorld().getEntitiesByClass(
                    HostileEntity.class, view, FacilityAtmosphereSystem::isBio);
            operator.sendMessage(Text.literal("§b[SECURITY CAMERA] §fКамера " + camera.toShortString()), false);
            operator.sendMessage(Text.literal("§7Персонал в секторе: §f" + personnel.size()
                    + " §8| §cBIO-контакты: §f" + bio.size()), false);
            for (ServerPlayerEntity member : personnel) {
                operator.sendMessage(Text.literal("§8• §f" + member.getName().getString()
                        + " §7— " + member.getBlockPos().toShortString()), false);
            }
            if (!bio.isEmpty()) {
                operator.sendMessage(Text.literal("§4ВНИМАНИЕ: биологические сигнатуры обнаружены."), false);
                operator.getServerWorld().spawnParticles(ParticleTypes.ELECTRIC_SPARK,
                        camera.getX() + 0.5, camera.getY() + 0.7, camera.getZ() + 0.5,
                        8, 0.2, 0.2, 0.2, 0.01);
            } else {
                operator.sendMessage(Text.literal("§aСектор чист. Активных BIO-сигнатур не обнаружено."), false);
            }
            operator.getServerWorld().playSound(null, camera, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),
                    SoundCategory.BLOCKS, 0.45f, 1.8f);
            return ActionResult.SUCCESS;
        });
        ServerTickEvents.END_SERVER_TICK.register(FacilityAtmosphereSystem::tick);
    }

    private static void tick(MinecraftServer server) {
        ProtocolState state = ProtocolState.get(server);
        if (state.getPhase() != ExpeditionPhase.EXPLORATION) {
            ambientTicks = 1800;
            lightSyncTicks = 0;
            return;
        }

        if (++lightSyncTicks >= 40) {
            lightSyncTicks = 0;
            syncEmergencyLights(server, !state.isFacilityPowerOnline());
        }

        if (--ambientTicks > 0) return;
        int level = state.getDifficultyLevel();
        int threat = state.getThreatLevel();
        ambientTicks = 1800 + server.getOverworld().getRandom().nextInt(1801);
        if (threat < 10 && level < 3) return;

        int event = server.getOverworld().getRandom().nextInt(4);
        String message;
        float pitch;
        switch (event) {
            case 0 -> {
                message = "§8[СИСТЕМА] В вентиляции зафиксирован посторонний шум.";
                pitch = 0.55f;
            }
            case 1 -> {
                message = "§8[СИСТЕМА] Радиоканал кратковременно потерял связь.";
                pitch = 0.75f;
            }
            case 2 -> {
                message = "§8[СИСТЕМА] Датчики движения передали нестабильный сигнал.";
                pitch = 0.45f;
            }
            default -> {
                message = "§8[СИСТЕМА] Зафиксировано изменение давления в одном из секторов.";
                pitch = 0.65f;
            }
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (player.isSpectator() || player.isDead()) continue;
            player.sendMessage(Text.literal(message), true);
            player.getServerWorld().playSound(null, player.getBlockPos(),
                    SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.AMBIENT, 0.55f, pitch);
        }
    }

    private static void syncEmergencyLights(MinecraftServer server, boolean emergency) {
        for (ServerWorld world : server.getWorlds()) {
            for (ServerPlayerEntity player : world.getPlayers()) {
                BlockPos center = player.getBlockPos();
                for (BlockPos pos : BlockPos.iterate(
                        center.getX() - 12, center.getY() - 5, center.getZ() - 12,
                        center.getX() + 12, center.getY() + 5, center.getZ() + 12)) {
                    BlockState state = world.getBlockState(pos);
                    if (!state.isOf(ModBlocks.EMERGENCY_LIGHT)) continue;
                    if (state.get(FacilityEmergencyLightBlock.EMERGENCY) != emergency) {
                        world.setBlockState(pos, state.with(FacilityEmergencyLightBlock.EMERGENCY, emergency), 3);
                    }
                }
            }
        }
    }

    private static boolean isBio(HostileEntity entity) {
        return entity instanceof Bio01Entity || entity instanceof Bio02Entity || entity instanceof Bio03Entity;
    }
}