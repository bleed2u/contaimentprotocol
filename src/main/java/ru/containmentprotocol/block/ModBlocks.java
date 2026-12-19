package ru.containmentprotocol.block;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;

public final class ModBlocks {
    public static final Block FACILITY_TERMINAL = register("facility_terminal",
            new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)
                    .strength(4.0f, 6.0f).requiresTool().sounds(BlockSoundGroup.METAL)));

    public static final FacilityPowerSwitchBlock FACILITY_POWER_SWITCH =
            (FacilityPowerSwitchBlock) register("facility_power_switch",
                    new FacilityPowerSwitchBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)
                            .strength(4.0f, 6.0f).requiresTool().sounds(BlockSoundGroup.METAL)));

    private ModBlocks() {}

    private static Block register(String id, Block block) {
        Identifier identifier = new Identifier(ContainmentProtocol.MOD_ID, id);
        Registry.register(Registries.BLOCK, identifier, block);
        Registry.register(Registries.ITEM, identifier, new BlockItem(block, new Item.Settings()));
        return block;
    }

    public static void register() {
        ContainmentProtocol.LOGGER.info("Registered dedicated facility blocks.");
    }
}
