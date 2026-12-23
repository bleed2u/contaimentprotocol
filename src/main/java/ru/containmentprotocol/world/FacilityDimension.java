package ru.containmentprotocol.world;

import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import ru.containmentprotocol.ContainmentProtocol;

/** The void dimension that holds the hub (Сектор-0) and every procedurally generated facility level. */
public final class FacilityDimension {
    public static final RegistryKey<World> KEY = RegistryKey.of(RegistryKeys.WORLD, new Identifier(ContainmentProtocol.MOD_ID, "facility"));
    /** Hub floor level and centre. */
    public static final BlockPos HUB_ORIGIN = new BlockPos(0, 64, 0);

    private FacilityDimension() {}

    public static ServerWorld get(MinecraftServer server) { return server.getWorld(KEY); }
}
