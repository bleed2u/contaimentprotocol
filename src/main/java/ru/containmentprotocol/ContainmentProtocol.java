package ru.containmentprotocol;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.containmentprotocol.command.ModCommands;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.item.ModItems;
import ru.containmentprotocol.block.ModBlocks;
import ru.containmentprotocol.entity.ModEntities;
import ru.containmentprotocol.entity.EnemyDirector;
import ru.containmentprotocol.entity.BioAlertSystem;
import ru.containmentprotocol.expedition.ExpeditionPhase;
import ru.containmentprotocol.expedition.FacilityAlertSystem;
import ru.containmentprotocol.expedition.FacilityPowerSystem;
import ru.containmentprotocol.expedition.FacilityAccessSystem;
import ru.containmentprotocol.expedition.FacilityTerminalSystem;
import ru.containmentprotocol.expedition.FacilityAtmosphereSystem;
import ru.containmentprotocol.expedition.FacilityEmergencySystem;
import ru.containmentprotocol.expedition.FieldEquipmentSystem;
import ru.containmentprotocol.expedition.PlayerInjurySystem;
import ru.containmentprotocol.expedition.NoiseLureSystem;
import ru.containmentprotocol.expedition.GenesisPurificationSystem;
import ru.containmentprotocol.expedition.FlashlightSystem;
import ru.containmentprotocol.expedition.HudSyncSystem;
import ru.containmentprotocol.loot.SampleLootSystem;

public class ContainmentProtocol implements ModInitializer {
    private final EnemyDirector enemyDirector = new EnemyDirector();
    private final BioAlertSystem bioAlertSystem = new BioAlertSystem();
    private final FacilityAlertSystem facilityAlertSystem = new FacilityAlertSystem();
    public static final String MOD_ID = "containment_protocol";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModBlocks.register();
        ModItems.register();
        ModEntities.register();
        SampleLootSystem.register();
        FacilityPowerSystem.register();
        FacilityAccessSystem.register();
        FacilityTerminalSystem.register();
        FacilityAtmosphereSystem.register();
        FacilityEmergencySystem.register();
        FieldEquipmentSystem.register();
        PlayerInjurySystem.register();
        NoiseLureSystem.register();
        GenesisPurificationSystem.register();
        FlashlightSystem.register();
        HudSyncSystem.register();
        ru.containmentprotocol.inventory.GridRules.register();
        ru.containmentprotocol.expedition.CarrySystem.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                ModCommands.register(dispatcher));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            ProtocolState state = ProtocolState.get(server);
            LOGGER.info("CONTAINMENT PROTOCOL initialized. Phase: {}", state.getPhase().id());
        });
        ServerTickEvents.END_SERVER_TICK.register(this::tickServer);
        LOGGER.info("CONTAINMENT PROTOCOL v0.28.0 visual overhaul loaded.");
    }

    private void tickServer(MinecraftServer server) {
        ProtocolState state = ProtocolState.get(server);

        // The director must tick independently of the expedition HUD/timer.
        // It internally handles phase transitions and spawn scheduling.
        enemyDirector.tick(server);

        if (state.getPhase() == ExpeditionPhase.EXPLORATION) {
            bioAlertSystem.tick(server);
            facilityAlertSystem.tick(server);
        }

        if (state.getPhase() == ExpeditionPhase.EXPLORATION
                || state.getPhase() == ExpeditionPhase.EXTRACTION) {
            boolean hasParticipants = !server.getPlayerManager().getPlayerList().isEmpty();
            boolean hasLivingParticipant = false;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (!player.isSpectator() && player.isAlive()) {
                    hasLivingParticipant = true;
                    break;
                }
            }
            if (hasParticipants && !hasLivingParticipant) {
                state.failExpedition();
                server.getPlayerManager().broadcast(Text.literal(
                        "§4[CONTAINMENT] КОМАНДА УНИЧТОЖЕНА. Экспедиция провалена, собранные образцы потеряны."), false);
                return;
            }
        }

        if (state.getPhase().isActive()) {
            boolean extractionComplete = state.tickExpedition();
            if (extractionComplete) {
                state.completeExtraction();
                for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                    player.sendMessage(Text.literal(state.isQuotaMet()
                            ? "§a[CP] КВОТА ВЫПОЛНЕНА! Выплата: $" + state.getLastPayout()
                            : "§c[CP] КВОТА НЕ ВЫПОЛНЕНА. Выплата за груз: $" + state.getLastPayout()), false);
                    player.sendMessage(Text.literal("§6[CP] Командный баланс: $" + state.getTeamMoney()), false);
                }
            }
            if (state.getExpeditionTicks() % 20 == 0) {
                for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                    player.sendMessage(Text.literal(state.getHudLine()), true);
                }
            }
        }
    }
}
