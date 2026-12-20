package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.economy.SampleRegistry;
import ru.containmentprotocol.item.ModItems;

import java.util.List;

/** Streams the mission state shown by the custom client HUD (≈ 4 times per second). */
public final class HudSyncSystem {
    public static final Identifier HUD_SYNC = new Identifier(ContainmentProtocol.MOD_ID, "hud_sync");

    private HudSyncSystem() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(HudSyncSystem::tick);
    }

    /** Value of all samples a single employee is carrying. */
    public static int carriedValue(ServerPlayerEntity player) {
        int total = 0;
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            String id = ModItems.getSampleId(stack.getItem());
            if (id == null || stack.isEmpty()) continue;
            SampleRegistry.SampleType type = SampleRegistry.get(id);
            if (type != null) total += type.value() * stack.getCount();
        }
        return total;
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % 5 != 0) return;
        ProtocolState state = ProtocolState.get(server);
        List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
        if (players.isEmpty()) return;
        for (ServerPlayerEntity viewer : players) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeString(state.getPhase().id(), 24);
            buf.writeString(state.getFacilityProfile().id(), 16);
            buf.writeInt(state.getExpeditionNumber());
            buf.writeInt(state.getQuota());
            buf.writeInt(state.getCargoValue());
            buf.writeInt(carriedValue(viewer));
            buf.writeInt(state.getTeamMoney());
            buf.writeInt(state.getThreatLevel());
            buf.writeInt(state.getExtractionTicks() / 20);
            buf.writeBoolean(state.isFacilityPowerOnline());
            buf.writeBoolean(state.isFacilityLockdown());
            buf.writeBoolean(state.isCameraSystemOnline());
            buf.writeString(state.getActiveMajorEvent(), 24);
            buf.writeInt(state.getMajorEventTicks() / 20);
            buf.writeInt(PlayerInjurySystem.downedTicks(viewer.getUuid()) / 20);
            buf.writeInt(state.getDifficultyLevel());
            buf.writeBoolean(state.isGenesisPurificationActive());
            buf.writeBoolean(state.isBossDefeated());
            buf.writeString(state.getCodeWord(), 24);
            int n = Math.min(players.size(), 8);
            buf.writeVarInt(n);
            for (int i = 0; i < n; i++) {
                ServerPlayerEntity p = players.get(i);
                buf.writeString(p.getName().getString(), 32);
                buf.writeFloat(Math.max(0f, Math.min(1f, p.getHealth() / p.getMaxHealth())));
                int st = p.isSpectator() || !p.isAlive() ? 2 : (PlayerInjurySystem.isDowned(p) ? 1 : 0);
                buf.writeByte(st);
                buf.writeInt(carriedValue(p));
            }
            ServerPlayNetworking.send(viewer, HUD_SYNC, buf);
        }
    }
}
