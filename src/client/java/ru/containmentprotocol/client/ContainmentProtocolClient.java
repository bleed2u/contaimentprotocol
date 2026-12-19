package ru.containmentprotocol.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.util.math.BlockPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.containmentprotocol.client.render.Bio01EntityRenderer;
import ru.containmentprotocol.client.render.Bio02EntityRenderer;
import ru.containmentprotocol.client.render.Bio03EntityRenderer;
import ru.containmentprotocol.client.render.Bio04EntityRenderer;
import ru.containmentprotocol.client.render.Bio05EntityRenderer;
import ru.containmentprotocol.client.render.Bio07EntityRenderer;
import ru.containmentprotocol.client.render.Bio08EntityRenderer;
import ru.containmentprotocol.client.render.BioParasiteRenderer;
import ru.containmentprotocol.entity.ModEntities;
import ru.containmentprotocol.expedition.FacilityTerminalSystem;

public class ContainmentProtocolClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("containment_protocol/client");

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.BIO_01, Bio01EntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.BIO_02, Bio02EntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.BIO_03, Bio03EntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.BIO_04, Bio04EntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.BIO_05, Bio05EntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.BIO_07, Bio07EntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.BIO_08, Bio08EntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.BIO_PARASITE, BioParasiteRenderer::new);

        ClientPlayNetworking.registerGlobalReceiver(FacilityTerminalSystem.OPEN_TERMINAL,
                (client, handler, buf, responseSender) -> {
                    BlockPos terminalPos = buf.readBlockPos();
                    String phase = buf.readString(32);
                    String facilityProfile = buf.readString(32);
                    int expedition = buf.readInt();
                    int difficulty = buf.readInt();
                    int threat = buf.readInt();
                    int samples = buf.readInt();
                    int quota = buf.readInt();
                    int cargo = buf.readInt();
                    int balance = buf.readInt();
                    int extractionSeconds = buf.readInt();
                    boolean powerOnline = buf.readBoolean();
                    boolean lockdown = buf.readBoolean();
                    int onlinePlayers = buf.readInt();
                    int[] sampleCounts = new int[6];
                    for (int i = 0; i < sampleCounts.length; i++) sampleCounts[i] = buf.readInt();
                    client.execute(() -> client.setScreen(new FacilityTerminalScreen(
                            terminalPos, phase, facilityProfile, expedition, difficulty, threat, samples, quota,
                            cargo, balance, extractionSeconds, powerOnline, lockdown, onlinePlayers, sampleCounts)));
                });
        LOGGER.info("CONTAINMENT PROTOCOL client initialized.");
    }
}
