package ru.containmentprotocol.block;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSetType;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.TallBlockItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;

public final class ModBlocks {
    public static final FacilityTerminalBlock FACILITY_TERMINAL = registerTall("facility_terminal",
            new FacilityTerminalBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)
                    .strength(4.0f, 6.0f).requiresTool().nonOpaque().sounds(BlockSoundGroup.METAL)));

    public static final GenesisBiomassBlock BIOMASS_GROWTH = (GenesisBiomassBlock) register("biomass_growth",
            new GenesisBiomassBlock(false, AbstractBlock.Settings.copy(Blocks.NETHER_WART_BLOCK)
                    .strength(0.8f).ticksRandomly().sounds(BlockSoundGroup.SLIME)));

    public static final GenesisBiomassBlock BIOMASS_NODE = (GenesisBiomassBlock) register("biomass_node",
            new GenesisBiomassBlock(true, AbstractBlock.Settings.copy(Blocks.CRYING_OBSIDIAN)
                    .strength(2.5f, 3.0f).requiresTool().nonOpaque().ticksRandomly().sounds(BlockSoundGroup.SLIME)));

    public static final Block GENESIS_PURIFICATION_CONSOLE = register("genesis_purification_console",
            new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)
                    .strength(4.0f, 6.0f).requiresTool().nonOpaque().sounds(BlockSoundGroup.METAL)));

    public static final FacilityPowerSwitchBlock FACILITY_POWER_SWITCH =
            (FacilityPowerSwitchBlock) register("facility_power_switch",
                    new FacilityPowerSwitchBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)
                            .strength(4.0f, 6.0f).requiresTool().nonOpaque().sounds(BlockSoundGroup.METAL)));

    public static final Block FACILITY_CAMERA = register("facility_camera",
            new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)
                    .strength(3.0f, 6.0f).requiresTool().nonOpaque().sounds(BlockSoundGroup.METAL)));

    public static final FacilityEmergencyLightBlock EMERGENCY_LIGHT =
            (FacilityEmergencyLightBlock) register("emergency_light",
                    new FacilityEmergencyLightBlock(AbstractBlock.Settings.copy(Blocks.REDSTONE_LAMP)
                            .strength(2.0f).nonOpaque().sounds(BlockSoundGroup.METAL)));

    public static final DoorBlock CONTAINMENT_DOOR_1 = registerDoor("containment_door_1");
    public static final DoorBlock CONTAINMENT_DOOR_2 = registerDoor("containment_door_2");
    public static final DoorBlock CONTAINMENT_DOOR_3 = registerDoor("containment_door_3");

    private ModBlocks() {}

    static Block register(String id, Block block) {
        Identifier identifier = new Identifier(ContainmentProtocol.MOD_ID, id);
        Registry.register(Registries.BLOCK, identifier, block);
        Registry.register(Registries.ITEM, identifier, new BlockItem(block, new Item.Settings()));
        return block;
    }

    private static FacilityTerminalBlock registerTall(String id, FacilityTerminalBlock block) {
        Identifier identifier = new Identifier(ContainmentProtocol.MOD_ID, id);
        Registry.register(Registries.BLOCK, identifier, block);
        Registry.register(Registries.ITEM, identifier, new TallBlockItem(block, new Item.Settings()));
        return block;
    }

    private static DoorBlock registerDoor(String id) {
        DoorBlock block = new DoorBlock(AbstractBlock.Settings.copy(Blocks.IRON_DOOR)
                .strength(5.0f, 6.0f).requiresTool().nonOpaque(), BlockSetType.IRON);
        Identifier identifier = new Identifier(ContainmentProtocol.MOD_ID, id);
        Registry.register(Registries.BLOCK, identifier, block);
        Registry.register(Registries.ITEM, identifier, new TallBlockItem(block, new Item.Settings()));
        return block;
    }

    public static void register() {
        Environment.registerAll();
        ContainmentProtocol.LOGGER.info("Registered facility blocks, cameras, emergency lights and access doors.");
    }
}