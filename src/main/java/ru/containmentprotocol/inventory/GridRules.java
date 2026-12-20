package ru.containmentprotocol.inventory;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;
import ru.containmentprotocol.item.ModItems;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Grid ("Tetris") backpack. The 27 main inventory slots (indices 9..35) form a {@link #COLS}x{@link #ROWS} grid.
 * An item sits in its top-left "anchor" slot and occupies a footprint of w x h cells; the other covered slots
 * must stay empty. Players cannot create overlaps in the tactical screen, and the server repairs any overlap that
 * still happens (shift-click, pickups, loot) by moving the offending stack to the first free spot.
 * The hotbar, armour and off-hand slots are plain 1x1 slots.
 */
public final class GridRules {
    public static final int COLS = 9, ROWS = 3, FIRST = 9, HANDS = 3;
    private static final Map<Item, int[]> FOOTPRINTS = new HashMap<>();

    static {
        put(ModItems.SAMPLE_TISSUE, 1, 1);
        put(ModItems.SAMPLE_BLOOD, 1, 1);
        put(ModItems.SAMPLE_PARASITE, 1, 2);
        put(ModItems.SAMPLE_ORGAN, 2, 1);
        put(ModItems.SAMPLE_INFECTED_CORE, 2, 2);
        put(ModItems.SAMPLE_PRIMARY_CULTURE, 2, 2);
        put(ModItems.SAMPLE_REACTOR, 2, 3);
        put(ModItems.FLASHLIGHT, 1, 2);
        put(ModItems.MOTION_DETECTOR, 1, 2);
        put(ModItems.FIELD_SCANNER, 1, 2);
        put(ModItems.MEDKIT, 2, 1);
        put(ModItems.SUPPRESSION_DEVICE, 2, 2);
        put(ModItems.REINFORCED_CONTAINER, 1, 2);
        put(ModItems.PROTECTIVE_MASK, 2, 1);
    }

    /** C2S: rotate an item by 90 degrees. Payload: int slot id (9..35 = backpack cell) or -1 for the carried stack. */
    public static final Identifier ROTATE = new Identifier(ContainmentProtocol.MOD_ID, "rotate_item");
    private static final String ROT_TAG = "CpRot";

    private GridRules() {}

    public static boolean rotated(ItemStack stack) {
        return !stack.isEmpty() && stack.hasNbt() && stack.getNbt().getBoolean(ROT_TAG);
    }

    private static void toggle(ItemStack stack) {
        if (rotated(stack)) {
            NbtCompound nbt = stack.getNbt();
            nbt.remove(ROT_TAG);
            if (nbt.isEmpty()) stack.setNbt(null);
        } else {
            stack.getOrCreateNbt().putBoolean(ROT_TAG, true);
        }
    }

    private static void rotate(ServerPlayerEntity player, int slotId) {
        ScreenHandler handler = player.currentScreenHandler;
        if (slotId == -1) {
            ItemStack cursor = handler.getCursorStack();
            int[] f = footprint(cursor);
            if (cursor.isEmpty() || f[0] == f[1]) return;
            toggle(cursor);
            handler.syncState();
            return;
        }
        if (slotId < FIRST || slotId >= FIRST + COLS * ROWS) return;
        PlayerInventory inv = player.getInventory();
        ItemStack stack = inv.getStack(slotId);
        if (stack.isEmpty()) return;
        ItemStack test = stack.copy();
        toggle(test);
        int[] f = footprint(test);
        if (f[0] == f[1]) return;
        int me = slotId - FIRST;
        boolean[][] occ = new boolean[ROWS][COLS];
        for (int i = 0; i < COLS * ROWS; i++) {
            if (i == me) continue;
            ItemStack o = inv.getStack(FIRST + i);
            if (o.isEmpty()) continue;
            int[] g = footprint(o);
            int c = i % COLS, r = i / COLS;
            for (int rr = r; rr < Math.min(ROWS, r + g[1]); rr++)
                for (int cc = c; cc < Math.min(COLS, c + g[0]); cc++) occ[rr][cc] = true;
        }
        if (!fits(occ, me % COLS, me / COLS, f[0], f[1])) return;
        toggle(stack);
        inv.markDirty();
        handler.sendContentUpdates();
    }

    private static void put(Item item, int w, int h) { FOOTPRINTS.put(item, new int[]{w, h}); }

    /** {width, height} in cells; unknown items are 1x1. */
    public static int[] footprint(ItemStack stack) {
        int[] f = stack.isEmpty() ? null : FOOTPRINTS.get(stack.getItem());
        if (f == null) return new int[]{1, 1};
        return rotated(stack) ? new int[]{f[1], f[0]} : f;
    }

    public static boolean fits(boolean[][] occupied, int col, int row, int w, int h) {
        if (col < 0 || row < 0 || col + w > COLS || row + h > ROWS) return false;
        for (int r = row; r < row + h; r++) for (int c = col; c < col + w; c++) if (occupied[r][c]) return false;
        return true;
    }

    public static void mark(boolean[][] occupied, int col, int row, int w, int h) {
        for (int r = row; r < row + h; r++) for (int c = col; c < col + w; c++) occupied[r][c] = true;
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(GridRules::tick);
        ServerPlayNetworking.registerGlobalReceiver(ROTATE, (server, player, handler, buf, sender) -> {
            int slotId = buf.readInt();
            server.execute(() -> rotate(player, slotId));
        });
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % 2 != 0) return;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (player.isSpectator() || player.isCreative()) continue;
            normalize(player);
        }
    }

    /** Repairs overlapping / out-of-bounds stacks. Returns true when anything moved. */
    public static boolean normalize(ServerPlayerEntity player) {
        PlayerInventory inv = player.getInventory();
        boolean[][] occ = new boolean[ROWS][COLS];
        List<Integer> bad = new ArrayList<>();
        boolean changed = false;
        // Only THREE hand slots exist: hotbar slots 0..2. Anything in hotbar 3..8 or the off-hand goes to the backpack.
        List<ItemStack> displaced = new ArrayList<>();
        for (int h = HANDS; h < 9; h++) {
            ItemStack s = inv.getStack(h);
            if (!s.isEmpty()) { displaced.add(s); inv.setStack(h, ItemStack.EMPTY); }
        }
        ItemStack off = inv.offHand.get(0);
        if (!off.isEmpty()) { displaced.add(off); inv.offHand.set(0, ItemStack.EMPTY); }
        if (inv.selectedSlot >= HANDS) {
            inv.selectedSlot = 0;
            player.networkHandler.sendPacket(new net.minecraft.network.packet.s2c.play.UpdateSelectedSlotS2CPacket(0));
            changed = true;
        }
        for (int i = 0; i < COLS * ROWS; i++) {
            ItemStack s = inv.getStack(FIRST + i);
            if (s.isEmpty()) continue;
            int[] f = footprint(s);
            int col = i % COLS, row = i / COLS;
            if (fits(occ, col, row, f[0], f[1])) mark(occ, col, row, f[0], f[1]);
            else bad.add(i);
        }
        if (bad.isEmpty() && displaced.isEmpty()) return changed;
        List<ItemStack> toPlace = new ArrayList<>();
        for (int i : bad) {
            toPlace.add(inv.getStack(FIRST + i));
            inv.setStack(FIRST + i, ItemStack.EMPTY);
        }
        toPlace.addAll(displaced);
        for (ItemStack s : toPlace) {
            int[] f = footprint(s);
            boolean placed = false;
            for (int r = 0; r < ROWS && !placed; r++) {
                for (int c = 0; c < COLS && !placed; c++) {
                    if (fits(occ, c, r, f[0], f[1])) {
                        mark(occ, c, r, f[0], f[1]);
                        inv.setStack(FIRST + r * COLS + c, s);
                        placed = true;
                    }
                }
            }
            for (int h = 0; h < HANDS && !placed; h++) {
                if (inv.getStack(h).isEmpty()) { inv.setStack(h, s); placed = true; }
            }
            if (!placed) player.dropItem(s, false);
        }
        inv.markDirty();
        return true;
    }
}
