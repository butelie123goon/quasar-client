package nova;

import java.util.*;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The (quasar+) modules. */
public final class Plus {
    private Plus() {}

    /** Extra ON/OFF rows shown in a module's right-click settings. */
    static final Map<String, Map<String, Boolean>> OPTIONS = new HashMap<>();

    private static void options(String id, Object... pairs) {
        Map<String, Boolean> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) map.put((String) pairs[i], (Boolean) pairs[i + 1]);
        OPTIONS.put(id, map);
    }

    static {
        options("anchor", "Double Anchor", false, "Safe Anchor", true, "Switch Back", true);
        options("autoinvtotem", "Hotbar Swap Mode", false, "Hotbar Refill", true, "Double Hand", false);
    }

    private static boolean opt(String id, String name) { return OPTIONS.get(id).get(name); }

    static boolean whole(String id) {
        return Set.of("anchor", "autoinvtotem", "sus", "bettersus", "scanner", "primechunk", "blockent", "light", "geode").contains(id);
    }

    static void config(Properties props, boolean save) {
        OPTIONS.forEach((id, map) -> map.replaceAll((name, value) -> {
            String key = "plus." + id + "." + name;
            if (save) { props.setProperty(key, String.valueOf(value)); return value; }
            return Boolean.parseBoolean(props.getProperty(key, String.valueOf(value)));
        }));
    }

    // ---------------- shared ----------------

    private static int find(Minecraft mc, Item item, int from, int to) {
        for (int i = from; i < to; i++)
            if (mc.player.getInventory().getItem(i).is(item)) return i;
        return -1;
    }

    private static boolean select(Minecraft mc, Item item) {
        int slot = find(mc, item, 0, 9);
        if (slot >= 0) mc.player.getInventory().setSelectedSlot(slot);
        return slot >= 0;
    }

    private static void click(Minecraft mc, BlockHitResult hit) {
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
        mc.player.swing(InteractionHand.MAIN_HAND);
    }

    // ---------------- anchor macro ----------------

    private enum Step { CHARGE, GUARD, DETONATE, PLACE }

    private static final Deque<Step> steps = new ArrayDeque<>();
    private static BlockPos anchor;
    private static Direction face;
    private static int anchorWait, anchorSlot;

    /** Called on right click. True means the normal click is cancelled. */
    static boolean anchorUse(Minecraft mc) {
        if (!steps.isEmpty()) return true;
        if (mc.player == null || mc.level == null || mc.level.dimension() == Level.NETHER) return false;
        if (!mc.player.getMainHandItem().is(Items.RESPAWN_ANCHOR) || find(mc, Items.GLOWSTONE, 0, 9) < 0
                || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return false;
        boolean existing = mc.level.getBlockState(hit.getBlockPos()).is(Blocks.RESPAWN_ANCHOR);
        anchor = existing ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
        face = hit.getDirection();
        anchorSlot = mc.player.getInventory().getSelectedSlot();
        if (!existing) click(mc, hit);
        cycle();
        if (opt("anchor", "Double Anchor")) { steps.add(Step.PLACE); cycle(); }
        anchorWait = 1;
        return true;
    }

    private static void cycle() {
        steps.add(Step.CHARGE);
        if (opt("anchor", "Safe Anchor")) steps.add(Step.GUARD);
        steps.add(Step.DETONATE);
    }

    private static BlockHitResult onAnchor() {
        return new BlockHitResult(Vec3.atCenterOf(anchor), face, anchor, false);
    }

    private static void anchorTick(Minecraft mc, int delay) {
        if (steps.isEmpty()) return;
        if (mc.screen != null) { steps.clear(); return; }
        if (anchorWait > 0) { anchorWait--; return; }
        BlockState state = mc.level.getBlockState(anchor);
        boolean isAnchor = state.is(Blocks.RESPAWN_ANCHOR);
        switch (steps.poll()) {
            case CHARGE -> {
                if (!isAnchor) steps.clear();
                else if (state.getValue(RespawnAnchorBlock.CHARGE) == 0) {
                    if (select(mc, Items.GLOWSTONE)) click(mc, onAnchor());
                    else steps.clear();
                }
            }
            case GUARD -> {
                // glowstone block between you and the anchor to soak the blast
                Vec3 to = mc.player.position().subtract(Vec3.atCenterOf(anchor));
                Direction side = Math.abs(to.x) > Math.abs(to.z)
                        ? (to.x > 0 ? Direction.EAST : Direction.WEST)
                        : (to.z > 0 ? Direction.SOUTH : Direction.NORTH);
                BlockPos guard = anchor.relative(side);
                if (mc.level.getBlockState(guard).canBeReplaced() && !mc.level.getBlockState(guard.below()).canBeReplaced()
                        && select(mc, Items.GLOWSTONE))
                    click(mc, new BlockHitResult(Vec3.atCenterOf(guard.below()).add(0, 0.5, 0), Direction.UP, guard.below(), false));
            }
            case DETONATE -> {
                if (isAnchor && state.getValue(RespawnAnchorBlock.CHARGE) > 0 && select(mc, Items.RESPAWN_ANCHOR))
                    click(mc, onAnchor());
            }
            case PLACE -> {
                if (select(mc, Items.RESPAWN_ANCHOR)) click(mc, onAnchor());
                else steps.clear();
            }
        }
        anchorWait = delay;
        if (steps.isEmpty() && opt("anchor", "Switch Back")) mc.player.getInventory().setSelectedSlot(anchorSlot);
    }

    // ---------------- auto inventory totem ----------------

    private static int totemWait = -1, closeWait;
    private static boolean opened;

    private static void totemTick(Minecraft mc, int delay) {
        var inv = mc.player.getInventory();
        if (opened) {
            if (!(mc.screen instanceof InventoryScreen)) { opened = false; return; }
            if (closeWait-- > 0) return;
            var menu = mc.player.containerMenu;
            if (!mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) && menu.getCarried().isEmpty()) {
                int from = find(mc, Items.TOTEM_OF_UNDYING, 9, 36);
                if (from >= 0) {
                    mc.gameMode.handleInventoryMouseClick(menu.containerId, from, 40, ClickType.SWAP, mc.player);
                    closeWait = delay + 1;
                    return;
                }
            }
            if (opt("autoinvtotem", "Hotbar Refill") && find(mc, Items.TOTEM_OF_UNDYING, 0, 9) < 0) {
                int from = find(mc, Items.TOTEM_OF_UNDYING, 9, 36);
                for (int to = 0; from >= 0 && to < 9; to++) {
                    if (!inv.getItem(to).isEmpty()) continue;
                    mc.gameMode.handleInventoryMouseClick(menu.containerId, from, to, ClickType.SWAP, mc.player);
                    closeWait = delay + 1;
                    return;
                }
            }
            mc.player.closeContainer();
            opened = false;
            return;
        }
        if (mc.screen != null || !steps.isEmpty()) return;
        if (opt("autoinvtotem", "Double Hand") && mc.player.getHealth() <= 8) select(mc, Items.TOTEM_OF_UNDYING);
        if (mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) { totemWait = -1; return; }
        if (totemWait < 0) totemWait = delay;
        if (totemWait-- > 0) return;
        if (opt("autoinvtotem", "Hotbar Swap Mode") && find(mc, Items.TOTEM_OF_UNDYING, 0, 9) >= 0) {
            int back = inv.getSelectedSlot();
            int slot = find(mc, Items.TOTEM_OF_UNDYING, 0, 9);
            mc.player.connection.send(new ServerboundSetCarriedItemPacket(slot));
            mc.player.connection.send(new ServerboundPlayerActionPacket(
                    ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
            mc.player.connection.send(new ServerboundSetCarriedItemPacket(back));
            totemWait = 5;
        } else if (find(mc, Items.TOTEM_OF_UNDYING, 9, 36) >= 0) {
            mc.setScreen(new InventoryScreen(mc.player));
            opened = true;
            closeWait = delay + 1;
        }
    }

    // ---------------- base finding ----------------

    private static final class Finder {
        final int color;
        final Map<Long, List<AABB>> found = new HashMap<>();
        int cursor;

        Finder(int color) { this.color = color; }

        /** Scans a couple of chunks per tick around the player. */
        void tick(Minecraft mc, int radius, java.util.function.BiFunction<LevelChunk, Integer, List<AABB>> scan) {
            int side = radius * 2 + 1;
            var here = mc.player.chunkPosition();
            for (int n = 0; n < 2; n++) {
                int i = Math.floorMod(cursor++, side * side);
                LevelChunk chunk = mc.level.getChunkSource().getChunk(
                        here.x + i % side - radius, here.z + i / side - radius, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                List<AABB> boxes = scan.apply(chunk, radius);
                if (boxes.isEmpty()) found.remove(chunk.getPos().toLong());
                else found.put(chunk.getPos().toLong(), boxes);
            }
            found.keySet().removeIf(key -> Math.abs((int) (long) key - here.x) > radius
                    || Math.abs((int) (key >> 32) - here.z) > radius);
        }

        void draw() {
            for (List<AABB> boxes : found.values())
                for (AABB box : boxes) Gizmos.cuboid(box, GizmoStyle.stroke(color)).setAlwaysOnTop();
        }
    }

    private static final Finder sus = new Finder(0xFFFF5FD2), better = new Finder(0xFF5FFF8A),
            scanner = new Finder(0xFFFFB84F), prime = new Finder(0xFFFF4F4F), blockEntities = new Finder(0xFF4FC3FF),
            light = new Finder(0xFFFFF25F), geode = new Finder(0xFFC060FF);
    private static Level lastLevel;

    private static List<BlockPos> blocks(LevelChunk chunk, Predicate<BlockState> test, int maxY, int limit) {
        List<BlockPos> out = new ArrayList<>();
        LevelChunkSection[] sections = chunk.getSections();
        for (int s = 0; s < sections.length; s++) {
            LevelChunkSection section = sections[s];
            int baseY = chunk.getLevel().getSectionYFromSectionIndex(s) * 16;
            if (baseY > maxY || section.hasOnlyAir() || !section.maybeHas(test)) continue;
            for (int y = 0; y < 16; y++)
                for (int z = 0; z < 16; z++)
                    for (int x = 0; x < 16; x++)
                        if (baseY + y <= maxY && test.test(section.getBlockState(x, y, z))) {
                            out.add(new BlockPos(chunk.getPos().getMinBlockX() + x, baseY + y, chunk.getPos().getMinBlockZ() + z));
                            if (out.size() >= limit) return out;
                        }
        }
        return out;
    }

    /** A flat outline over a whole chunk. */
    private static List<AABB> flat(LevelChunk chunk) {
        double x = chunk.getPos().getMinBlockX(), z = chunk.getPos().getMinBlockZ();
        return List.of(new AABB(x, 64, z, x + 16, 64.2, z + 16));
    }

    private static boolean is(BlockState state, Block... any) {
        for (Block block : any) if (state.is(block)) return true;
        return false;
    }

    private static boolean playerMade(BlockState s) {
        return is(s, Blocks.CRAFTING_TABLE, Blocks.FURNACE, Blocks.BLAST_FURNACE, Blocks.ENDER_CHEST, Blocks.ANVIL,
                Blocks.ENCHANTING_TABLE, Blocks.BREWING_STAND, Blocks.BEACON, Blocks.HOPPER, Blocks.PISTON,
                Blocks.STICKY_PISTON, Blocks.REDSTONE_WIRE, Blocks.REPEATER, Blocks.COMPARATOR, Blocks.OBSERVER);
    }

    private static boolean lamp(BlockState s) {
        return is(s, Blocks.TORCH, Blocks.WALL_TORCH, Blocks.SOUL_TORCH, Blocks.SOUL_WALL_TORCH, Blocks.LANTERN,
                Blocks.SOUL_LANTERN, Blocks.SEA_LANTERN, Blocks.JACK_O_LANTERN, Blocks.REDSTONE_LAMP, Blocks.BEACON);
    }

    private static List<AABB> boxes(List<BlockPos> list) {
        return list.stream().map(AABB::new).toList();
    }

    /** Block changes sent by the world, used by Chunk Finder. */
    public static void onBlockUpdate(BlockPos pos, BlockState state) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || pos.getY() >= 0 || !Nova.isOn("primechunk")) return;
        if (state.getLightEmission() == 0 && !playerMade(state) || state.is(Blocks.LAVA)) return;
        LevelChunk chunk = mc.level.getChunkSource().getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.FULL, false);
        if (chunk != null) prime.found.put(chunk.getPos().toLong(), flat(chunk));
    }

    // ---------------- per tick ----------------

    static void tick(Minecraft mc) {
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            steps.clear();
            opened = false;
            for (Finder f : new Finder[] { sus, better, scanner, prime, blockEntities, light, geode }) f.found.clear();
        }
        if (Nova.isOn("anchor")) anchorTick(mc, (int) Nova.value("anchor"));
        else steps.clear();
        if (Nova.isOn("autoinvtotem")) totemTick(mc, (int) Nova.value("autoinvtotem"));
        else opened = false;

        run(mc, "sus", sus, (c, r) -> blocks(c, s -> s.is(Blocks.AMETHYST_CLUSTER), 320, 4).size() >= 4 ? flat(c) : List.of());
        run(mc, "bettersus", better, (c, r) -> {
            // budding amethyst with no fully grown clusters: likely never been loaded near a player
            boolean budding = !blocks(c, s -> s.is(Blocks.BUDDING_AMETHYST), 320, 1).isEmpty();
            return budding && blocks(c, s -> s.is(Blocks.AMETHYST_CLUSTER), 320, 1).isEmpty() ? flat(c) : List.of();
        });
        run(mc, "scanner", scanner, (c, r) -> blocks(c, Plus::playerMade, 320, 3).size() >= 3 ? flat(c) : List.of());
        run(mc, "blockent", blockEntities, (c, r) -> boxes(List.copyOf(c.getBlockEntities().keySet())));
        run(mc, "light", light, (c, r) -> boxes(blocks(c, Plus::lamp, 40, 32)));
        run(mc, "geode", geode, (c, r) -> boxes(blocks(c, s -> s.is(Blocks.BUDDING_AMETHYST), 320, 8)));

        try (var ignored = mc.collectPerTickGizmos()) {
            for (String id : new String[] { "sus", "bettersus", "scanner", "primechunk", "blockent", "light", "geode" }) {
                if (!Nova.isOn(id)) continue;
                switch (id) {
                    case "sus" -> sus.draw();
                    case "bettersus" -> better.draw();
                    case "scanner" -> scanner.draw();
                    case "primechunk" -> prime.draw();
                    case "blockent" -> blockEntities.draw();
                    case "light" -> light.draw();
                    default -> geode.draw();
                }
            }
        }
        if (!Nova.isOn("primechunk")) prime.found.clear();
    }

    private static void run(Minecraft mc, String id, Finder finder,
            java.util.function.BiFunction<LevelChunk, Integer, List<AABB>> scan) {
        if (Nova.isOn(id)) finder.tick(mc, (int) Nova.value(id), scan);
        else finder.found.clear();
    }
}
