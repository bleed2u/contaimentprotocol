package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.entity.ModEntities;
import ru.containmentprotocol.item.ModItems;

import java.util.List;

public final class FacilityEmergencySystem {
    private static int eventCheckTicks = 1200;
    private static int effectTicks;

    private FacilityEmergencySystem() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(FacilityEmergencySystem::tick);
    }

    private static void tick(MinecraftServer server) {
        ProtocolState state = ProtocolState.get(server);
        if (state.getPhase() != ExpeditionPhase.EXPLORATION) {
            eventCheckTicks = 1200;
            effectTicks = 0;
            return;
        }

        String active = state.getActiveMajorEvent();
        if (!active.isEmpty()) {
            tickActiveEvent(server, state, active);
            return;
        }

        if (state.isFacilityLockdown() || !state.isFacilityPowerOnline()) return;
        if (--eventCheckTicks > 0) return;
        // The chance of a major incident rises the longer the team remains inside.
        double timePressure = Math.min(0.12, state.getExpeditionTicks() / 24000.0 * 0.12);
        double chance = 0.035 + timePressure + state.getThreatLevel() / 1000.0;
        eventCheckTicks = 1200;
        if (server.getOverworld().getRandom().nextDouble() >= chance) return;

        int event = server.getOverworld().getRandom().nextInt(5);
        switch (event) {
            case 0 -> startPowerOutage(server, state);
            case 1 -> startLockdown(server, state);
            case 2 -> startGasLeak(server, state);
            case 3 -> startContainmentBreach(server, state);
            default -> startCameraFailure(server, state);
        }
    }

    private static void tickActiveEvent(MinecraftServer server, ProtocolState state, String event) {
        switch (event) {
            case "power_outage" -> {
                if (state.isFacilityPowerOnline()) finish(server, state, "Питание восстановлено. Авария завершена.");
            }
            case "lockdown" -> {
                if (!state.isFacilityLockdown()) finish(server, state, "Блокировка комплекса снята.");
            }
            case "gas_leak" -> {
                if (++effectTicks >= 40) {
                    effectTicks = 0;
                    for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                        if (player.isSpectator() || !player.isAlive() || FieldEquipmentSystem.isWearingProtectiveMask(player)) continue;
                        player.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                                net.minecraft.entity.effect.StatusEffects.POISON, 60, 0, true, true));
                        player.sendMessage(Text.literal("§2[ГАЗ] Обнаружена токсичная среда! Требуется защитная маска."), true);
                    }
                }
                state.tickMajorEvent();
                if (state.getActiveMajorEvent().isEmpty()) finish(server, state, "Газовая утечка локализована.");
            }
            case "camera_failure" -> {
                state.tickMajorEvent();
                if (state.getActiveMajorEvent().isEmpty()) {
                    state.setCameraSystemOnline(true);
                    finish(server, state, "Система наблюдения восстановлена.");
                }
            }
            default -> state.clearMajorEvent();
        }
    }

    private static void startPowerOutage(MinecraftServer server, ProtocolState state) {
        state.beginMajorEvent("power_outage", 0);
        state.setFacilityPowerOnline(false);
        announce(server, "§4[АВАРИЯ] ОТКАЗ ЭЛЕКТРОПИТАНИЯ. Аварийное освещение активировано. Восстановите питание вручную.");
    }

    private static void startLockdown(MinecraftServer server, ProtocolState state) {
        state.beginMajorEvent("lockdown", 0);
        state.setFacilityLockdown(true);
        closeSecuredDoors(server, state);
        announce(server, "§4[СИСТЕМА СОДЕРЖАНИЯ] АВТОМАТИЧЕСКАЯ БЛОКИРОВКА. Защищённые двери закрыты.");
    }

    private static void startGasLeak(MinecraftServer server, ProtocolState state) {
        effectTicks = 0;
        state.beginMajorEvent("gas_leak", 400);
        announce(server, "§2[АВАРИЯ] УТЕЧКА ГАЗА. В секторе обнаружена токсичная среда. Используйте защитные маски.");
    }

    private static void startContainmentBreach(MinecraftServer server, ProtocolState state) {
        ServerPlayerEntity target = server.getPlayerManager().getPlayerList().stream()
                .filter(p -> !p.isSpectator() && p.isAlive()).findFirst().orElse(null);
        if (target != null) {
            ServerWorld world = target.getServerWorld();
            Entity entity = switch (state.getFacilityProfile()) {
                case BIOS -> ModEntities.BIO_01.create(world);
                case GENESIS -> ModEntities.BIO_03.create(world);
                case MEDEA, ZERO -> ModEntities.BIO_02.create(world);
            };
            if (entity != null) {
                BlockPos origin = target.getBlockPos();
                boolean placed = false;
                for (int i = 0; i < 24 && !placed; i++) {
                    Direction direction = Direction.fromHorizontal(world.getRandom().nextInt(4));
                    BlockPos pos = origin.offset(direction, 12 + world.getRandom().nextInt(8));
                    BlockPos floor = pos.down();
                    if (!world.isChunkLoaded(pos) || !world.getBlockState(floor).isSolidBlock(world, floor)
                            || !world.getBlockState(pos).isAir() || !world.getBlockState(pos.up()).isAir()) continue;
                    entity.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                            world.getRandom().nextFloat() * 360.0f, 0.0f);
                    if (world.spawnEntity(entity)) placed = true;
                }
            }
        }
        state.beginMajorEvent("containment_breach", 1);
        announce(server, "§4[НАРУШЕНИЕ СОДЕРЖАНИЯ] Одна из камер открылась. Зафиксировано перемещение биологического объекта.");
        state.clearMajorEvent();
    }

    private static void startCameraFailure(MinecraftServer server, ProtocolState state) {
        state.beginMajorEvent("camera_failure", 600);
        state.setCameraSystemOnline(false);
        announce(server, "§c[СБОЙ НАБЛЮДЕНИЯ] Камеры безопасности отключены. Система восстановит связь автоматически.");
    }

    private static void closeSecuredDoors(MinecraftServer server, ProtocolState state) {
        for (ServerWorld world : server.getWorlds()) {
            for (long packed : state.getSecuredDoors().keySet()) {
                closeDoor(world, BlockPos.fromLong(packed));
            }
            // Custom containment doors are secured by their own level and do not
            // require command registration. Close those near active personnel too.
            for (ServerPlayerEntity player : world.getPlayers()) {
                BlockPos center = player.getBlockPos();
                for (BlockPos pos : BlockPos.iterate(center.add(-32, -8, -32), center.add(32, 8, 32))) {
                    if (world.getBlockState(pos).isOf(ru.containmentprotocol.block.ModBlocks.CONTAINMENT_DOOR_1)
                            || world.getBlockState(pos).isOf(ru.containmentprotocol.block.ModBlocks.CONTAINMENT_DOOR_2)
                            || world.getBlockState(pos).isOf(ru.containmentprotocol.block.ModBlocks.CONTAINMENT_DOOR_3)) {
                        closeDoor(world, pos);
                    }
                }
            }
        }
    }

    private static void closeDoor(ServerWorld world, BlockPos pos) {
        if (!world.isChunkLoaded(pos)) return;
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock)) return;
        BlockPos lower = state.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.down() : pos;
        BlockState lowerState = world.getBlockState(lower);
        BlockState upperState = world.getBlockState(lower.up());
        if (lowerState.getBlock() instanceof DoorBlock && lowerState.get(DoorBlock.OPEN)) {
            world.setBlockState(lower, lowerState.with(DoorBlock.OPEN, false), 3);
        }
        if (upperState.getBlock() instanceof DoorBlock && upperState.get(DoorBlock.OPEN)) {
            world.setBlockState(lower.up(), upperState.with(DoorBlock.OPEN, false), 3);
        }
    }

    private static void finish(MinecraftServer server, ProtocolState state, String message) {
        state.clearMajorEvent();
        effectTicks = 0;
        announce(server, "§a[СИСТЕМА] " + message);
    }

    private static void announce(MinecraftServer server, String message) {
        server.getPlayerManager().broadcast(Text.literal(message), false);
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!player.isSpectator()) player.getServerWorld().playSound(null, player.getBlockPos(),
                    SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.AMBIENT, 0.8f, 0.55f);
        }
    }
}
