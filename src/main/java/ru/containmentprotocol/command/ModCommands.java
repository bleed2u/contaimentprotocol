package ru.containmentprotocol.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.block.Blocks;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.economy.SampleRegistry;
import ru.containmentprotocol.entity.ModEntities;
import ru.containmentprotocol.expedition.ExpeditionPhase;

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

        root.then(CommandManager.literal("level")
                .then(CommandManager.literal("set")
                        .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 10))
                                .executes(c -> setLevel(c.getSource(),
                                        IntegerArgumentType.getInteger(c, "level"))))));

        root.then(CommandManager.literal("loot")
                .then(CommandManager.literal("place").executes(c -> placeLootCrate(c.getSource()))));

        root.then(CommandManager.literal("bio")
                .then(CommandManager.literal("spawn")
                        .then(CommandManager.literal("bio_01").executes(c -> spawnBio01(c.getSource())))));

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
    }

    private static int status(ServerCommandSource source) {
        ProtocolState s = ProtocolState.get(source.getServer());
        source.sendFeedback(() -> Text.literal("CONTAINMENT PROTOCOL | phase=" + s.getPhase().id()
                + " | money=$" + s.getTeamMoney() + " | quota=$" + s.getQuota()
                + " | cargo=$" + s.getCargoValue() + " | threat=" + s.getThreatLevel()
                + "% | expedition=" + s.getExpeditionNumber()
                + " | extraction=" + (s.getExtractionTicks() / 20) + "s"), false);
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

    private static int spawnBio01(ServerCommandSource source) {
        Entity entity = ModEntities.BIO_01.create(source.getWorld());
        if (entity == null) {
            source.sendError(Text.literal("[CP] Не удалось создать BIO-01."));
            return 0;
        }
        BlockPos pos = BlockPos.ofFloored(source.getPosition()).offset(source.getPlayer() == null
                ? net.minecraft.util.math.Direction.SOUTH : source.getPlayer().getHorizontalFacing(), 3);
        entity.refreshPositionAndAngles(pos, source.getRotation().y, 0.0f);
        int level = ProtocolState.get(source.getServer()).getDifficultyLevel();
        double health = 20.0 + (level - 1) * 4.0;
        double damage = 3.0 + (level - 1) * 0.75;
        double speed = 0.23 + (level - 1) * 0.012;
        MobEntity mob = (MobEntity) entity;
        if (mob.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH) != null) {
            mob.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(health);
        }
        if (mob.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE) != null) {
            mob.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE).setBaseValue(damage);
        }
        if (mob.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED) != null) {
            mob.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(speed);
        }
        mob.setHealth((float) health);
        entity.setCustomName(Text.translatable("entity.containment_protocol.bio_01"));
        entity.setCustomNameVisible(true);
        ((net.minecraft.entity.mob.MobEntity) entity).setPersistent();
        if (!source.getWorld().spawnEntity(entity)) {
            source.sendError(Text.literal("[CP] Не удалось заспавнить BIO-01."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("§4[CP] BIO-01 обнаружен. Держи дистанцию."), true);
        return 1;
    }

    private static int setLevel(ServerCommandSource source, int level) {
        ProtocolState.get(source.getServer()).setDifficultyLevel(level);
        source.sendFeedback(() -> Text.literal("§c[CP] Уровень комплекса установлен: " + level
                + ". Сила новых BIO-01 будет соответствовать уровню."), true);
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