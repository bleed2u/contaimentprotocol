package ru.containmentprotocol.item;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;
import ru.containmentprotocol.block.ModBlocks;

import java.util.HashMap;
import java.util.Map;

public final class ModItems {
    private static final Map<Item, String> SAMPLE_IDS = new HashMap<>();
    public static final Item SAMPLE_TISSUE = register("sample_tissue");
    public static final Item SAMPLE_BLOOD = register("sample_blood");
    public static final Item SAMPLE_PARASITE = register("sample_parasite");
    public static final Item SAMPLE_ORGAN = register("sample_organ");
    public static final Item SAMPLE_INFECTED_CORE = register("sample_infected_core");
    public static final Item SAMPLE_PRIMARY_CULTURE = register("sample_primary_culture");
    public static final Item ACCESS_CARD_1 = registerEquipment("access_card_1");
    public static final Item ACCESS_CARD_2 = registerEquipment("access_card_2");
    public static final Item ACCESS_CARD_3 = registerEquipment("access_card_3");
    public static final Item FIELD_SCANNER = Registry.register(Registries.ITEM,
            new Identifier(ContainmentProtocol.MOD_ID, "field_scanner"),
            new Item(new Item.Settings().maxCount(1)));

    public static final ItemGroup ITEM_GROUP = Registry.register(Registries.ITEM_GROUP,
            new Identifier(ContainmentProtocol.MOD_ID, "samples"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.containment_protocol.samples"))
                    .icon(() -> new ItemStack(FIELD_SCANNER))
                    .entries((context, entries) -> {
                        entries.add(FIELD_SCANNER);
                        entries.add(ModBlocks.FACILITY_TERMINAL);
                        entries.add(ModBlocks.FACILITY_POWER_SWITCH);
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
                    }).build());

    private ModItems() {}

    private static Item registerEquipment(String id) {
        return Registry.register(Registries.ITEM,
                new Identifier(ContainmentProtocol.MOD_ID, id),
                new Item(new Item.Settings().maxCount(1)));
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
        ContainmentProtocol.LOGGER.info("Registered containment protocol sample items and field scanner.");
    }
}