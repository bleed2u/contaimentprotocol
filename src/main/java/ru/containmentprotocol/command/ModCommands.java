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

        root.then(CommandManager.literal("boss")
                .then(CommandManager.literal("spawn").executes(c -> spawnBoss(c.getSource()))));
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
        dispatcher.register(CommandManager.literal("arsenal")
                .then(CommandManager.literal("buy")
                        .then(CommandManager.argument("equipment", StringArgumentType.word())
                                .executes(c -> buyEquipment(c.getSource(), StringArgumentType.getString(c, "equipment"))))));
    }



    private static int buyEquipment(ServerCommandSource source, String id) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("[CP] Покупать снаряжение можно только игроком."));
            return 0;
        }
        ProtocolState state = ProtocolState.get(source.getServer());
        if (state.getPhase().isActive()) {
            source.sendError(Text.literal("[АРСЕНАЛ] Покупка доступна только на базе, до экспедиции."));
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
                source.sendError(Text.literal("[АРСЕНАЛ] Неизвестный предмет. Доступно: flashlight, medkit, motion_detector, protective_mask, suppression_device, noise_lure, reinforced_container, field_scanner, access_card_1, access_card_2, access_card_3."));
                return 0;
            }
        }
        if (state.getTeamMoney() < price) {
            source.sendError(Text.literal("[АРСЕНАЛ] Недостаточно средств. Нужно $" + price
                    + ", на счету $" + state.getTeamMoney() + "."));
            return 0;
        }
        ItemStack stack = new ItemStack(item);
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
        state.addMoney(-price);
        source.sendFeedback(() -> Text.literal("§a[АРСЕНАЛ] Приобретено: " + name
                + " за $" + price + ". Остаток: $" + state.getTeamMoney()), false);
        return 1;
    }

    private static int spawnBoss(ServerCommandSource source) {
        net.minecraft.server.network.ServerPlayerEntity player = source.getPlayer();
        if (player == null) { source.sendError(Text.literal("[CP] Команду нужно выполнить игроком.")); return 0; }
        var boss = ru.containmentprotocol.entity.ModEntities.BIO_09.create(player.getServerWorld());
        if (boss == null) { source.sendError(Text.literal("[CP] Не удалось создать ПЕРВОИСТОЧНИК.")); return 0; }
        boss.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw(), 0.0f);
        player.getServerWorld().spawnEntity(boss);
        source.sendFeedback(() -> Text.literal("§4[CP] ПЕРВОИСТОЧНИК размещён. Поставьте рядом реле (переключатели питания) для защитного контура."), true);
        return 1;
    }

    private static int facilityStatus(ServerCommandSource source) {
        ProtocolState state = ProtocolState.get(source.getServer());
        source.sendFeedback(() -> Text.literal("[CP] Активный комплекс: "
                + state.getFacilityProfile().displayName() + " (" + state.getFacilityProfile().id() + ")"), false);
        return 1;
    }

    private static int setFacilityProfile(ServerCommandSource source, String id) {
        FacilityProfile profile = FacilityProfile.byId(id);
        if (profile == null || !profile.isAvailable()) {
            source.sendError(Text.literal("[CP] Неизвестный или пока недоступный профиль. Доступны: bios, genesis, medea, zero."));
            return 0;
        }
        ProtocolState state = ProtocolState.get(source.getServer());
        if (state.getPhase().isActive()) {
            source.sendError(Text.literal("[CP] Нельзя менять комплекс во время активной экспедиции."));
            return 0;
        }
        state.setFacilityProfile(profile);
        source.sendFeedback(() -> Text.literal("§d[CP] Выбран комплекс: " + profile.displayName()
                + ". Профиль будет применён к следующей экспедиции."), true);
        return 1;
    }

    private static int status(ServerCommandSource source) {
        ProtocolState s = ProtocolState.get(source.getServer());
        source.sendFeedback(() -> Text.literal("CONTAINMENT PROTOCOL | phase=" + s.getPhase().id()
                + " | money=$" + s.getTeamMoney() + " | quota=$" + s.getQuota()
                + " | cargo=$" + s.getCargoValue() + " | threat=" + s.getThreatLevel()
                + "% | expedition=" + s.getExpeditionNumber()
                + " | extraction=" + (s.getExtractionTicks() / 20) + "s"
                + " | facility=" + s.getFacilityProfile().id()
                + " | power=" + (s.isFacilityPowerOnline() ? "ONLINE" : "OFFLINE")
                + " | lockdown=" + (s.isFacilityLockdown() ? "ACTIVE" : "INACTIVE")), false);
        return 1;
    }

    private static int powerStatus(ServerCommandSource source) {
        ProtocolState state = ProtocolState.get(source.getServer());
        source.sendFeedback(() -> Text.literal("[CP] Питание комплекса: "
                + (state.isFacilityPowerOnline() ? "§aВОССТАНОВЛЕНО" : "§cОТКЛЮЧЕНО")), false);
        return 1;
    }

    private static int setPower(ServerCommandSource source, boolean online) {
        ProtocolState state = ProtocolState.get(source.getServer());
        state.setFacilityPowerOnline(online);
        String message = online
                ? "§a[CP] Питание комплекса восстановлено."
                : "§4[CP] Питание комплекса отключено. Активность BIO возрастёт.";
        source.getServer().getPlayerManager().broadcast(Text.literal(message), false);
        return 1;
    }

    private static int setDoorAccess(ServerCommandSource source, BlockPos pos, int level) {
        if (!(source.getWorld().getBlockState(pos).getBlock() instanceof net.minecraft.block.DoorBlock)) {
            source.sendError(Text.literal("[CP] По указанным координатам нет двери."));
            return 0;
        }
        BlockPos lower = source.getWorld().getBlockState(pos).get(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.down() : pos;
        ProtocolState.get(source.getServer()).setDoorAccessLevel(lower.asLong(), level);
        ProtocolState.get(source.getServer()).setDoorAccessLevel(lower.up().asLong(), 0);
        source.sendFeedback(() -> Text.literal("§b[CP] На двери " + pos.toShortString()
                + " установлен уровень доступа: " + level + "."), true);
        return 1;
    }

    private static int clearDoorAccess(ServerCommandSource source, BlockPos pos) {
        BlockPos lower = pos;
        if (source.getWorld().getBlockState(pos).getBlock() instanceof DoorBlock
                && source.getWorld().getBlockState(pos).get(DoorBlock.HALF) == DoubleBlockHalf.UPPER) lower = pos.down();
        ProtocolState.get(source.getServer()).setDoorAccessLevel(lower.asLong(), 0);
        ProtocolState.get(source.getServer()).setDoorAccessLevel(lower.up().asLong(), 0);
        source.sendFeedback(() -> Text.literal("§7[CP] Ограничение доступа снято с позиции " + pos.toShortString() + "."), true);
        return 1;
    }

    private static int start(ServerCommandSource source) {
        ProtocolState s = ProtocolState.get(source.getServer());
        if (s.getPhase().isActive()) {
            source.sendError(Text.literal("[CP] Экспедиция уже активна."));
            return 0;
        }
        s.startExpedition();
        source.sendFeedback(() -> Text.literal("§c[CP] Экспедиция №" + s.getExpeditionNumber()
                + " начата. Используй /cp explore."), true);
        return 1;
    }

    private static int explore(ServerCommandSource source) {
        ProtocolState s = ProtocolState.get(source.getServer());
        if (s.getPhase() != ExpeditionPhase.DEPLOYMENT) {
            source.sendError(Text.literal("[CP] Исследование доступно только после запуска экспедиции."));
            return 0;
        }
        s.beginExploration();
        source.sendFeedback(() -> Text.literal("§c[CP] Исследование комплекса началось. Собирайте образцы!"), true);
        return 1;
    }

    private static int extract(ServerCommandSource source) {
        ProtocolState s = ProtocolState.get(source.getServer());
        if (s.getPhase() != ExpeditionPhase.EXPLORATION) {
            source.sendError(Text.literal("[CP] Эвакуация доступна только во время исследования."));
            return 0;
        }
        int collected = s.collectPlayerInventories(source.getServer());
        s.beginExtraction();
        source.getServer().getPlayerManager().broadcast(Text.literal("§e[CP] ЭВАКУАЦИЯ НАЧАЛАСЬ! "
                + "Собрано образцов: " + collected + ". Удерживайте позицию 10 секунд."), false);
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
            default -> { source.sendError(Text.literal("[CP] Для выбранного комплекса нет доступного BIO-профиля.")); return 0; }
        }
        if (entity == null) {
            source.sendError(Text.literal("[CP] Не удалось создать биологический объект."));
            return 0;
        }
        BlockPos pos = BlockPos.ofFloored(source.getPosition()).offset(source.getPlayer() == null
                ? net.minecraft.util.math.Direction.SOUTH : source.getPlayer().getHorizontalFacing(), 3);
        entity.refreshPositionAndAngles(pos, source.getRotation().y, 0.0f);
        entity.setCustomName(Text.literal(bioName));
        entity.setCustomNameVisible(true);
        ((net.minecraft.entity.mob.MobEntity) entity).setPersistent();
        if (!source.getWorld().spawnEntity(entity)) {
            source.sendError(Text.literal("[CP] Не удалось создать " + bioName + "."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("§4[CP] Комплекс " + profile.displayName()
                + ": обнаружен " + bioName + "."), true);
        return 1;
    }

    private static int setLevel(ServerCommandSource source, int level) {
        ProtocolState.get(source.getServer()).setDifficultyLevel(level);
        source.sendFeedback(() -> Text.literal("§c[CP] Уровень комплекса установлен: " + level
                + ". Состав противников изменён согласно уровню."), true);
        return 1;
    }

    private static int placeLootCrate(ServerCommandSource source) {
        if (source.getPlayer() == null) {
            source.sendError(Text.literal("[CP] Команду нужно выполнить игроком."));
            return 0;
        }
        BlockPos pos = BlockPos.ofFloored(source.getPosition())
                .offset(source.getPlayer().getHorizontalFacing(), 2);
        if (!source.getWorld().setBlockState(pos, Blocks.BARREL.getDefaultState())) {
            source.sendError(Text.literal("[CP] Не удалось разместить контейнер."));
            return 0;
        }
        ProtocolState.get(source.getServer()).registerLootCrate(pos.asLong());
        source.sendFeedback(() -> Text.literal("§b[CP] Контейнер с образцами размещён. Открой его во время исследования."), false);
        return 1;
    }

    private static int markLootContainer(ServerCommandSource source, BlockPos pos) {
        if (!(source.getWorld().getBlockEntity(pos) instanceof Inventory)) {
            source.sendError(Text.literal("[CP] По этим координатам нет поддерживаемого контейнера с инвентарём."));
            return 0;
        }
        ProtocolState.get(source.getServer()).registerLootCrate(pos.asLong());
        source.sendFeedback(() -> Text.literal("§b[CP] Контейнер отмечен для поиска образцов: "
                + pos.getX() + " " + pos.getY() + " " + pos.getZ()), false);
        return 1;
    }

    private static int unmarkLootContainer(ServerCommandSource source, BlockPos pos) {
        boolean removed = ProtocolState.get(source.getServer()).unregisterLootCrate(pos.asLong());
        if (!removed) {
            source.sendError(Text.literal("[CP] Этот контейнер не был отмечен."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("§7[CP] Контейнер снят с отметки."), false);
        return 1;
    }

    private static int reset(ServerCommandSource source) {
        ProtocolState.get(source.getServer()).resetExpedition();
        source.sendFeedback(() -> Text.literal("§7[CP] Состояние экспедиции сброшено."), true);
        return 1;
    }

    private static int setQuota(ServerCommandSource source, int amount) {
        ProtocolState.get(source.getServer()).setQuota(amount);
        source.sendFeedback(() -> Text.literal("§e[CP] Квота установлена: $" + amount), true);
        return 1;
    }

    private static int addMoney(ServerCommandSource source, int amount) {
        ProtocolState.get(source.getServer()).addMoney(amount);
        source.sendFeedback(() -> Text.literal("§a[CP] Баланс изменён на " + amount), true);
        return 1;
    }

    private static int setMoney(ServerCommandSource source, int amount) {
        ProtocolState.get(source.getServer()).setMoney(amount);
        source.sendFeedback(() -> Text.literal("§a[CP] Баланс установлен: $" + amount), true);
        return 1;
    }

    private static int addSample(ServerCommandSource source, String id, int count) {
        ProtocolState s = ProtocolState.get(source.getServer());
        if (!s.addSample(id, count)) {
            source.sendError(Text.literal("Неизвестный образец. Доступно: " + String.join(", ", SampleRegistry.all().keySet())));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("§b[CP] Добавлено в тестовый груз: " + id + " x" + count
                + ". Стоимость: $" + s.getCargoValue()), false);
        return 1;
    }

    private static int sellSamples(ServerCommandSource source) {
        ProtocolState s = ProtocolState.get(source.getServer());
        int sold = s.sellSamples();
        source.sendFeedback(() -> Text.literal("§a[CP] Тестовый груз продан за $" + sold
                + ". Баланс: $" + s.getTeamMoney()), true);
        return sold > 0 ? 1 : 0;
    }
}