package ru.containmentprotocol.block;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.*;
import net.minecraft.world.BlockView;
import ru.containmentprotocol.ContainmentProtocol;

/** The manifest is shipped with the mod. Shapes are baked once for all four facings. */
public final class Environment extends Block {
    private static final Map<String,Block> BLOCKS = new LinkedHashMap<>();
    private final VoxelShape[] shapes = new VoxelShape[4];

    static void registerAll() {
        try (var input = Environment.class.getResourceAsStream("/environment.json");
             var reader = new InputStreamReader(Objects.requireNonNull(input), StandardCharsets.UTF_8)) {
            JsonParser.parseReader(reader).getAsJsonObject().entrySet().forEach(entry -> {
                JsonObject def=entry.getValue().getAsJsonObject();
                JsonArray boxes=def.getAsJsonArray("boxes");
                int light=def.get("light").getAsInt();
                Settings settings=Settings.copy(Blocks.IRON_BLOCK).strength(2).luminance(s -> light);
                Block block=boxes.size()==0 ? new Block(settings) : new Environment(settings.nonOpaque(),boxes);
                BLOCKS.put(entry.getKey(),ModBlocks.register("env_"+entry.getKey(),block));
            });
            ContainmentProtocol.LOGGER.info("Loaded {} environment blocks",BLOCKS.size());
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    public static Set<String> names() { return Collections.unmodifiableSet(BLOCKS.keySet()); }

    public static BlockState state(String name,Direction facing) {
        Block b=Objects.requireNonNull(BLOCKS.get(name),name);
        return b instanceof Environment ? b.getDefaultState().with(Properties.HORIZONTAL_FACING,facing) : b.getDefaultState();
    }

    private Environment(Settings settings,JsonArray boxes) {
        super(settings);
        setDefaultState(getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.SOUTH));
        Arrays.fill(shapes,VoxelShapes.empty());
        for (JsonElement entry:boxes) {
            JsonArray box=entry.getAsJsonArray();
            double x=box.get(0).getAsDouble(), y=box.get(1).getAsDouble(), z=box.get(2).getAsDouble();
            double u=box.get(3).getAsDouble(), v=box.get(4).getAsDouble(), w=box.get(5).getAsDouble();
            for(int i=0;i<4;i++) {
                shapes[i]=VoxelShapes.union(shapes[i],createCuboidShape(x,y,z,u,v,w));
                double a=x,c=u;
                x=16-w; u=16-z; z=a; w=c;
            }
        }
    }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder) {
        builder.add(Properties.HORIZONTAL_FACING);
    }
    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(Properties.HORIZONTAL_FACING,context.getHorizontalPlayerFacing().getOpposite());
    }
    @Override public BlockState rotate(BlockState s,BlockRotation rotation) {
        return s.with(Properties.HORIZONTAL_FACING,rotation.rotate(s.get(Properties.HORIZONTAL_FACING)));
    }
    @Override public BlockState mirror(BlockState s,BlockMirror mirror) {
        return rotate(s,mirror.getRotation(s.get(Properties.HORIZONTAL_FACING)));
    }
    @Override public VoxelShape getOutlineShape(BlockState state,BlockView world,BlockPos pos,ShapeContext context) {
        return shapes[state.get(Properties.HORIZONTAL_FACING).getHorizontal()];
    }
    @Override public VoxelShape getCollisionShape(BlockState state,BlockView world,BlockPos pos,ShapeContext context) {
        return getOutlineShape(state,world,pos,context);
    }
}
