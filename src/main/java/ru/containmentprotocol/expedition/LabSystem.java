package ru.containmentprotocol.expedition;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.item.ModItems;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * "Лаборатория анализа" of Сектор-0 and the evolving base. Analysing a sample consumes it, pays a research grant,
 * unlocks a bestiary entry and may issue a research contract. After the 3rd expedition an unknown sample appears in
 * the lab that the team never brought.
 */
public final class LabSystem {
    private record Entry(String title, String[] lines) {}
    private static final Map<String, Entry> BESTIARY = new LinkedHashMap<>();
    static {
        BESTIARY.put("tissue", new Entry("BIO-06 «Колония»", new String[]{"Ткань живёт колониями: растёт на тепле и движении,", "выпускает паразитов. Биологические узлы можно уничтожить."}));
        BESTIARY.put("blood", new Entry("BIO-08 «Носитель»", new String[]{"В крови бывшего сотрудника — чужеродный маркер.", "Датчик движения выдаёт Носителя: он теряет маскировку."}));
        BESTIARY.put("parasite", new Entry("BIO-07 «Инкубатор»", new String[]{"Паразиты — потомство Инкубатора. Он реагирует на свет,", "шум и приближение. Может прятаться на потолке."}));
        BESTIARY.put("organ", new Entry("BIO-03 «Слепой»", new String[]{"Зрения нет вовсе. Цель — любой шум: шаги, падение предметов.", "Приседание и неподвижность скрывают сотрудника."}));
        BESTIARY.put("infected_core", new Entry("BIO-04 «Грузчик»", new String[]{"Ядро притягивает организмы. Грузчик патрулирует залы,", "ломает слабые двери и бросает обломки."}));
        BESTIARY.put("primary_culture", new Entry("BIO-02 «Эхо»", new String[]{"Культура копирует голоса. Эхо имитирует шаги и рацию.", "Подлинность напарника проверяйте кодовым словом."}));
        BESTIARY.put("reactor", new Entry("BIO-01 / BIO-05", new String[]{"Наблюдатель и Пустой замирают под взглядом.", "Не отводите глаз — и ищите их за стеклом и в пройденных комнатах."}));
    }
    private static final String UNKNOWN = "unknown";

    private LabSystem() {}

    public static void register(CommandDispatcher<ServerCommandSource> d) {
        d.register(CommandManager.literal("base")
                .then(CommandManager.literal("lab").executes(c -> status(c.getSource())))
                .then(CommandManager.literal("analyze").executes(c -> analyze(c.getSource()))));
    }

    private static int status(ServerCommandSource src) {
        ProtocolState st = ProtocolState.get(src.getServer());
        src.sendFeedback(() -> Text.literal("§6[ЭЙДОС] Лаборатория анализа — изучено " + st.studiedCount() + "/" + BESTIARY.size()), false);
        for (Map.Entry<String, Entry> e : BESTIARY.entrySet()) {
            boolean known = st.isStudied(e.getKey());
            src.sendFeedback(() -> Text.literal((known ? "§a✔ " : "§8✖ ") + (known ? e.getValue().title() : "Не изучено: сдайте образец «" + e.getKey() + "»")), false);
        }
        if (st.baseStage() >= 3) src.sendFeedback(() -> Text.literal(st.isStudied(UNKNOWN)
                ? "§a✔ Неизвестный образец изучен" : "§c! В лаборатории лежит неизвестный образец, который вы не приносили. /base analyze с пустой рукой."), false);
        return 1;
    }

    private static int analyze(ServerCommandSource src) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        ProtocolState st = ProtocolState.get(src.getServer());
        if (st.getPhase().isActive()) { src.sendError(Text.literal("Лаборатория доступна только на базе.")); return 0; }
        ItemStack hand = p.getMainHandStack();
        String id = hand.isEmpty() ? null : ModItems.getSampleId(hand.getItem());
        if (id == null) {
            if (st.baseStage() >= 3 && !st.isStudied(UNKNOWN)) {
                st.markStudied(UNKNOWN);
                st.addMoney(300);
                for (String l : new String[]{"§6[ЛАБОРАТОРИЯ] Неизвестный образец №0.", "§7Его никто не приносил. Ткань тёплая и реагирует на голоса.", "§7Журнал доступа: контейнер открыт изнутри. +$300."})
                    p.sendMessage(Text.literal(l), false);
                return 1;
            }
            src.sendError(Text.literal("Держите образец в руке."));
            return 0;
        }
        Entry entry = BESTIARY.get(id);
        if (entry == null) { src.sendError(Text.literal("Образец не подлежит анализу.")); return 0; }
        hand.decrement(1);
        boolean fresh = st.markStudied(id);
        if (fresh) {
            st.addMoney(150);
            p.sendMessage(Text.literal("§6[ЛАБОРАТОРИЯ] Новая запись бестиария: §f" + entry.title() + " §7(грант +$150)"), false);
            for (String l : entry.lines()) p.sendMessage(Text.literal("§7" + l), false);
            String next = null;
            for (String k : BESTIARY.keySet()) if (!st.isStudied(k) && !k.equals("primary_culture") && !k.equals("reactor")) { next = k; break; }
            if (next != null) {
                st.setResearchRequest(next);
                p.sendMessage(Text.literal("§6[ЛАБОРАТОРИЯ] Новый исследовательский контракт: принести образец «" + next + "» (повышенная награда)."), false);
            }
        } else {
            st.addMoney(40);
            p.sendMessage(Text.literal("§7[ЛАБОРАТОРИЯ] Образец уже изучен. Передан в архив (+$40)."), false);
        }
        return 1;
    }

    /** Called when the team returns to base after an expedition: the base changes with the story. */
    public static void onReturn(MinecraftServer server, ProtocolState st) {
        String msg = switch (st.baseStage()) {
            case 2 -> "Жилой сектор: на доске статистики появились служебные пометки.";
            case 3 -> "Лаборатория: в холодильнике найден неизвестный образец. Его никто не приносил.";
            case 4 -> "Транспортный отсек: журнал лифта содержит поездки, которых не было.";
            case 5 -> "Лаборатория анализа: терминалы сами выводят данные о комплексе НУЛЬ.";
            default -> null;
        };
        if (msg == null) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList())
            p.sendMessage(Text.literal("§6[СЕКТОР-0] §7" + msg), false);
    }
}
