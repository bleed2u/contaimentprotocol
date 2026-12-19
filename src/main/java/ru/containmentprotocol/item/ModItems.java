package ru.containmentprotocol.item;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;

public final class ModItems {
    public static final Item SAMPLE_TISSUE = register("sample_tissue");
    public static final Item SAMPLE_BLOOD = register("sample_blood");
    public static final Item SAMPLE_PARASITE = register("sample_parasite");
    public static final Item SAMPLE_ORGAN = register("sample_organ");
    public static final Item SAMPLE_INFECTED_CORE = register("sample_infected_core");
    public static final Item SAMPLE_PRIMARY_CULTURE = register("sample_primary_culture");

    public static final ItemGroup ITEM_GROUP = Registry.register(Registries.ITEM_GROUP,
            new Identifier(ContainmentProtocol.MOD_ID, "samples"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.containment_protocol.samples"))
                    .icon(() -> new ItemStack(SAMPLE_TISSUE))
                    .entries((context, entries) -> {
                        entries.add(SAMPLE_TISSUE);
                        entries.add(SAMPLE_BLOOD);
                        entries.add(SAMPLE_PARASITE);
                        entries.add(SAMPLE_ORGAN);
                        entries.add(SAMPLE_INFECTED_CORE);
                        entries.add(SAMPLE_PRIMARY_CULTURE);
                    })
                    .build());

    private ModItems() {}

    private static Item register(String id) {
        return Registry.register(Registries.ITEM,
                new Identifier(ContainmentProtocol.MOD_ID, id),
                new Item(new Item.Settings().maxCount(16)));
    }

    public static void register() {
        ContainmentProtocol.LOGGER.info("Registering containment protocol items and item group.");
    }
}
