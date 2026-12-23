package ru.containmentprotocol.item;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterials;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;
import ru.containmentprotocol.block.ModBlocks;
import ru.containmentprotocol.expedition.FieldEquipmentSystem;

import java.util.HashMap;
import java.util.Map;

public final class ModItems {
    /** Flashlight battery in seconds of light. */
    public static final int FLASHLIGHT_CHARGE = 600;
    private static final Map<Item, String> SAMPLE_IDS = new HashMap<>();
    public static final Item SAMPLE_TISSUE = register("sample_tissue");
    public static final Item SAMPLE_BLOOD = register("sample_blood");
    public static final Item SAMPLE_PARASITE = register("sample_parasite");
    public static final Item SAMPLE_ORGAN = register("sample_organ");
    public static final Item SAMPLE_INFECTED_CORE = register("sample_infected_core");
    public static final Item SAMPLE_PRIMARY_CULTURE = register("sample_primary_culture");
    public static final Item SAMPLE_REACTOR = register("sample_reactor");
    public static final Item ACCESS_CARD_1 = registerEquipment("access_card_1");
    public static final Item ACCESS_CARD_2 = registerEquipment("access_card_2");
    public static final Item ACCESS_CARD_3 = registerEquipment("access_card_3");
    public static final Item FLASHLIGHT = Registry.register(Registries.ITEM,
            new Identifier(ContainmentProtocol.MOD_ID, "flashlight"),
            new Item(new Item.Settings().maxCount(1).maxDamage(FLASHLIGHT_CHARGE)));
    public static final Item MEDKIT = registerTimed("medkit", 60, FieldEquipmentSystem::canMedkit,
            FieldEquipmentSystem::useMedkit, net.minecraft.sound.SoundEvents.ITEM_BOTTLE_FILL, 1.2f);
    public static final Item MOTION_DETECTOR = registerTimed("motion_detector", 25, FieldEquipmentSystem::canScan,
            FieldEquipmentSystem::useScan, net.minecraft.sound.SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 1.4f);
    public static final Item SUPPRESSION_DEVICE = registerTimed("suppression_device", 20, (w, p, s) -> true,
            FieldEquipmentSystem::useSuppression, net.minecraft.sound.SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.8f);
    public static final Item NOISE_LURE = registerEquipment("noise_lure");
    public static final Item REINFORCED_CONTAINER = registerTimed("reinforced_container", 40, FieldEquipmentSystem::canPack,
            FieldEquipmentSystem::usePack, net.minecraft.sound.SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, 0.7f);
    public static final Item PROTECTIVE_MASK = Registry.register(Registries.ITEM,
            new Identifier(ContainmentProtocol.MOD_ID, "protective_mask"),
            new TimedMaskItem(ArmorMaterials.IRON, new Item.Settings().maxCount(1)));
    public static final Item FIELD_SCANNER = Registry.register(Registries.ITEM,
            new Identifier(ContainmentProtocol.MOD_ID, "field_scanner"),
            new Item(new Item.Settings().maxCount(1)));

    public static final Item RESEARCH_LOG_01 = registerDocument("research_log_01",
            "Журнал исследователя №01",
            "Смена 14. В секторе B снова пропало питание.",
            "Дежурный утверждает, что слышал шаги за гермодверью.",
            "Камеры не зафиксировали движение. Проверку отложили до утра.");
    public static final Item RESEARCH_LOG_02 = registerDocument("research_log_02",
            "Журнал исследователя №02",
            "Смена 19. Образцы из нижнего крыла ведут себя нестабильно.",
            "После контакта с заражённой тканью сотрудник потерял ориентацию.",
            "Карантин продлён. Доступ уровня 2 временно ограничен.");
    public static final Item INCIDENT_REPORT_01 = registerDocument("incident_report_01",
            "Отчёт об инциденте №07",
            "Автоматическая блокировка не остановила распространение угрозы.",
            "Персоналу запрещено открывать двери вручную.",
            "При сигнале ALERT-3 немедленно следовать к точке эвакуации.");
    public static final Item SECURITY_MEMO_01 = registerDocument("security_memo_01",
            "Служебная записка охраны",
            "Карты доступа не передавать посторонним.",
            "При отключении основного питания аварийные светильники",
            "должны активироваться автоматически. Проверять камеры каждые 10 минут.");

