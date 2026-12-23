package ru.containmentprotocol.facility;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import ru.containmentprotocol.ContainmentProtocol;
import ru.containmentprotocol.block.*;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.expedition.*;
import static ru.containmentprotocol.facility.Building.*;

public final class FacilityRun extends PersistentState {
    public static final RegistryKey<World> WORLD=RegistryKey.of(RegistryKeys.WORLD,
            new Identifier(ContainmentProtocol.MOD_ID,"facilities"));
    // Fabric GameTest creates only a flat overworld. Tests supply that world explicitly.
    ServerWorld testWorld;
    private ServerWorld destination(MinecraftServer server) { return testWorld==null?server.getWorld(WORLD):testWorld; }
    private final GenerationSettings cfg=GenerationSettings.load();
    private NbtCompound data=new NbtCompound();
    private Building building;
    private Iterator<Map.Entry<Point,Tile>> pending;
    private int cursor;
    private long placementNanos;
    private long peakBatchNanos,requestedAt;
    private int waitTicks;
    private static final ChunkTicketType<ChunkPos> BUILD=ChunkTicketType.create(
            "containment_build",Comparator.comparingLong((ChunkPos c)->c.toLong()));
    private final Deque<ChunkPos> requested=new ArrayDeque<>();
    private final Set<ChunkPos> tickets=new LinkedHashSet<>();
    private boolean powered=true;
    private final Map<BlockPos,BlockState> lights=new HashMap<>();

