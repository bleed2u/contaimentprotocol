package ru.containmentprotocol.expedition;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.item.Item;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import ru.containmentprotocol.block.ModBlocks;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.item.ModItems;
public final class FacilityAccessSystem {
 private FacilityAccessSystem(){}
 public static void register(){UseBlockCallback.EVENT.register((player,world,hand,hit)->{
  if(world.isClient||!(player instanceof ServerPlayerEntity sp))return ActionResult.PASS;
  BlockPos pos=hit.getBlockPos();BlockState block=world.getBlockState(pos);int required=getRequiredLevel(block.getBlock());if(required==0)return ActionResult.PASS;
  ProtocolState state=ProtocolState.get(sp.getServer());
  if(state.isFacilityLockdown()){closeDoorIfOpen(world,pos,block);;world.playSound(null,pos,net.minecraft.sound.SoundEvents.BLOCK_IRON_DOOR_CLOSE,net.minecraft.sound.SoundCategory.BLOCKS,.6f,.55f);return ActionResult.FAIL;}
  if(!state.isFacilityPowerOnline()){;return ActionResult.FAIL;}
  int card=getCardLevel(sp);if(card<required){;world.playSound(null,pos,net.minecraft.sound.SoundEvents.BLOCK_IRON_DOOR_CLOSE,net.minecraft.sound.SoundCategory.BLOCKS,.5f,.7f);return ActionResult.FAIL;}
  boolean opening=!block.get(DoorBlock.OPEN);((ServerWorld)world).spawnParticles(ParticleTypes.ELECTRIC_SPARK,pos.getX()+.5,pos.getY()+1.0,pos.getZ()+.5,5,.12,.18,.12,.01);
  BlockPos lower=block.get(DoorBlock.HALF)==DoubleBlockHalf.UPPER?pos.down():pos;
  ((DoorBlock)block.getBlock()).setOpen(player,world,world.getBlockState(lower),lower,opening);
  return ActionResult.SUCCESS;
 });}
 private static int getRequiredLevel(net.minecraft.block.Block b){if(b==ModBlocks.CONTAINMENT_DOOR_1)return 1;if(b==ModBlocks.CONTAINMENT_DOOR_2)return 2;if(b==ModBlocks.CONTAINMENT_DOOR_3)return 3;return 0;}
 private static void closeDoorIfOpen(net.minecraft.world.World w,BlockPos p,BlockState s){if(!(s.getBlock() instanceof DoorBlock)||!s.get(DoorBlock.OPEN))return;BlockPos low=s.get(DoorBlock.HALF)==DoubleBlockHalf.UPPER?p.down():p;BlockPos up=low.up();BlockState a=w.getBlockState(low),b=w.getBlockState(up);if(a.getBlock() instanceof DoorBlock&&a.get(DoorBlock.OPEN))w.setBlockState(low,a.with(DoorBlock.OPEN,false),3);if(b.getBlock() instanceof DoorBlock&&b.get(DoorBlock.OPEN))w.setBlockState(up,b.with(DoorBlock.OPEN,false),3);}
 private static int getCardLevel(ServerPlayerEntity p){if(has(p,ModItems.ACCESS_CARD_3))return 3;if(has(p,ModItems.ACCESS_CARD_2))return 2;if(has(p,ModItems.ACCESS_CARD_1))return 1;return 0;}
 private static boolean has(ServerPlayerEntity p,Item i){if(p.getMainHandStack().isOf(i)||p.getOffHandStack().isOf(i))return true;for(int s=0;s<p.getInventory().size();s++)if(p.getInventory().getStack(s).isOf(i))return true;return false;}
}