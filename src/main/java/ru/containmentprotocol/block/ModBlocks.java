package ru.containmentprotocol.block;
import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;
public final class ModBlocks {
 public static final Block FACILITY_TERMINAL=register("facility_terminal",new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(4.0f,6.0f).requiresTool().sounds(BlockSoundGroup.METAL)));
 public static final FacilityPowerSwitchBlock FACILITY_POWER_SWITCH=(FacilityPowerSwitchBlock)register("facility_power_switch",new FacilityPowerSwitchBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(4.0f,6.0f).requiresTool().sounds(BlockSoundGroup.METAL)));
 public static final DoorBlock CONTAINMENT_DOOR_1=registerDoor("containment_door_1");
 public static final DoorBlock CONTAINMENT_DOOR_2=registerDoor("containment_door_2");
 public static final DoorBlock CONTAINMENT_DOOR_3=registerDoor("containment_door_3");
 private ModBlocks(){}
 private static Block register(String id,Block block){Identifier key=new Identifier(ContainmentProtocol.MOD_ID,id);Registry.register(Registries.BLOCK,key,block);Registry.register(Registries.ITEM,key,new BlockItem(block,new Item.Settings()));return block;}
 private static DoorBlock registerDoor(String id){DoorBlock block=new DoorBlock(BlockSetType.IRON,AbstractBlock.Settings.copy(Blocks.IRON_DOOR).strength(5.0f,6.0f).requiresTool().nonOpaque());Identifier key=new Identifier(ContainmentProtocol.MOD_ID,id);Registry.register(Registries.BLOCK,key,block);Registry.register(Registries.ITEM,key,new TallBlockItem(block,new Item.Settings()));return block;}
 public static void register(){ContainmentProtocol.LOGGER.info("Registered dedicated facility blocks and three access-controlled doors.");}
}