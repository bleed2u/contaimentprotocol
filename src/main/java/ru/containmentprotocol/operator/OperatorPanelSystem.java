package ru.containmentprotocol.operator;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import ru.containmentprotocol.entity.ModEntities;
import ru.containmentprotocol.item.ModItems;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;

import java.util.Map;

/** Server-authoritative operator controls. Every action is permission checked and whitelisted. */
public final class OperatorPanelSystem {
    public static final Identifier OPEN_REQUEST = new Identifier(ContainmentProtocol.MOD_ID, "operator_open");
    public static final Identifier OPEN_RESPONSE = new Identifier(ContainmentProtocol.MOD_ID, "operator_open_result");
    public static final Identifier ACTION = new Identifier(ContainmentProtocol.MOD_ID, "operator_action");

    private static final Map<String, String> ACTIONS = Map.ofEntries(
            Map.entry("exp_start", "cp start"),
            Map.entry("exp_explore", "cp explore"),
            Map.entry("exp_extract", "cp extract"),
            Map.entry("exp_reset", "cp reset"),
            Map.entry("facility_bios", "cp facility set bios"),
            Map.entry("facility_genesis", "cp facility set genesis"),
            Map.entry("power_on", "cp power restore"),
            Map.entry("power_off", "cp power cut"),
            Map.entry("loot_place", "cp loot place"),
            Map.entry("bio_profile_spawn", "cp bio spawn"),
            Map.entry("sample_sell", "cp sample sell"),
            Map.entry("buy_flashlight", "arsenal buy flashlight"),
            Map.entry("buy_medkit", "arsenal buy medkit"),
            Map.entry("buy_motion_detector", "arsenal buy motion_detector"),
            Map.entry("buy_protective_mask", "arsenal buy protective_mask"),
            Map.entry("buy_suppression_device", "arsenal buy suppression_device"),
            Map.entry("buy_noise_lure", "arsenal buy noise_lure"),
            Map.entry("buy_reinforced_container", "arsenal buy reinforced_container"),
            Map.entry("buy_field_scanner", "arsenal buy field_scanner"),
            Map.entry("buy_access_card_1", "arsenal buy access_card_1"),
            Map.entry("buy_access_card_2", "arsenal buy access_card_2"),
            Map.entry("buy_access_card_3", "arsenal buy access_card_3"),
            Map.entry("money_add_1000", "cp money add 1000"),
            Map.entry("money_add_5000", "cp money add 5000"),
            Map.entry("money_set_10000", "cp money set 10000"),
            Map.entry("quota_1500", "cp quota set 1500"),
            Map.entry("quota_3000", "cp quota set 3000"),
            Map.entry("quota_5000", "cp quota set 5000"),
            Map.entry("quota_8000", "cp quota set 8000"),
            Map.entry("quota_12000", "cp quota set 12000"),
    );


    private static boolean spawnBio(ServerPlayerEntity player, String action) {
        var world = player.getServerWorld();
        Entity entity = switch (action) {
            case "spawn_bio_01" -> ModEntities.BIO_01.create(world);
            case "spawn_bio_02" -> ModEntities.BIO_02.create(world);
            case "spawn_bio_03" -> ModEntities.BIO_03.create(world);
            case "spawn_bio_04" -> ModEntities.BIO_04.create(world);
            case "spawn_bio_05" -> ModEntities.BIO_05.create(world);
            case "spawn_bio_07" -> ModEntities.BIO_07.create(world);
            case "spawn_bio_08" -> ModEntities.BIO_08.create(world);
            case "spawn_parasite" -> ModEntities.BIO_PARASITE.create(world);
            default -> null;
        };
        if (entity == null) return false;
        Direction facing = player.getHorizontalFacing();
        BlockPos pos = player.getBlockPos().offset(facing, 2);
        entity.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYaw(), 0.0f);
        if (entity instanceof net.minecraft.entity.mob.MobEntity mob) mob.setPersistent();
        world.spawnEntity(entity);
        return true;
    }

    private static boolean giveSample(ServerPlayerEntity player, String action) {
        String id = switch (action) {
            case "sample_tissue" -> "tissue";
            case "sample_blood" -> "blood";
            case "sample_parasite" -> "parasite";
            case "sample_organ" -> "organ";
            case "sample_core" -> "infected_core";
            case "sample_culture" -> "primary_culture";
            case "sample_reactor" -> "reactor";
            default -> null;
        };
        if (id == null) return false;
        Item item = ModItems.getSampleItem(id);
        if (item != null) {
            ItemStack stack = new ItemStack(item);
            if (!player.getInventory().insertStack(stack)) player.dropItem(stack, false);
        }
        return true;
    }

    private OperatorPanelSystem() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(OPEN_REQUEST, (server, player, handler, buf, responseSender) ->
                server.execute(() -> {
                    PacketByteBuf response = PacketByteBufs.create();
                    response.writeBoolean(server.getPlayerManager().isOperator(player.getGameProfile()));
                    ServerPlayNetworking.send(player, OPEN_RESPONSE, response);
                }));

        ServerPlayNetworking.registerGlobalReceiver(ACTION, (server, player, handler, buf, responseSender) -> {
            String action = buf.readString(64);
            server.execute(() -> {
                if (!server.getPlayerManager().isOperator(player.getGameProfile())) return;
                if (spawnBio(player, action) || giveSample(player, action)) return;
                String command = ACTIONS.get(action);
                if (command == null && action.matches("difficulty_[1-9]|difficulty_10")) {
                    command = "cp level set " + action.substring("difficulty_".length());
                }
                if (command == null && action.matches("spawn_bio_0[1-8]")) {
                    // Explicit map above is the only supported spawn list.
                    return;
                }
                if (command == null && (action.equals("door_clear") || action.matches("door_set_[1-3]")
                        || action.equals("loot_mark") || action.equals("loot_unmark"))) {
                    HitResult hit = player.raycast(6.0, 0.0f, false);
                    if (hit instanceof BlockHitResult blockHit) {
                        var pos = blockHit.getBlockPos();
                        if (action.equals("door_clear")) {
                            command = "cp door clear " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
                        } else if (action.startsWith("door_set_")) {
                            command = "cp door set " + pos.getX() + " " + pos.getY() + " " + pos.getZ()
                                    + " " + action.substring("door_set_".length());
                        } else {
                            command = "cp loot " + (action.equals("loot_mark") ? "mark " : "unmark ")
                                    + pos.getX() + " " + pos.getY() + " " + pos.getZ();
                        }
                    }
                }
                if (command != null) {
                    server.getCommandManager().executeWithPrefix(
                            player.getCommandSource().withLevel(2).withSilent(), command);
                }
            });
        });
    }
}