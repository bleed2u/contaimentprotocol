package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import ru.containmentprotocol.ContainmentProtocol;
import ru.containmentprotocol.block.ModBlocks;
import ru.containmentprotocol.data.ProtocolState;

public final class FacilityTerminalSystem {
    public static final Identifier OPEN_TERMINAL = new Identifier(ContainmentProtocol.MOD_ID, "open_terminal");
    public static final Identifier TERMINAL_ACTION = new Identifier(ContainmentProtocol.MOD_ID, "terminal_action");

    private FacilityTerminalSystem() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!world.getBlockState(hit.getBlockPos()).isOf(ModBlocks.FACILITY_TERMINAL)) return ActionResult.PASS;
            if (world.isClient) return ActionResult.SUCCESS;
            if (!(player instanceof ServerPlayerEntity serverPlayer)) return ActionResult.PASS;
            sendSnapshot(serverPlayer, hit.getBlockPos());
            return ActionResult.SUCCESS;
        });

        ServerPlayNetworking.registerGlobalReceiver(TERMINAL_ACTION,
                (server, player, handler, buf, responseSender) -> {
                    BlockPos terminalPos = buf.readBlockPos();
                    String action = buf.readString(32);
                    server.execute(() -> handleAction(player, terminalPos, action));
                });
    }

    private static void handleAction(ServerPlayerEntity player, BlockPos pos, String action) {
        if (!player.getServerWorld().isChunkLoaded(pos)
                || !player.getServerWorld().getBlockState(pos).isOf(ModBlocks.FACILITY_TERMINAL)
                || player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) {
            player.sendMessage(Text.literal("§c[CP] Терминал недоступен: подойди ближе."), true);
            return;
        }

        MinecraftServer server = player.getServer();
        if (server == null) return;
        ProtocolState state = ProtocolState.get(server);
        switch (action) {
            case "start" -> {
                if (state.getPhase().isActive()) {
                    player.sendMessage(Text.literal("§c[CP] Экспедиция уже активна."), true);
                } else {
                    state.startExpedition();
                    server.getPlayerManager().broadcast(Text.literal("§c[CP] Экспедиция №"
                            + state.getExpeditionNumber() + " запущена через терминал."), false);
                }
            }
            case "explore" -> {
                if (state.getPhase() == ExpeditionPhase.DEPLOYMENT) {
                    state.beginExploration();
                    server.getPlayerManager().broadcast(Text.literal("§c[CP] Исследование комплекса началось."), false);
                } else player.sendMessage(Text.literal("§c[CP] Сейчас нельзя начать исследование."), true);
            }
            case "extract" -> {
                if (state.getPhase() == ExpeditionPhase.EXPLORATION) {
                    int collected = state.collectPlayerInventories(server);
                    state.beginExtraction();
                    server.getPlayerManager().broadcast(Text.literal("§e[CP] ЭВАКУАЦИЯ НАЧАЛАСЬ! "
                            + "В общий груз передано образцов: " + collected + "."), false);
                } else player.sendMessage(Text.literal("§c[CP] Эвакуация сейчас недоступна."), true);
            }
            case "power" -> {
                if (!state.getActiveMajorEvent().isEmpty() && !state.getActiveMajorEvent().equals("power_outage")) {
                    player.sendMessage(Text.literal("§c[CP] Нельзя менять питание во время другого аварийного события."), true);
                } else if (state.getPhase() == ExpeditionPhase.EXPLORATION) {
                    boolean online = !state.isFacilityPowerOnline();
                    state.setFacilityPowerOnline(online);
                    server.getPlayerManager().broadcast(Text.literal(online
                            ? "§a[CP] ПИТАНИЕ ВОССТАНОВЛЕНО ЧЕРЕЗ ТЕРМИНАЛ."
                            : "§4[CP] АВАРИЯ ПИТАНИЯ: СИСТЕМЫ КОМПЛЕКСА ОТКЛЮЧЕНЫ."), false);
                } else player.sendMessage(Text.literal("§7[CP] Управление питанием доступно во время исследования."), true);
            }
            case "lockdown" -> {
                if (!state.getActiveMajorEvent().isEmpty() && !state.getActiveMajorEvent().equals("lockdown")) {
                    player.sendMessage(Text.literal("§c[CP] Нельзя менять блокировку во время другого аварийного события."), true);
                } else if (state.getPhase() != ExpeditionPhase.EXPLORATION || !state.isFacilityPowerOnline()) {
                    player.sendMessage(Text.literal("§c[CP] Блокировка доступна во время исследования при наличии питания."), true);
                } else {
                    boolean active = !state.isFacilityLockdown();
                    state.setFacilityLockdown(active);
                    if (active) closeSecuredDoors(server, state);
                    server.getPlayerManager().broadcast(Text.literal(active
                            ? "§4[CONTAINMENT] ПРОТОКОЛ БЛОКИРОВКИ АКТИВИРОВАН. Защищённые двери закрыты для всех."
                            : "§a[CONTAINMENT] ПРОТОКОЛ БЛОКИРОВКИ СНЯТ."), false);
                }
            }
            case "difficulty_down", "difficulty_up" -> {
                if (state.getPhase().isActive()) {
                    player.sendMessage(Text.literal("§c[CP] Сложность нельзя менять во время активной экспедиции."), true);
                } else {
                    int delta = "difficulty_up".equals(action) ? 1 : -1;
                    state.setDifficultyLevel(state.getDifficultyLevel() + delta);
                    server.getPlayerManager().broadcast(Text.literal("§e[CP] Уровень сложности установлен: "
                            + state.getDifficultyLevel() + " / 10."), false);
                }
            }
            case "refresh" -> { }
            default -> player.sendMessage(Text.literal("§c[CP] Неизвестная команда терминала."), true);
        }
        sendSnapshot(player, pos);
    }

    private static void closeSecuredDoors(MinecraftServer server, ProtocolState state) {
        for (ServerWorld world : server.getWorlds()) {
            for (long packedPos : state.getSecuredDoors().keySet()) {
                closeDoor(world, BlockPos.fromLong(packedPos));
            }
            for (ServerPlayerEntity player : world.getPlayers()) {
                BlockPos center = player.getBlockPos();
                for (BlockPos pos : BlockPos.iterate(center.add(-32, -8, -32), center.add(32, 8, 32))) {
                    if (world.getBlockState(pos).isOf(ModBlocks.CONTAINMENT_DOOR_1)
                            || world.getBlockState(pos).isOf(ModBlocks.CONTAINMENT_DOOR_2)
                            || world.getBlockState(pos).isOf(ModBlocks.CONTAINMENT_DOOR_3)) {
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
        BlockPos lower = state.get(DoorBlock.HALF) == net.minecraft.block.enums.DoubleBlockHalf.UPPER ? pos.down() : pos;
        BlockState lowerState = world.getBlockState(lower);
        BlockState upperState = world.getBlockState(lower.up());
        if (lowerState.getBlock() instanceof DoorBlock && lowerState.get(DoorBlock.OPEN)) {
            world.setBlockState(lower, lowerState.with(DoorBlock.OPEN, false), 3);
        }
        if (upperState.getBlock() instanceof DoorBlock && upperState.get(DoorBlock.OPEN)) {
            world.setBlockState(lower.up(), upperState.with(DoorBlock.OPEN, false), 3);
        }
    }

    private static void sendSnapshot(ServerPlayerEntity player, BlockPos pos) {
        ProtocolState state = ProtocolState.get(player.getServer());
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBlockPos(pos);
        buf.writeString(state.getPhase().id());
        buf.writeString(state.getFacilityProfile().id());
        buf.writeInt(state.getExpeditionNumber());
        buf.writeInt(state.getDifficultyLevel());
        buf.writeInt(state.getThreatLevel());
        buf.writeInt(state.getSamples().values().stream().mapToInt(Integer::intValue).sum());
        buf.writeInt(state.getQuota());
        buf.writeInt(state.getCargoValue());
        buf.writeInt(state.getTeamMoney());
        buf.writeInt(state.getExtractionTicks() / 20);
        buf.writeBoolean(state.isFacilityPowerOnline());
        buf.writeBoolean(state.isFacilityLockdown());
        buf.writeInt(player.getServer().getPlayerManager().getPlayerList().size());
        String[] sampleIds = {"tissue", "blood", "parasite", "organ", "infected_core", "primary_culture"};
        for (String id : sampleIds) buf.writeInt(state.getSamples().getOrDefault(id, 0));
        ServerPlayNetworking.send(player, OPEN_TERMINAL, buf);
    }
}
