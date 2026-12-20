package ru.containmentprotocol.economy;

import java.util.LinkedHashMap;
import java.util.Map;

public final class SampleRegistry {
    public record SampleType(String id, String displayName, int value) {}

    private static final Map<String, SampleType> TYPES = new LinkedHashMap<>();

    static {
        register("tissue", "Образец ткани", 100);
        register("blood", "Образец крови", 200);
        register("parasite", "Образец паразита", 350);
        register("organ", "Образец органа", 600);
        register("infected_core", "Заражённое ядро", 1000);
        register("primary_culture", "Первичная культура", 2500);
        register("reactor", "Экспериментальный реактор", 3000);
    }

    private SampleRegistry() {}

    private static void register(String id, String name, int value) {
        TYPES.put(id, new SampleType(id, name, value));
    }

    public static SampleType get(String id) {
        return TYPES.get(id.toLowerCase());
    }

    public static Map<String, SampleType> all() {
        return Map.copyOf(TYPES);
    }
}
