package ru.containmentprotocol.client;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import ru.containmentprotocol.economy.SampleRegistry;
import ru.containmentprotocol.expedition.FlashlightSystem;
import ru.containmentprotocol.item.ModItems;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Tooltip / info-panel text for CONTAINMENT PROTOCOL items. */
public final class ItemInfo {
    private static final Map<Item, String[]> DESC = new HashMap<>();

    static {
        DESC.put(ModItems.SAMPLE_TISSUE, new String[]{"Стандартный биоматериал. Лёгкий, безопасный.", "Хранить в сухом контейнере."});
        DESC.put(ModItems.SAMPLE_BLOOD, new String[]{"Герметичная ампула. Хрупкая.", "Не бросать и не ронять."});
        DESC.put(ModItems.SAMPLE_PARASITE, new String[]{"Живой организм. Может вырваться из обычного контейнера.", "Требуется усиленный контейнер."});
        DESC.put(ModItems.SAMPLE_ORGAN, new String[]{"Орган неизвестного организма. Ткань реагирует на тепло.", "Тяжёлая ноша."});
        DESC.put(ModItems.SAMPLE_INFECTED_CORE, new String[]{"Заражённое ядро притягивает биологические объекты.", "Требуется усиленный контейнер."});
        DESC.put(ModItems.SAMPLE_PRIMARY_CULTURE, new String[]{"Первичная культура. Образец ЭЙДОС высшего приоритета.", "Замедляет носителя."});
        DESC.put(ModItems.SAMPLE_REACTOR, new String[]{"Экспериментальный реактор. Излучает.", "Крайне тяжёлый. Замедляет носителя."});
        DESC.put(ModItems.FLASHLIGHT, new String[]{"ПКМ — включить / выключить.", "Луч освещает точку, куда вы смотрите."});
        DESC.put(ModItems.MOTION_DETECTOR, new String[]{"ПКМ — импульс. Радиус 24 м.", "На экране видны только движущиеся цели."});
        DESC.put(ModItems.FIELD_SCANNER, new String[]{"ПКМ по контейнеру — 4 с сканирования.", "Только во время исследования."});
        DESC.put(ModItems.MEDKIT, new String[]{"ПКМ — восстановить здоровье."});
        DESC.put(ModItems.SUPPRESSION_DEVICE, new String[]{"ПКМ по организму — временно обездвиживает."});
        DESC.put(ModItems.NOISE_LURE, new String[]{"ПКМ по поверхности — отвлекает организмы шумом."});
        DESC.put(ModItems.REINFORCED_CONTAINER, new String[]{"Паразит или ядро во вторую руку + ПКМ."});
    }

    private ItemInfo() {}

    public static String[] description(ItemStack stack) {
        return DESC.get(stack.getItem());
    }

    public static void register() {
        ItemTooltipCallback.EVENT.register((stack, context, lines) -> append(stack, lines));
    }

    public static void append(ItemStack stack, List<Text> lines) {
        String id = ModItems.getSampleId(stack.getItem());
        if (id != null) {
            SampleRegistry.SampleType type = SampleRegistry.get(id);
            if (type != null) {
                lines.add(Text.literal("Стоимость: $" + type.value() + (stack.getCount() > 1 ? "  (всего $" + type.value() * stack.getCount() + ")" : ""))
                        .formatted(Formatting.GOLD));
            }
            if (stack.hasNbt() && stack.getNbt().getBoolean("ContainmentPacked")) {
                lines.add(Text.literal("● Герметично упакован").formatted(Formatting.AQUA));
            }
        }
        if (stack.isOf(ModItems.FLASHLIGHT)) {
            int pct = Math.round(FlashlightSystem.charge(stack) * 100f / ModItems.FLASHLIGHT_CHARGE);
            lines.add(Text.literal("Батарея: " + pct + "%").formatted(pct < 20 ? Formatting.RED : Formatting.GREEN));
        }
        String[] d = DESC.get(stack.getItem());
        if (d != null) for (String s : d) lines.add(Text.literal(s).formatted(Formatting.GRAY));
    }
}
