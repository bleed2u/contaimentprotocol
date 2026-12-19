package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;
import ru.containmentprotocol.block.ModBlocks;
import ru.containmentprotocol.data.ProtocolState;

public final class FacilityTerminalSystem {
    public static final Identifier OPEN_TERMINAL = new Identifier(ContainmentProtocol.MOD_ID, "open_terminal");
    private FacilityTerminalSystem() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!world.getBlockState(hit.getBlockPos()).isOf(ModBlocks.FACILITY_TERMINAL)) return ActionResult.PASS;
            if (world.isClient) return ActionResult.SUCCESS;
            if (!(player instanceof ServerPlayerEntity serverPlayer)) return ActionResult.PASS;
            ProtocolState state = ProtocolState.get(serverPlayer.getServer());
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeString(state.getPhase().id());
            buf.writeInt(state.getExpeditionNumber());
            buf.writeInt(state.getDifficultyLevel());
            buf.writeInt(state.getThreatLevel());
            buf.writeInt(state.getSamples().values().stream().mapToInt(Integer::intValue).sum());
            buf.writeInt(state.getQuota());
            buf.writeInt(state.getCargoValue());
            buf.writeInt(state.getTeamMoney());
            buf.writeInt(state.getExtractionTicks() / 20);
            buf.writeBoolean(state.isFacilityPowerOnline());
            ServerPlayNetworking.send(serverPlayer, OPEN_TERMINAL, buf);
            return ActionResult.SUCCESS;
        });
    }
}