    public static final Item ARCHIVE_03 = registerDocument("archive_03",
            "Служебная записка №03: запертые камеры",
            "Журнал замков показывает: камеры БИОС открывались изнутри.",
            "Команды на открытие поступали с терминала внутри блока содержания.",
            "Кто-то из сотрудников хотел, чтобы они вышли.");
    public static final Item ARCHIVE_04 = registerDocument("archive_04",
            "Протокол ГЕНЕЗИС: искусственные организмы",
            "Организмы серии BIO не возникли в природе.",
            "Их конструировали из тканей сотрудников и Первичной культуры.",
            "Цель проекта в документах скрыта красной полосой.");
    public static final Item ARCHIVE_05 = registerDocument("archive_05",
            "Медицинская карта МЕДЕЯ",
            "Испытуемые: сотрудники смен 11–19. Согласия не оформлялись.",
            "Носитель сохраняет речь и привычки. Заражение скрывается неделями.",
            "Рекомендация: не доверять персоналу, прошедшему лечение.");
    public static final Item ARCHIVE_06 = registerDocument("archive_06",
            "Скрытый архив: Первичная культура",
            "Первичная культура — не угроза, а инструмент.",
            "ЭЙДОС собирает образцы, чтобы вырастить управляемый вариант.",
            "Комплекс НУЛЬ — не хранилище. Это инкубатор.");
    public static final Item ARCHIVE_07 = registerDocument("archive_07",
            "Комплекс НУЛЬ: заметка оператора",
            "Источник реагирует на шум и свет.",
            "Если ядро извлечь, ответ последует немедленно.",
            "Решение о судьбе культуры примет последняя команда.");

    public static final ItemGroup ITEM_GROUP = Registry.register(Registries.ITEM_GROUP,
            new Identifier(ContainmentProtocol.MOD_ID, "samples"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.containment_protocol.samples"))
                    .icon(() -> new ItemStack(FIELD_SCANNER))
                    .entries((context, entries) -> {
                        entries.add(FIELD_SCANNER);
                        entries.add(FLASHLIGHT);
                        entries.add(MEDKIT);
                        entries.add(MOTION_DETECTOR);
                        entries.add(PROTECTIVE_MASK);
                        entries.add(SUPPRESSION_DEVICE);
                        entries.add(NOISE_LURE);
                        entries.add(REINFORCED_CONTAINER);
                        entries.add(ModBlocks.FACILITY_TERMINAL);
                        entries.add(ModBlocks.BIOMASS_GROWTH);
                        entries.add(ModBlocks.BIOMASS_NODE);
                        entries.add(ModBlocks.GENESIS_PURIFICATION_CONSOLE);
                        entries.add(ModBlocks.FACILITY_POWER_SWITCH);
                        entries.add(ModBlocks.FACILITY_CAMERA);
                        entries.add(ModBlocks.EMERGENCY_LIGHT);
                        entries.add(ModBlocks.CONTAINMENT_DOOR_1);
                        entries.add(ModBlocks.CONTAINMENT_DOOR_2);
                        entries.add(ModBlocks.CONTAINMENT_DOOR_3);
                        entries.add(ACCESS_CARD_1);
                        entries.add(ACCESS_CARD_2);
                        entries.add(ACCESS_CARD_3);
                        entries.add(SAMPLE_TISSUE);
                        entries.add(SAMPLE_BLOOD);
                        entries.add(SAMPLE_PARASITE);
                        entries.add(SAMPLE_ORGAN);
                        entries.add(SAMPLE_INFECTED_CORE);
                        entries.add(SAMPLE_PRIMARY_CULTURE);
                        entries.add(SAMPLE_REACTOR);
                        entries.add(RESEARCH_LOG_01);
                        entries.add(ARCHIVE_03);
                        entries.add(ARCHIVE_04);
                        entries.add(ARCHIVE_05);
                        entries.add(ARCHIVE_06);
                        entries.add(ARCHIVE_07);
                        entries.add(RESEARCH_LOG_02);
                        entries.add(INCIDENT_REPORT_01);
                        entries.add(SECURITY_MEMO_01);
                    }).build());

    private ModItems() {}

    private static Item registerTimed(String id, int ticks, TimedUseItem.Check check, TimedUseItem.Effect effect,
                                      net.minecraft.sound.SoundEvent loop, float pitch) {
        return Registry.register(Registries.ITEM, new Identifier(ContainmentProtocol.MOD_ID, id),
                new TimedUseItem(new Item.Settings().maxCount(1), ticks, check, effect, loop, pitch));
    }

    private static Item registerEquipment(String id) {
        return Registry.register(Registries.ITEM,
                new Identifier(ContainmentProtocol.MOD_ID, id),
                new Item(new Item.Settings().maxCount(1)));
    }

    private static Item registerDocument(String id, String title, String... lines) {
        return Registry.register(Registries.ITEM,
                new Identifier(ContainmentProtocol.MOD_ID, id),
                new FacilityDocumentItem(new Item.Settings(), title, lines));
    }

    private static Item register(String id) {
        Item item = Registry.register(Registries.ITEM,
                new Identifier(ContainmentProtocol.MOD_ID, id),
                new Item(new Item.Settings().maxCount(16)));
        SAMPLE_IDS.put(item, id.substring("sample_".length()));
        return item;
    }

    public static String getSampleId(Item item) { return SAMPLE_IDS.get(item); }
    public static Item getSampleItem(String id) {
        for (Map.Entry<Item, String> entry : SAMPLE_IDS.entrySet()) {
            if (entry.getValue().equals(id)) return entry.getKey();
        }
        return null;
    }
    public static void register() {
        ContainmentProtocol.LOGGER.info("Registered samples, equipment and facility archive documents.");
    }
}