package ru.containmentprotocol.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.containmentprotocol.client.render.Bio01EntityRenderer;
import ru.containmentprotocol.entity.ModEntities;

public class ContainmentProtocolClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("containment_protocol/client");

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.BIO_01, Bio01EntityRenderer::new);
        LOGGER.info("CONTAINMENT PROTOCOL client initialized.");
    }
}
