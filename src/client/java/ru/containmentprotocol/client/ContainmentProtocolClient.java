package ru.containmentprotocol.client;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ContainmentProtocolClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("containment_protocol/client");

    @Override
    public void onInitializeClient() {
        LOGGER.info("CONTAINMENT PROTOCOL client initialized.");
    }
}
