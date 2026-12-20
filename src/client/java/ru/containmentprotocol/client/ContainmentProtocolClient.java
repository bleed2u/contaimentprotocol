package ru.containmentprotocol.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import ru.containmentprotocol.operator.OperatorPanelSystem;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import ru.containmentprotocol.client.hud.HudData;
import ru.containmentprotocol.client.hud.HudRenderer;
import ru.containmentprotocol.expedition.HudSyncSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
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
import ru.containmentprotocol.client.model.GeneratedModels;
import ru.containmentprotocol.client.model.ModelLayers;
import ru.containmentprotocol.client.render.Bio09EntityRenderer;
import ru.containmentprotocol.client.render.MaskArmorRenderer;
import ru.containmentprotocol.item.ModItems;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import ru.containmentprotocol.client.render.BioParasiteEntityRenderer;
import ru.containmentprotocol.entity.ModEntities;
import ru.containmentprotocol.expedition.FacilityTerminalSystem;

public class ContainmentProtocolClient implements ClientModInitializer {
    private static int lastSel;
    private static final Logger LOGGER = LoggerFactory.getLogger("containment_protocol/client");
    private static KeyBinding operatorKey;

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.BIO_01, Bio01EntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.BIO_02, Bio02EntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.BIO_03, Bio03EntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.BIO_04, Bio04EntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.BIO_05, Bio05EntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.BIO_07, Bio07EntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.BIO_08, Bio08EntityRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(ModelLayers.BIO_01, GeneratedModels::bio_01);
        EntityModelLayerRegistry.registerModelLayer(ModelLayers.BIO_02, GeneratedModels::bio_02);
        EntityModelLayerRegistry.registerModelLayer(ModelLayers.BIO_03, GeneratedModels::bio_03);
        EntityModelLayerRegistry.registerModelLayer(ModelLayers.BIO_04, GeneratedModels::bio_04);
        EntityModelLayerRegistry.registerModelLayer(ModelLayers.BIO_05, GeneratedModels::bio_05);
        EntityModelLayerRegistry.registerModelLayer(ModelLayers.BIO_07, GeneratedModels::bio_07);
        EntityModelLayerRegistry.registerModelLayer(ModelLayers.BIO_08, GeneratedModels::bio_08);
        EntityModelLayerRegistry.registerModelLayer(ModelLayers.BIO_09, GeneratedModels::bio_09);
        EntityModelLayerRegistry.registerModelLayer(ModelLayers.PARASITE, GeneratedModels::bio_parasite);
        EntityRendererRegistry.register(ModEntities.BIO_09, Bio09EntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.BIO_PARASITE, BioParasiteEntityRenderer::new);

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
                    client.execute(() -> Immersion.open(client, terminalPos, () -> client.setScreen(new FacilityTerminalScreen(
                            terminalPos, phase, facilityProfile, expedition, difficulty, threat, samples, quota,
                            cargo, balance, extractionSeconds, powerOnline, lockdown, onlinePlayers, sampleCounts))));
                });
        EntityModelLayerRegistry.registerModelLayer(ModelLayers.MASK, GeneratedModels::protective_mask);
        EntityModelLayerRegistry.registerModelLayer(ModelLayers.UNIFORM, () -> ru.containmentprotocol.client.model.GearModels.uniform(false));
        EntityModelLayerRegistry.registerModelLayer(ModelLayers.UNIFORM_SLIM, () -> ru.containmentprotocol.client.model.GearModels.uniform(true));
        EntityModelLayerRegistry.registerModelLayer(ModelLayers.BAG, ru.containmentprotocol.client.model.GearModels::bag);
        net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof net.minecraft.client.render.entity.PlayerEntityRenderer pr) {
                helper.register(new ru.containmentprotocol.client.render.UniformFeature(pr));
            }
        });
        ArmorRenderer.register(new MaskArmorRenderer(), ModItems.PROTECTIVE_MASK);
        HudRenderer.register();
        operatorKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.containment_protocol.operator", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F8,
                "category.containment_protocol"));
        ClientPlayNetworking.registerGlobalReceiver(OperatorPanelSystem.OPEN_RESPONSE, (client, handler, buf, responseSender) -> {
            boolean allowed = buf.readBoolean();
            client.execute(() -> { if (allowed) client.setScreen(new OperatorPanelScreen()); });
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (operatorKey.wasPressed()) {
                if (client.player != null) ClientPlayNetworking.send(OperatorPanelSystem.OPEN_REQUEST, PacketByteBufs.create());
            }
        });
        CameraMotion.register();
        Viewmodel.register();
        ItemAnimations.register();
        ItemInfo.register();
        ClientPlayNetworking.registerGlobalReceiver(HudSyncSystem.HUD_SYNC,
                (client, handler, buf, responseSender) -> {
                    HudData.read(buf);
                });
        // Replace the vanilla survival inventory by the tactical one.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // three hand slots: the selected hotbar slot stays within 0..2 (scrolling wraps around)
            if (client.player != null && !client.player.isCreative() && !client.player.isSpectator()) {
                var inv = client.player.getInventory();
                if (inv.selectedSlot > 2) inv.selectedSlot = lastSel == 0 ? 2 : 0;
                lastSel = inv.selectedSlot;
            }
            if (client.player != null && client.currentScreen != null
                    && client.currentScreen.getClass() == InventoryScreen.class
                    && !client.player.isCreative() && !client.player.isSpectator()) {
                client.setScreen(null);
                BagAnimation.open(client);
            }
        });
        LOGGER.info("CONTAINMENT PROTOCOL client initialized.");
    }
}
