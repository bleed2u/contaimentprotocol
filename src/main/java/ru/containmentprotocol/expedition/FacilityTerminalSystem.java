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
            BlockPos clickedPos = hit.getBlockPos();
            BlockState clickedState = world.getBlockState(clickedPos);
            if (!clickedState.isOf(ModBlocks.FACILITY_TERMINAL)) return ActionResult.PASS;
            BlockPos terminalBase = clickedState.get(ru.containmentprotocol.block.FacilityTerminalBlock.HALF)
                    == net.minecraft.block.enums.DoubleBlockHalf.UPPER ? clickedPos.down() : clickedPos;
            if (world.isClient) return ActionResult.SUCCESS;
            if (!(player instanceof ServerPlayerEntity serverPlayer)) return ActionResult.PASS;
            sendSnapshot(serverPlayer, terminalBase);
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
            ;
            return;
        }

        MinecraftServer server = player.getServer();
        if (server == null) return;
        ProtocolState state = ProtocolState.get(server);
        if (action.startsWith("buy_")) {
            String equipment = switch (action) {
                case "buy_flashlight" -> "flashlight";
                case "buy_medkit" -> "medkit";
                case "buy_motion_detector" -> "motion_detector";
                case "buy_protective_mask" -> "protective_mask";
                case "buy_suppression_device" -> "suppression_device";
                case "buy_noise_lure" -> "noise_lure";
                case "buy_reinforced_container" -> "reinforced_container";
                case "buy_field_scanner" -> "field_scanner";
                case "buy_access_card_1" -> "access_card_1";
                case "buy_access_card_2" -> "access_card_2";
                case "buy_access_card_3" -> "access_card_3";
                default -> null;
            };
            if (equipment != null) server.getCommandManager().executeWithPrefix(
                    player.getCommandSource().withSilent(), "arsenal buy " + equipment);
            return;
        }
        if (action.equals("upgrade_bleedout") || action.equals("upgrade_carry")) {
            server.getCommandManager().executeWithPrefix(player.getCommandSource(), "base upgrade " + action.substring(8));
            sendSnapshot(player, pos);
            return;
        }
        if (action.equals("profile_next")) {
            if (!state.getPhase().isActive()) {
                FacilityProfile[] all = FacilityProfile.values();
                state.setFacilityProfile(all[(state.getFacilityProfile().ordinal() + 1) % all.length]);
            }
            sendSnapshot(player, pos);
            return;
        }
        if (action.equals("deliver")) {
            ru.containmentprotocol.world.ExpeditionFlow.deliver(server, player);
            sendSnapshot(player, pos);
            return;
        }
        switch (action) {
            case "start" -> {
                if (state.getPhase().isActive()) {
                    ;
                } else {
                    ru.containmentprotocol.world.ExpeditionFlow.launch(server, player);
                    server.getPlayerManager();
                }
            }
            case "explore" -> {
                if (state.getPhase() == ExpeditionPhase.DEPLOYMENT) {
                    state.beginExploration();
                    server.getPlayerManager();
                } else {}
            }
            case "extract" -> {
                if (state.getPhase() == ExpeditionPhase.EXPLORATION) {
                    int collected = ru.containmentprotocol.world.ExpeditionFlow.isLevelActive() ? 0 : state.collectPlayerInventories(server);
                    state.beginExtraction();
                    server.getPlayerManager();
                } else {}
            }
            case "power" -> {
                if (!state.getActiveMajorEvent().isEmpty() && !state.getActiveMajorEvent().equals("power_outage")) {
                    ;
                } else if (state.getPhase() == ExpeditionPhase.EXPLORATION) {
                    boolean online = !state.isFacilityPowerOnline();
                    state.setFacilityPowerOnline(online);
                    server.getPlayerManager();
                } else {}
            }
            case "lockdown" -> {
                if (!state.getActiveMajorEvent().isEmpty() && !state.getActiveMajorEvent().equals("lockdown")) {
                    ;
                } else if (state.getPhase() != ExpeditionPhase.EXPLORATION || !state.isFacilityPowerOnline()) {
                    ;
                } else {
                    boolean active = !state.isFacilityLockdown();
                    state.setFacilityLockdown(active);
                    if (active) closeSecuredDoors(server, state);
                    server.getPlayerManager();
                }
            }
            case "difficulty_down", "difficulty_up" -> {
                if (state.getPhase().isActive()) {
                    ;
                } else {
                    int delta = "difficulty_up".equals(action) ? 1 : -1;
                    state.setDifficultyLevel(state.getDifficultyLevel() + delta);
                    server.getPlayerManager();
                }
            }
            case "refresh" -> { }
            default -> {}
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
