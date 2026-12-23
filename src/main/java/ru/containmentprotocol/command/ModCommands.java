package ru.containmentprotocol.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import ru.containmentprotocol.item.ModItems;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.economy.SampleRegistry;
import ru.containmentprotocol.entity.ModEntities;
import ru.containmentprotocol.expedition.ExpeditionPhase;
import ru.containmentprotocol.expedition.FacilityProfile;

public final class ModCommands {
    private ModCommands() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        LiteralArgumentBuilder<ServerCommandSource> root =
                CommandManager.literal("cp").requires(s -> s.hasPermissionLevel(2));

        root.then(CommandManager.literal("status").executes(c -> status(c.getSource())));
        root.then(CommandManager.literal("start").executes(c -> start(c.getSource())));
        root.then(CommandManager.literal("explore").executes(c -> explore(c.getSource())));
        root.then(CommandManager.literal("extract").executes(c -> extract(c.getSource())));
        root.then(CommandManager.literal("reset").executes(c -> reset(c.getSource())));

        root.then(CommandManager.literal("facility")
                .then(CommandManager.literal("status").executes(c -> facilityStatus(c.getSource())))
                .then(CommandManager.literal("set")
                        .then(CommandManager.argument("profile", StringArgumentType.word())
                                .executes(c -> setFacilityProfile(c.getSource(),
                                        StringArgumentType.getString(c, "profile"))))));

