package ru.containmentprotocol.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import ru.containmentprotocol.expedition.FacilityTerminalSystem;

public class ContainmentProtocolClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(FacilityTerminalSystem.OPEN_TERMINAL,
                (client, handler, buf, responseSender) -> {
                    String phase = buf.readString(32);
                    int expedition = buf.readInt();
                    int difficulty = buf.readInt();
                    int threat = buf.readInt();
                    int samples = buf.readInt();
                    int quota = buf.readInt();
                    int cargo = buf.readInt();
                    int balance = buf.readInt();
                    int extractionSeconds = buf.readInt();
                    boolean powerOnline = buf.readBoolean();
                    client.execute(() -> client.setScreen(new FacilityTerminalScreen(
                            phase, expedition, difficulty, threat, samples, quota,
                            cargo, balance, extractionSeconds, powerOnline)));
                });
    }
}
