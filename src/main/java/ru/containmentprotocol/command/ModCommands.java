package ru.containmentprotocol.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.economy.SampleRegistry;
import ru.containmentprotocol.entity.ModEntities;

public final class ModCommands {
    private ModCommands() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("cp")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("status")
                        .executes(context -> status(context.getSource())))
                .then(CommandManager.literal("start")
                        .executes(context -> start(context.getSource())))
                .then(CommandManager.literal("explore")
                        .executes(context -> explore(context.getSource())))
                .then(CommandManager.literal("extract")
                        .executes(context -> extract(context.getSource())))
                .then(CommandManager.literal("reset")
                        .executes(context -> reset(context.getSource())))
                .then(CommandManager.literal("bio")
                        .then(CommandManager.literal("spawn")
                                .then(CommandManager.literal("bio_01")
                                        .executes(context -> spawnBio01(context.getSource())))))
                .then(CommandManager.literal("quota")
                        .then(CommandManager.literal("set")
                                .then(CommandManager.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(context -> setQuota(context.getSource(),
                                                IntegerArgumentType.getInteger(context, "amount"))))))
                .then(CommandManager.literal("money")
                        .then(CommandManager.literal("add")
                                .then(CommandManager.argument("amount", IntegerArgumentType.integer())
                                        .executes(context -> addMoney(context.getSource(),
                                                IntegerArgumentType.getInteger(context, "amount")))))
                        .then(CommandManager.literal("set")
                                .then(CommandManager.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(context -> setMoney(context.getSource(),
                                                IntegerArgumentType.getInteger(context, "amount"))))))
                .then(CommandManager.literal("sample")
                        .then(CommandManager.literal("add")
                                .then(CommandManager.argument("sample_id", StringArgumentType.word())
                                        .executes(context -> addSample(context.getSource(),
                                                StringArgumentType.getString(context, "sample_id"), 1))
                                        .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 64))
                                                .executes(context -> addSample(context.getSource(),
                                                        StringArgumentType.getString(context, "sample_id"),
                                                        IntegerArgumentType.getInteger(context, "count"))))))
                        .then(CommandManager.literal("sell")
                                .executes(context -> sellSamples(context.getSource())))));
    }

    private static int status(ServerCommandSource source) {
        ProtocolState state = ProtocolState.get(source.getServer());
        source.sendFeedback(() -> Text.literal("CONTAINMENT PROTOCOL | phase=" + state.getPhase().id()
                + " | money=$" + state.getTeamMoney() + " | quota=$" + state.getQuota()
                + " | cargo=$" + state.getCargoValue() + " | threat=" + state.getThreatLevel() + "%"
                + " | expedition=" + state.getExpeditionNumber()), false);
        return 1;
    }

    private static int start(ServerCommandSource source) {
        ProtocolState state = ProtocolState.get(source.getServer());
        state.startExpedition();
        source.sendFeedback(() -> Text.literal("§c[CP] Экспедиция №" + state.getExpeditionNumber()
                + " запущена. Используй /cp explore для начала исследования."), true);
        return 1;
    }

    private static int explore(ServerCommandSource source) {
        ProtocolState state = ProtocolState.get(source.getServer());
        if (state.getPhase() != ru.containmentprotocol.expedition.ExpeditionPhase.DEPLOYMENT) {
            source.sendError(Text.literal("[CP] Начать исследование можно только после запуска экспедиции."));
            return 0;
        }
        state.beginExploration();
        source.sendFeedback(() -> Text.literal("§c[CP] Исследование комплекса началось."), true);
        return 1;
    }

    private static int extract(ServerCommandSource source) {
        ProtocolState state = ProtocolState.get(source.getServer());
        if (state.getPhase() != ru.containmentprotocol.expedition.ExpeditionPhase.EXPLORATION) {
            source.sendError(Text.literal("[CP] Эвакуация доступна только во время исследования."));
            return 0;
        }
        state.beginExtraction();
        int value = state.getCargoValue();
        state.finishExpedition();
        source.sendFeedback(() -> Text.literal("§e[CP] Экспедиция завершена. Стоимость груза: $" + value
                + ". Квота: $" + state.getQuota() + ". Баланс: $" + state.getTeamMoney()), true);
        return 1;
    }

    private static int spawnBio01(ServerCommandSource source) {
        Entity entity = ModEntities.BIO_01.create(source.getWorld());
        if (entity == null) {
            source.sendError(Text.literal("[CP] Не удалось создать BIO-01."));
            return 0;
        }
        BlockPos pos = BlockPos.ofFloored(source.getPosition()).offset(source.getPlayer() == null
                ? net.minecraft.util.math.Direction.SOUTH
                : source.getPlayer().getHorizontalFacing(), 3);
        entity.refreshPositionAndAngles(pos, source.getRotation().y, 0.0f);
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
        ProtocolState state = ProtocolState.get(source.getServer());
        if (!state.addSample(id, count)) {
            source.sendError(Text.literal("Неизвестный образец. Доступно: " + String.join(", ", SampleRegistry.all().keySet())));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("§b[CP] Добавлено: " + id + " x" + count
                + ". Стоимость груза: $" + state.getCargoValue()), false);
        return 1;
    }

    private static int sellSamples(ServerCommandSource source) {
        ProtocolState state = ProtocolState.get(source.getServer());
        int sold = state.sellSamples();
        source.sendFeedback(() -> Text.literal("§a[CP] Образцы проданы за $" + sold
                + ". Общий баланс: $" + state.getTeamMoney()), true);
        return sold > 0 ? 1 : 0;
    }
}