        root.then(CommandManager.literal("door")
                .then(CommandManager.literal("set")
                        .then(CommandManager.argument("pos", BlockPosArgumentType.blockPos())
                                .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 3))
                                        .executes(c -> setDoorAccess(c.getSource(),
                                                BlockPosArgumentType.getBlockPos(c, "pos"),
                                                IntegerArgumentType.getInteger(c, "level"))))))
                .then(CommandManager.literal("clear")
                        .then(CommandManager.argument("pos", BlockPosArgumentType.blockPos())
                                .executes(c -> clearDoorAccess(c.getSource(),
                                        BlockPosArgumentType.getBlockPos(c, "pos"))))));

        LiteralArgumentBuilder<ServerCommandSource> power = CommandManager.literal("power");
        power.then(CommandManager.literal("status").executes(c -> powerStatus(c.getSource())));
        power.then(CommandManager.literal("restore").executes(c -> setPower(c.getSource(), true)));
        power.then(CommandManager.literal("cut").executes(c -> setPower(c.getSource(), false)));
        root.then(power);

        root.then(CommandManager.literal("level")
                .then(CommandManager.literal("set")
                        .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 10))
                                .executes(c -> setLevel(c.getSource(),
                                        IntegerArgumentType.getInteger(c, "level"))))));

        root.then(CommandManager.literal("loot")
                .then(CommandManager.literal("place").executes(c -> placeLootCrate(c.getSource())))
                .then(CommandManager.literal("mark")
                        .then(CommandManager.argument("pos", BlockPosArgumentType.blockPos())
                                .executes(c -> markLootContainer(c.getSource(),
                                        BlockPosArgumentType.getBlockPos(c, "pos")))))
                .then(CommandManager.literal("unmark")
                        .then(CommandManager.argument("pos", BlockPosArgumentType.blockPos())
                                .executes(c -> unmarkLootContainer(c.getSource(),
                                        BlockPosArgumentType.getBlockPos(c, "pos"))))));

        root.then(CommandManager.literal("bio")
                .then(CommandManager.literal("spawn").executes(c -> spawnBioForLevel(c.getSource()))));

        root.then(CommandManager.literal("quota")
                .then(CommandManager.literal("set")
                        .then(CommandManager.argument("amount", IntegerArgumentType.integer(0))
                                .executes(c -> setQuota(c.getSource(),
                                        IntegerArgumentType.getInteger(c, "amount"))))));

        LiteralArgumentBuilder<ServerCommandSource> money = CommandManager.literal("money");
        money.then(CommandManager.literal("add")
                .then(CommandManager.argument("amount", IntegerArgumentType.integer())
                        .executes(c -> addMoney(c.getSource(),
                                IntegerArgumentType.getInteger(c, "amount")))));
        money.then(CommandManager.literal("set")
                .then(CommandManager.argument("amount", IntegerArgumentType.integer(0))
                        .executes(c -> setMoney(c.getSource(),
                                IntegerArgumentType.getInteger(c, "amount")))));
        root.then(money);

        LiteralArgumentBuilder<ServerCommandSource> sample = CommandManager.literal("sample");
        sample.then(CommandManager.literal("add")
                .then(CommandManager.argument("sample_id", StringArgumentType.word())
                        .executes(c -> addSample(c.getSource(),
                                StringArgumentType.getString(c, "sample_id"), 1))
                        .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 64))
                                .executes(c -> addSample(c.getSource(),
                                        StringArgumentType.getString(c, "sample_id"),
                                        IntegerArgumentType.getInteger(c, "count"))))));
        sample.then(CommandManager.literal("sell").executes(c -> sellSamples(c.getSource())));
        root.then(sample);

        dispatcher.register(root);
        ru.containmentprotocol.expedition.EndingSystem.register(dispatcher);
        ru.containmentprotocol.expedition.LabSystem.register(dispatcher);
        dispatcher.register(CommandManager.literal("base")
                .then(CommandManager.literal("stats").executes(c -> {
                    ProtocolState st = ProtocolState.get(c.getSource().getServer());
                    c.getSource().sendFeedback(() -> net.minecraft.text.Text.literal("§6[ЭЙДОС] Статистика сотрудников:"), false);
                    for (String l : st.statLines()) c.getSource().sendFeedback(() -> net.minecraft.text.Text.literal("§7" + l), false);
                    return 1;
                }))
                .then(CommandManager.literal("upgrade")
                        .then(CommandManager.argument("id", StringArgumentType.word()).executes(c -> buyUpgrade(c.getSource(), StringArgumentType.getString(c, "id")))))
                .then(CommandManager.literal("revive")
                        .then(CommandManager.argument("player", net.minecraft.command.argument.EntityArgumentType.player())
                                .executes(c -> reviveService(c.getSource(), net.minecraft.command.argument.EntityArgumentType.getPlayer(c, "player"))))));
        dispatcher.register(CommandManager.literal("arsenal")
                .then(CommandManager.literal("buy")
                        .then(CommandManager.argument("equipment", StringArgumentType.word())
                                .executes(c -> buyEquipment(c.getSource(), StringArgumentType.getString(c, "equipment"))))));
    }



    private static int buyUpgrade(ServerCommandSource source, String id) {
        ProtocolState state = ProtocolState.get(source.getServer());
        if (state.getPhase().isActive()) { source.sendError(net.minecraft.text.Text.literal("Улучшения покупаются только на базе.")); return 0; }
        String name;
        switch (id) {
            case "bleedout" -> name = "Аварийные стимуляторы (+10 с до гибели)";
            case "carry" -> name = "Экзоскелет (меньше замедление от тяжёлых образцов)";
            default -> { source.sendError(net.minecraft.text.Text.literal("Улучшения: bleedout, carry")); return 0; }
        }
        int level = state.upgradeLevel(id);
        if (level >= 3) { source.sendError(net.minecraft.text.Text.literal("Максимальный уровень.")); return 0; }
        int price = 700 * (level + 1);
        if (state.getTeamMoney() < price) { source.sendError(net.minecraft.text.Text.literal("Недостаточно средств: $" + price)); return 0; }
        state.addMoney(-price);
        state.setUpgradeLevel(id, level + 1);
        source.sendFeedback(() -> net.minecraft.text.Text.literal("§a[ЭЙДОС] " + name + " — уровень " + (level + 1) + " (−$" + price + ")"), true);
        return 1;
    }

    private static int reviveService(ServerCommandSource source, ServerPlayerEntity target) {
        ProtocolState state = ProtocolState.get(source.getServer());
        if (state.getPhase().isActive()) { source.sendError(net.minecraft.text.Text.literal("Услуга доступна только на базе.")); return 0; }
        if (target.interactionManager.getGameMode() != net.minecraft.world.GameMode.SPECTATOR) {
            source.sendError(net.minecraft.text.Text.literal("Сотрудник не нуждается в восстановлении.")); return 0;
        }
        int price = 800;
        if (state.getTeamMoney() < price) { source.sendError(net.minecraft.text.Text.literal("Недостаточно средств: $" + price)); return 0; }
        state.addMoney(-price);
        target.changeGameMode(net.minecraft.world.GameMode.SURVIVAL);
        target.setHealth(target.getMaxHealth());
        source.sendFeedback(() -> net.minecraft.text.Text.literal("§a[ЭЙДОС] Сотрудник " + target.getName().getString() + " восстановлен (−$" + price + ")"), true);
        return 1;
    }

    private static int buyEquipment(ServerCommandSource source, String id) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            ;
            return 0;
        }
        ProtocolState state = ProtocolState.get(source.getServer());
        if (state.getPhase().isActive()) {
            ;
            return 0;
        }

        net.minecraft.item.Item item;
        int price;
        String name;
        switch (id.toLowerCase(java.util.Locale.ROOT)) {
            case "flashlight" -> { item = ModItems.FLASHLIGHT; price = 100; name = "Фонарик"; }
            case "medkit" -> { item = ModItems.MEDKIT; price = 250; name = "Аптечка"; }
            case "motion_detector" -> { item = ModItems.MOTION_DETECTOR; price = 350; name = "Датчик движения"; }
            case "protective_mask" -> { item = ModItems.PROTECTIVE_MASK; price = 400; name = "Защитная маска"; }
            case "suppression_device" -> { item = ModItems.SUPPRESSION_DEVICE; price = 900; name = "Устройство подавления"; }
            case "noise_lure" -> { item = ModItems.NOISE_LURE; price = 300; name = "Шумовая приманка"; }
            case "reinforced_container" -> { item = ModItems.REINFORCED_CONTAINER; price = 450; name = "Усиленный контейнер"; }
            case "field_scanner" -> { item = ModItems.FIELD_SCANNER; price = 500; name = "Биосканер"; }
            case "access_card_1" -> { item = ModItems.ACCESS_CARD_1; price = 600; name = "Электронный ключ — уровень 1"; }
            case "access_card_2" -> { item = ModItems.ACCESS_CARD_2; price = 600; name = "Электронный ключ — уровень 2"; }
            case "access_card_3" -> { item = ModItems.ACCESS_CARD_3; price = 600; name = "Электронный ключ — уровень 3"; }
            default -> {
                ;
                return 0;
            }
        }
        if (state.isEquipmentRestricted() && price >= 600) {
            source.sendError(net.minecraft.text.Text.literal("ЭЙДОС: доступ к этому оборудованию закрыт до выполнения квоты."));
            return 0;
        }
        if (state.getTeamMoney() < price) {
            ;
            return 0;
        }
        ItemStack stack = new ItemStack(item);
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
        state.addMoney(-price);
        ;
        return 1;
    }

    private static int facilityStatus(ServerCommandSource source) {
        ProtocolState state = ProtocolState.get(source.getServer());
        ;
        return 1;
    }

    private static int setFacilityProfile(ServerCommandSource source, String id) {
        FacilityProfile profile = FacilityProfile.byId(id);
        if (profile == null || !profile.isAvailable()) {
            ;
            return 0;
        }
        ProtocolState state = ProtocolState.get(source.getServer());
        if (state.getPhase().isActive()) {
            ;
            return 0;
        }
        state.setFacilityProfile(profile);
        ;
        return 1;
    }

    private static int status(ServerCommandSource source) {
        ProtocolState s = ProtocolState.get(source.getServer());
        ;
        return 1;
    }

    private static int powerStatus(ServerCommandSource source) {
        ProtocolState state = ProtocolState.get(source.getServer());
        ;
        return 1;
    }

    private static int setPower(ServerCommandSource source, boolean online) {
        ProtocolState state = ProtocolState.get(source.getServer());
        state.setFacilityPowerOnline(online);
        String message = online
                ? "§a[CP] Питание комплекса восстановлено."
                : "§4[CP] Питание комплекса отключено. Активность BIO возрастёт.";
        return 1;
    }

    private static int setDoorAccess(ServerCommandSource source, BlockPos pos, int level) {
        if (!(source.getWorld().getBlockState(pos).getBlock() instanceof net.minecraft.block.DoorBlock)) {
            ;
            return 0;
        }
        BlockPos lower = source.getWorld().getBlockState(pos).get(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.down() : pos;
        ProtocolState.get(source.getServer()).setDoorAccessLevel(lower.asLong(), level);
        ProtocolState.get(source.getServer()).setDoorAccessLevel(lower.up().asLong(), 0);
        ;
        return 1;
    }

    private static int clearDoorAccess(ServerCommandSource source, BlockPos pos) {
        BlockPos lower = pos;
        if (source.getWorld().getBlockState(pos).getBlock() instanceof DoorBlock
                && source.getWorld().getBlockState(pos).get(DoorBlock.HALF) == DoubleBlockHalf.UPPER) lower = pos.down();
        ProtocolState.get(source.getServer()).setDoorAccessLevel(lower.asLong(), 0);
        ProtocolState.get(source.getServer()).setDoorAccessLevel(lower.up().asLong(), 0);
        ;
        return 1;
    }

    private static int start(ServerCommandSource source) {
        ProtocolState s = ProtocolState.get(source.getServer());
        if (s.getPhase().isActive()) {
            ;
            return 0;
        }
        s.startExpedition();
        ;
        return 1;
    }

    private static int explore(ServerCommandSource source) {
        ProtocolState s = ProtocolState.get(source.getServer());
        if (s.getPhase() != ExpeditionPhase.DEPLOYMENT) {
            ;
            return 0;
        }
        s.beginExploration();
        ;
        return 1;
    }

    private static int extract(ServerCommandSource source) {
        ProtocolState s = ProtocolState.get(source.getServer());
        if (s.getPhase() != ExpeditionPhase.EXPLORATION) {
            ;
            return 0;
        }
        int collected = s.collectPlayerInventories(source.getServer());
        s.beginExtraction();
        source.getServer().getPlayerManager();
        return 1;
    }

    private static int spawnBioForLevel(ServerCommandSource source) {
        FacilityProfile profile = ProtocolState.get(source.getServer()).getFacilityProfile();
        Entity entity;
        String bioName;
        switch (profile) {
            case BIOS -> { entity = ModEntities.BIO_01.create(source.getWorld()); bioName = "BIO-01 — Наблюдатель"; }
            case GENESIS -> { entity = ModEntities.BIO_03.create(source.getWorld()); bioName = "BIO-03 — Слепой"; }
            case MEDEA -> { entity = ModEntities.BIO_02.create(source.getWorld()); bioName = "BIO-02 — Эхо"; }
            case ZERO -> { entity = ModEntities.BIO_01.create(source.getWorld()); bioName = "BIO-01 — Искажённый Наблюдатель"; }
            default -> { ; return 0; }
        }
        if (entity == null) {
            ;
            return 0;
        }
        BlockPos pos = BlockPos.ofFloored(source.getPosition()).offset(source.getPlayer() == null
                ? net.minecraft.util.math.Direction.SOUTH : source.getPlayer().getHorizontalFacing(), 3);
        entity.refreshPositionAndAngles(pos, source.getRotation().y, 0.0f);
        entity.setCustomName(Text.literal(bioName));
        entity.setCustomNameVisible(true);
        ((net.minecraft.entity.mob.MobEntity) entity).setPersistent();
        if (!source.getWorld().spawnEntity(entity)) {
            ;
            return 0;
        }
        ;
        return 1;
    }

    private static int setLevel(ServerCommandSource source, int level) {
        ProtocolState.get(source.getServer()).setDifficultyLevel(level);
        ;
        return 1;
    }

    private static int placeLootCrate(ServerCommandSource source) {
        if (source.getPlayer() == null) {
            ;
            return 0;
        }
        BlockPos pos = BlockPos.ofFloored(source.getPosition())
                .offset(source.getPlayer().getHorizontalFacing(), 2);
        if (!source.getWorld().setBlockState(pos, Blocks.BARREL.getDefaultState())) {
            ;
            return 0;
        }
        ProtocolState.get(source.getServer()).registerLootCrate(pos.asLong());
        ;
        return 1;
    }

    private static int markLootContainer(ServerCommandSource source, BlockPos pos) {
        if (!(source.getWorld().getBlockEntity(pos) instanceof Inventory)) {
            ;
            return 0;
        }
        ProtocolState.get(source.getServer()).registerLootCrate(pos.asLong());
        ;
        return 1;
    }

    private static int unmarkLootContainer(ServerCommandSource source, BlockPos pos) {
        boolean removed = ProtocolState.get(source.getServer()).unregisterLootCrate(pos.asLong());
        if (!removed) {
            ;
            return 0;
        }
        ;
        return 1;
    }

    private static int reset(ServerCommandSource source) {
        ProtocolState.get(source.getServer()).resetExpedition();
        ;
        return 1;
    }

    private static int setQuota(ServerCommandSource source, int amount) {
        ProtocolState.get(source.getServer()).setQuota(amount);
        ;
        return 1;
    }

    private static int addMoney(ServerCommandSource source, int amount) {
        ProtocolState.get(source.getServer()).addMoney(amount);
        ;
        return 1;
    }

    private static int setMoney(ServerCommandSource source, int amount) {
        ProtocolState.get(source.getServer()).setMoney(amount);
        ;
        return 1;
    }

    private static int addSample(ServerCommandSource source, String id, int count) {
        ProtocolState s = ProtocolState.get(source.getServer());
        if (!s.addSample(id, count)) {
            ;
            return 0;
        }
        ;
        return 1;
    }

    private static int sellSamples(ServerCommandSource source) {
        ProtocolState s = ProtocolState.get(source.getServer());
        int sold = s.sellSamples();
        ;
        return sold > 0 ? 1 : 0;
    }
}