    public static FacilityRun get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(tag->{
            var run=new FacilityRun();
            run.data=tag.copy();
            return run;
        },FacilityRun::new,"containment_facilities");
    }
    @Override public NbtCompound writeNbt(NbtCompound tag) {return tag.copyFrom(data);}
    private BlockPos base() {return new BlockPos(data.getInt("Plot")*448,testWorld==null?64:220,0);}
    private BlockPos pos(Point p) {return base().add(p.x(),p.y(),p.z());}
    public long lootKey(BlockPos p) {
        // Use an unused packed height outside all playable dimensions for the legacy position-only registry.
        return new BlockPos(p.getX(),p.getY()-1500,p.getZ()).asLong();
    }
    public net.minecraft.util.math.random.Random lootRandom(BlockPos p) {
        return net.minecraft.util.math.random.Random.create(data.getLong("Seed") ^
                p.subtract(base()).asLong()*0x9e3779b97f4a7c15L);
    }
    public int minimumValue(BlockPos p) {
        if(building==null) return 0;
        var local=p.subtract(base());
        Tile tile=building.tiles.get(new Point(local.getX(),local.getY(),local.getZ()));
        return tile!=null && tile.name().equals("@crate") ? data.getInt("Minimum"):0;
    }
    public boolean active() {return data.getBoolean("Active");}
    public boolean busy() {return active() && !data.getBoolean("Ready");}
    private void prepare() {
        var profile=FacilityProfile.byId(data.getString("Profile"));
        var plan=FacilityPlan.make(data.getLong("Seed"),profile,data.getBoolean("Vertical"));
        building=new Building(plan,Quality.valueOf(data.getString("Quality")),data.getBoolean("Extras"));
        lights.clear();
        powered=true;
        pending=building.tiles.entrySet().iterator();
        cursor=0;
        placementNanos=0;
        peakBatchNanos=0;
        requestedAt=System.nanoTime();
        waitTicks=0;
        if(busy()) {
            var chunks=new LinkedHashSet<ChunkPos>();
            for(Point p:building.tiles.keySet()) chunks.add(new ChunkPos(pos(p)));
            requested.addAll(chunks);
        }
        for(var e:building.tiles.entrySet()) {
            String n=e.getValue().name();
            if(MAINS.contains(n)) lights.put(pos(e.getKey()),state(e.getValue()));
        }
        int resume=data.getInt("Cursor");
        while(cursor<resume && pending.hasNext()) {pending.next();cursor++;}
        if(!busy()) pending=null;
    }
    private static final Set<String> MAINS=Set.of("strip","twin","surgical","cage","cold","pendant","grid");

    public boolean start(MinecraftServer server,Long seed,boolean manual) {
        ProtocolState s=ProtocolState.get(server);
        if(s.getPhase().isActive() || active() || data.contains("Viewer")) return false;
        if(manual || seed==null && !cfg.generatedRaids) {
            s.startExpedition();
            return true;
        }
        if(destination(server)==null || data.getInt("Plot")>=66000) {
            server.getPlayerManager().broadcast(Text.literal("CP: измерение facilities недоступно. /cp start manual"),false);
            return false;
        }
        data.putInt("Plot",data.getInt("Plot")+1);
        data.putLong("Seed",seed!=null?seed:server.getOverworld().getRandom().nextLong());
        data.putString("Profile",s.getFacilityProfile().id());
        data.putString("Quality",cfg.generationQuality.name());
        data.putBoolean("Vertical",cfg.enableVerticalGeneration);
        data.putBoolean("Extras",cfg.enableSmallProps);
        data.putBoolean("Active",true);
        data.putBoolean("Ready",false);
        data.putInt("Cursor",0);
        markDirty();
        try {
            prepare();
        } catch(RuntimeException ex) {
            data.putBoolean("Active",false);
            ContainmentProtocol.LOGGER.error("Facility planning failed",ex);
            return false;
        }
        s.startExpedition();
        server.getPlayerManager().broadcast(Text.literal("CP • "+stats()),false);
        return true;
    }

    public String stats() {
        if(building==null) return "Нет активного комплекса";
        return building.plan.profile()+" / "+building.plan.layout()+" • seed "+building.plan.seed()+
                " • "+building.plan.rooms().size()+" комнат • "+cursor+"/"+building.tiles.size()+" блоков";
    }

    static BlockState state(Tile t) {
        Direction f=Direction.fromHorizontal(t.turn());
        return switch(t.name()) {
            case "@terminal","@upper" -> ModBlocks.FACILITY_TERMINAL.getDefaultState().with(FacilityTerminalBlock.HALF,
                    t.name().equals("@upper")?DoubleBlockHalf.UPPER:DoubleBlockHalf.LOWER);
            case "@power" -> ModBlocks.FACILITY_POWER_SWITCH.getDefaultState().with(FacilityPowerSwitchBlock.POWERED,true);
            case "@purge" -> ModBlocks.GENESIS_PURIFICATION_CONSOLE.getDefaultState();
            case "@node" -> ModBlocks.BIOMASS_NODE.getDefaultState();
            case "@growth" -> ModBlocks.BIOMASS_GROWTH.getDefaultState();
            case "@crate","@bonus" -> Blocks.BARREL.getDefaultState().with(BarrelBlock.FACING,Direction.UP);
            case "@step" -> Blocks.POLISHED_ANDESITE_STAIRS.getDefaultState().with(StairsBlock.FACING,f);
            case "@rail" -> Blocks.IRON_BARS.getDefaultState().with(PaneBlock.EAST,true).with(PaneBlock.WEST,true);
            case "@alarm" -> ModBlocks.EMERGENCY_LIGHT.getDefaultState();
            case "@camera" -> ModBlocks.FACILITY_CAMERA.getDefaultState();
            case "@sign" -> Blocks.DARK_OAK_WALL_SIGN.getDefaultState().with(WallSignBlock.FACING,f);
            case "@door1","@door2","@door3","@top1","@top2","@top3" -> {
                DoorBlock door=t.name().endsWith("1")?ModBlocks.CONTAINMENT_DOOR_1:
                        t.name().endsWith("2")?ModBlocks.CONTAINMENT_DOOR_2:ModBlocks.CONTAINMENT_DOOR_3;
                yield door.getDefaultState().with(DoorBlock.FACING,f).with(DoorBlock.HALF,
                        t.name().startsWith("@top")?DoubleBlockHalf.UPPER:DoubleBlockHalf.LOWER);
            }
            default -> Environment.state(t.name(),f);
        };
    }

    private void place(ServerWorld world,Point point,Tile tile) {
        BlockPos p=pos(point);
        BlockState block=state(tile);
        if(!world.getWorldBorder().contains(p) || !world.getBlockState(p).isAir() && !world.getBlockState(p).isOf(block.getBlock()))
            throw new IllegalStateException("Occupied plot "+p);
        world.setBlockState(p,block,Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        if(!world.getBlockState(p).isOf(block.getBlock())) throw new IllegalStateException("Failed placement "+p);
        if(tile.name().equals("@sign") && world.getBlockEntity(p) instanceof SignBlockEntity sign) {
            var r=building.signs.get(point);
            sign.setText(sign.getFrontText().withMessage(0,Text.literal(r.label()))
                    .withMessage(1,Text.literal(r.suite().name().replace('_',' ')))
                    .withMessage(2,Text.literal(r.id()==0?"EXIT":"LEVEL "+(r.y()==0?1:2)))
                    .withColor(net.minecraft.util.DyeColor.WHITE).withGlowing(true),true);
            sign.setWaxed(true);
            sign.markDirty();
        }
    }

    public boolean validate(ServerWorld world) {
        if(world==null || building==null || busy()) return false;
        building.validate();
        for(var room:building.plan.rooms()) {
            BlockPos p=base().add(room.x(),room.y()+1,room.z());
            if(!world.isSpaceEmpty(new Box(p).expand(.5,0,.5).stretch(0,1.8,0))) return false;
        }
        for(var link:building.plan.links()) {
            var a=link.a();
            var b=link.b();
            int dx=Integer.signum(b.x()-a.x()), dz=Integer.signum(b.z()-a.z());
            for(int t=1;t<26;t++) {
                int y=a.y()+Integer.signum(b.y()-a.y())*Math.max(0,Math.min(6,t-10));
                var p=base().add(a.x()+dx*t,y+1,a.z()+dz*t);
                // Check the entire lateral 3 x 3 cross-section, including both portal lintels.
                if(!world.isSpaceEmpty(new Box(p).expand(Math.abs(dz),0,Math.abs(dx)).stretch(0,1.8,0))) {
                    ContainmentProtocol.LOGGER.warn("Blocked passage at {}",p);
                    return false;
                }
                if(world.getBlockState(p.down()).isAir()) return false;
            }
        }
        for(Point target:building.targets) {
            if(!world.getBlockState(pos(target)).isOf(state(building.tiles.get(target)).getBlock())) return false;
            boolean access=false;
            for(Direction d:Direction.Type.HORIZONTAL) {
                BlockPos p=pos(target).offset(d);
                if(world.getBlockState(p.down()).isSolidBlock(world,p.down()) &&
                        world.isSpaceEmpty(new Box(p).stretch(0,0.9,0))) access=true;
            }
            if(!access) return false;
        }
        return true;
    }

    private void release(ServerWorld world) {
        if(world!=null) for(var chunk:tickets) world.getChunkManager().removeTicket(BUILD,chunk,0,chunk);
        requested.clear();
        tickets.clear();
    }

    private void buildBatch(ServerWorld world, ProtocolState state) {
        // Request FULL chunks in small groups. A ticket at radius zero does not enable entity ticking.
        if(++waitTicks>60000 || System.nanoTime()-requestedAt>90_000_000_000L) throw new IllegalStateException("Facility build timeout");
        for(int i=0;i<3 && !requested.isEmpty();i++) {
            ChunkPos chunk=requested.removeFirst();
            tickets.add(chunk);
            world.getChunkManager().addTicket(BUILD,chunk,0,chunk);
        }
        if(!requested.isEmpty()) return;
        for(var chunk:tickets) if(world.getChunkManager().getWorldChunk(chunk.x,chunk.z)==null) return;
        long start=System.nanoTime();
        for(int n=0;n<cfg.blocksPerTick && pending.hasNext();n++) {
            var next=pending.next();
            place(world,next.getKey(),next.getValue());
            cursor++;
            if((n&15)==15 && System.nanoTime()-start>8_000_000L) break;
        }
        long elapsed=System.nanoTime()-start;
        placementNanos+=elapsed;
        peakBatchNanos=Math.max(peakBatchNanos,elapsed);
        data.putInt("Cursor",cursor);
        markDirty();
        if(pending.hasNext()) return;
        pending=null;
        data.putBoolean("Ready",true);
        if(!validate(world)) throw new IllegalStateException("World validation failed");
        for(var e:building.tiles.entrySet()) if(e.getValue().name().equals("@crate") || e.getValue().name().equals("@bonus"))
            state.registerLootCrate(lootKey(pos(e.getKey())));
        long count=building.targets.stream().filter(p->building.tiles.get(p).name().equals("@crate")).count();
        data.putInt("Minimum",(int)Math.min(5200,(state.getQuota()+count-1)/count));
        release(world);
        ContainmentProtocol.LOGGER.info("Facility ready {} placement {} ms, peak batch {} ms, elapsed {} ms, {} ticks including preparation",
                stats(),placementNanos/1_000_000,peakBatchNanos/1_000_000,(System.nanoTime()-requestedAt)/1_000_000,waitTicks);
        world.getServer().getPlayerManager().broadcast(Text.literal("CP • Комплекс готов. Начните исследование через терминал или /cp explore"),false);
    }

    public void tick(MinecraftServer server,ProtocolState state) {
        ServerWorld world=destination(server);
        if(active() && world==null) state.resetExpedition();
        if(active() && state.getPhase().isActive() && world!=null) {
            try {
                if(building==null) prepare();
                if(busy()) {buildBatch(world,state);return;}
            } catch(RuntimeException ex) {
                ContainmentProtocol.LOGGER.error("Facility generation aborted {}",stats(),ex);
                state.resetExpedition();
                server.getPlayerManager().broadcast(Text.literal("CP • Ошибка генерации. См. журнал сервера."),false);
                release(world);
                finish(state);
                return;
            }
            if(powered!=state.isFacilityPowerOnline() || server.getTicks()%80==0 && !world.getPlayers().isEmpty()) {
                powered=state.isFacilityPowerOnline();
                for(var e:lights.entrySet()) {
                    BlockPos p=e.getKey();
                    if(!world.isChunkLoaded(p)) continue;
                    BlockState off=Environment.state("failed",Direction.SOUTH);
                    BlockState current=world.getBlockState(p);
                    if(current.equals(powered?off:e.getValue())) world.setBlockState(p,powered?e.getValue():off,Block.NOTIFY_LISTENERS);
                }
            }
            if(state.getPhase()==ExpeditionPhase.EXPLORATION) {
                for(ServerPlayerEntity player:server.getPlayerManager().getPlayerList()) {
                    if(player.isSpectator() || !player.isAlive()) continue;
                    if(!data.contains(player.getUuidAsString()) || player.getServerWorld()==world &&
                            Math.abs(player.getX()-base().getX())>220) enter(player,world,0);
                    if(cfg.environmentalSounds && server.getTicks()%320==0 && player.getServerWorld()==world) ambience(player);
                }
            }
        } else if(active()) {release(world);finish(state);}
        if(!active()) for(ServerPlayerEntity player:server.getPlayerManager().getPlayerList()) {
            if(!data.getString("Viewer").equals(player.getUuidAsString())) returnPlayer(player);
        }
    }

    private void ambience(ServerPlayerEntity player) {
        for(var r:building.plan.rooms()) {
            if(Math.abs(player.getX()-base().getX()-r.x())>r.w() || Math.abs(player.getZ()-r.z())>r.d()) continue;
            SoundEvent sound=r.state()==FacilityPlan.State.INFESTED?SoundEvents.BLOCK_SCULK_SENSOR_CLICKING:
                    !powered || r.state()==FacilityPlan.State.LEAK?SoundEvents.BLOCK_POINTED_DRIPSTONE_DRIP_WATER:
                    r.suite().zone.equals("TEC")?SoundEvents.BLOCK_BEACON_AMBIENT:SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
            player.playSound(sound,SoundCategory.AMBIENT,.18f,.6f);
            break;
        }
    }

    private void finish(ProtocolState state) {
        if(building!=null) for(var e:building.tiles.entrySet()) {
            String name=e.getValue().name();
            if(name.equals("@crate") || name.equals("@bonus")) state.unregisterLootCrate(lootKey(pos(e.getKey())));
        }
        data.putBoolean("Active",false);
        lights.clear();
        building=null;
        pending=null;
        markDirty();
    }

    public boolean enter(ServerPlayerEntity player,ServerWorld world,int id) {
        if(world==null || busy() || building==null || id<0 || id>=building.plan.rooms().size()) return false;
        var room=building.plan.rooms().get(id);
        BlockPos p=base().add(room.x(),room.y()+1,room.z());
        if(!world.isSpaceEmpty(new Box(p).stretch(0,1,0))) return false;
        transport(player,world,p);
        return true;
    }

    private void transport(ServerPlayerEntity player,ServerWorld world,BlockPos p) {
        String key=player.getUuidAsString();
        if(!data.contains(key)) {
            NbtCompound home=new NbtCompound();
            home.putString("World",player.getServerWorld().getRegistryKey().getValue().toString());
            home.putDouble("X",player.getX());
            home.putDouble("Y",player.getY());
            home.putDouble("Z",player.getZ());
            home.putFloat("Yaw",player.getYaw());
            home.putFloat("Pitch",player.getPitch());
            data.put(key,home);
            markDirty();
        }
        player.teleport(world,p.getX()+.5,p.getY(),p.getZ()+.5,180,0);
    }

    public int preview(ServerPlayerEntity player,String name) {
        if(name.equals("leave")) {
            data.remove("Viewer");
            markDirty();
            return 1;
        }
        MinecraftServer server=player.getServer();
        var state=ProtocolState.get(server);
        ServerWorld world=destination(server);
        if(active() || state.getPhase().isActive() || data.contains("Viewer") ||
                world==null || data.getInt("Plot")>=66000) return 0;
        boolean gallery=name.equals("gallery");
        Suite suite;
        try { suite=gallery?Suite.ARRIVAL:Suite.valueOf(name.toUpperCase(Locale.ROOT)); }
        catch(IllegalArgumentException ex) {return 0;}
        data.putInt("Plot",data.getInt("Plot")+1);
        markDirty();
        if(gallery) {
            int row=0;
            for(String asset:Environment.names()) {
                int x=(row%8)*10-40,z=(row/8)*4-44;
                for(int i=0;i<10;i++) for(int j=0;j<4;j++) {
                    var floor=base().add(x+i,0,z+j);
                    if(!world.getBlockState(floor).isAir() || !world.getBlockState(floor.up()).isAir()) return 0;
                    world.setBlockState(floor,Environment.state(j==0?"adm_track":"adm_tile",Direction.SOUTH),Block.NOTIFY_LISTENERS);
                    if(j==1 && i%2==1 && i<8)
                        world.setBlockState(floor.up(),Environment.state(asset,Direction.fromHorizontal(i/2)),Block.NOTIFY_LISTENERS);
                }
                row++;
            }
        } else {
            var room=new FacilityPlan.Room(1,0,0,0,8,8,suite.height,FacilityPlan.Form.CHAMFER,
                    suite,FacilityPlan.State.OPERATIONAL,0);
            var local=new Building(new FacilityPlan(1,state.getFacilityProfile(),FacilityPlan.Layout.SPINE,
                    List.of(room),List.of()),Quality.ULTRA,true);
            local.tiles.forEach((point,tile)->place(world,point,tile));
        }
        data.putString("Viewer",player.getUuidAsString());
        transport(player,world,base().up());
        player.sendMessage(Text.literal("CP • /cp debug leave"),false);
        return 1;
    }

    private void returnPlayer(ServerPlayerEntity player) {
        String key=player.getUuidAsString();
        if(!data.contains(key) || !player.isAlive()) return;
        NbtCompound home=data.getCompound(key);
        var world=player.getServer().getWorld(RegistryKey.of(RegistryKeys.WORLD,new Identifier(home.getString("World"))));
        if(world==null) return;
        if(player.getServerWorld().getRegistryKey().equals(WORLD))
            player.teleport(world,home.getDouble("X"),home.getDouble("Y"),home.getDouble("Z"),home.getFloat("Yaw"),home.getFloat("Pitch"));
        data.remove(key);
        markDirty();
    }
}
