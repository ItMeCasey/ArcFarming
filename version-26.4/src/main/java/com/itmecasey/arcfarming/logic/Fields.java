package com.itmecasey.arcfarming.logic;

import com.itmecasey.arcfarming.FarmConfig;
import com.itmecasey.arcfarming.Kind;
import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.Rules;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Containers;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/** Planting, harvesting and watering. */
public final class Fields {
    /** How far below and above the machine a field cell is looked for. */
    private static final int DOWN = 1;
    private static final int UP = 1;

    private Fields() {
    }

    static boolean plantable(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item)) {
            return false;
        }
        Block block = item.getBlock();
        return block instanceof VegetationBlock || block instanceof SugarCaneBlock || block instanceof CactusBlock
                || block instanceof StemBlock;
    }

    /** Which of the Planter's nine slots owns a cell: the field is cut in thirds each way, north-west first. */
    public static int zone(int dx, int dz, int size) {
        int r = size / 2;
        return (dz + r) * 3 / size * 3 + (dx + r) * 3 / size;
    }

    public static void plant(ServerLevel level, BlockPos pos, MachineBlockEntity m) {
        BlockPos center = m.center();
        int size = m.size();
        int r = size / 2;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                ItemStack seed = m.getItem(zone(dx, dz, size));
                if (seed.isEmpty() || !plantable(seed)) {
                    continue;
                }
                for (int dy = -DOWN; dy <= UP; dy++) {
                    BlockPos at = center.offset(dx, dy, dz);
                    if (!level.getBlockState(at).isAir()) {
                        continue;
                    }
                    BlockState placed = ((BlockItem) seed.getItem()).getBlock().defaultBlockState();
                    if (!placed.canSurvive(level, at)) {
                        continue;
                    }
                    if (!m.pay(m.cost())) {
                        m.running = false;
                        return;
                    }
                    level.setBlock(at, placed, 3);
                    Logic.event("planted", level, at, placed, 1);
                    seed.shrink(1);
                    m.activity();
                    Logic.effect(m, level, "pulse", Vec3.atBottomCenterOf(at), 0.6F, 15);
                    Logic.sound(m, level, pos, "planter");
                    return;
                }
            }
        }
    }

    private static boolean mature(ServerLevel level, BlockPos at, BlockState state) {
        Block block = state.getBlock();
        if (block instanceof CropBlock crop) {
            return crop.isMaxAge(state);
        }
        if (block instanceof NetherWartBlock) {
            return state.getValue(NetherWartBlock.AGE) >= 3;
        }
        if (block instanceof SweetBerryBushBlock) {
            return state.getValue(SweetBerryBushBlock.AGE) >= 3;
        }
        if (block instanceof SugarCaneBlock || block instanceof CactusBlock) {
            return level.getBlockState(at.below()).is(block);
        }
        return state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN);
    }

    private static ItemStack tool(ServerLevel level, MachineBlockEntity m) {
        ItemStack tool = new ItemStack(Items.NETHERITE_HOE);
        int fortune = m.tier("fortune");
        if (fortune > 0) {
            tool.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), fortune);
        }
        return tool;
    }

    public static void harvest(ServerLevel level, BlockPos pos, MachineBlockEntity m) {
        fertilize(level, m);
        int r = m.size() / 2;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = UP + 1; dy >= -DOWN; dy--) {
                    BlockPos at = m.center().offset(dx, dy, dz);
                    BlockState state = level.getBlockState(at);
                    List<BlockPos> cut;
                    if (state.is(BlockTags.LOGS)) {
                        cut = tree(level, at);
                        if (cut.isEmpty()) {
                            continue;
                        }
                    } else if (mature(level, at, state)) {
                        cut = List.of(at);
                    } else {
                        continue;
                    }
                    if (!m.pay(m.cost())) {
                        m.running = false;
                        return;
                    }
                    take(level, pos, m, cut);
                    Logic.event("harvested", level, at, state, cut.size());
                    for (BlockPos broken : cut.subList(0, Math.min(cut.size(), 24))) {
                        Logic.effect(m, level, "dissolve", Vec3.atCenterOf(broken), 0.6F, 15);
                    }
                    Logic.sound(m, level, pos, "harvester");
                    return;
                }
            }
        }
    }

    /** The connected logs and natural leaves of a tree; empty when no natural leaf touches it, so builds are left alone. */
    public static List<BlockPos> tree(ServerLevel level, BlockPos start) {
        int limit = FarmConfig.maxTreeBlocks.get();
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> open = new ArrayDeque<>();
        open.add(start);
        seen.add(start);
        boolean natural = false;
        while (!open.isEmpty() && found.size() < limit) {
            BlockPos at = open.poll();
            BlockState state = level.getBlockState(at);
            boolean log = state.is(BlockTags.LOGS);
            boolean leaf = state.getBlock() instanceof LeavesBlock && !state.getValue(LeavesBlock.PERSISTENT);
            if (!log && !leaf) {
                continue;
            }
            natural |= leaf;
            found.add(at);
            for (BlockPos next : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                BlockState there = level.getBlockState(next);
                boolean follow = log ? there.is(BlockTags.LOGS) || there.getBlock() instanceof LeavesBlock
                        : there.getBlock() instanceof LeavesBlock && next.distManhattan(at) == 1;
                if (follow && Math.abs(next.getX() - start.getX()) <= 9 && Math.abs(next.getZ() - start.getZ()) <= 9
                        && seen.add(next.immutable())) {
                    open.add(next.immutable());
                }
            }
        }
        return natural ? found : List.of();
    }

    private static void take(ServerLevel level, BlockPos pos, MachineBlockEntity m, List<BlockPos> cut) {
        ItemStack tool = tool(level, m);
        MachineBlockEntity planter = m.link != null && level.isLoaded(m.link)
                && level.getBlockEntity(m.link) instanceof MachineBlockEntity p && p.kind == Kind.PLANTER ? p : null;
        for (BlockPos at : cut) {
            BlockState state = level.getBlockState(at);
            List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, at, null, null, tool));
            boolean seeded = state.getBlock() instanceof CropBlock || state.getBlock() instanceof NetherWartBlock;
            BlockState after = Blocks.AIR.defaultBlockState();
            if (state.getBlock() instanceof SweetBerryBushBlock) {
                after = state.setValue(SweetBerryBushBlock.AGE, 1);
            } else if (m.tier("replant") > 0 && seeded) {
                Item seed = state.getBlock().asItem();
                for (ItemStack drop : drops) {
                    if (drop.is(seed) && !drop.isEmpty()) {
                        drop.shrink(1);
                        after = state.getBlock().defaultBlockState();
                        break;
                    }
                }
            }
            if (planter != null && seeded && after.isAir()) {
                planter.memory.put(at.immutable(), state.getBlock().asItem());
                planter.setChanged();
            }
            level.setBlock(at, after, state.is(BlockTags.LEAVES) ? 2 : 3);
            for (ItemStack drop : drops) {
                if (drop.isEmpty()) {
                    continue;
                }
                ItemStack left = planter != null && plantable(drop) ? topUp(planter, drop) : drop;
                left = left.isEmpty() ? left : m.store(left);
                if (!left.isEmpty()) {
                    // never voided: what does not fit lands on top of the machine, and the full machine stops
                    Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, left);
                }
            }
        }
    }

    /** Adds seeds to the Planter slots that already hold them; an empty slot belongs to whatever the player puts there. */
    private static ItemStack topUp(MachineBlockEntity planter, ItemStack stack) {
        ItemStack left = stack.copy();
        for (int i = 0; i < planter.kind.slots && !left.isEmpty(); i++) {
            ItemStack in = planter.getItem(i);
            if (!in.isEmpty() && ItemStack.isSameItemSameComponents(in, left)) {
                int n = Math.min(left.getCount(), in.getMaxStackSize() - in.getCount());
                in.grow(n);
                left.shrink(n);
            }
        }
        planter.setChanged();
        return left;
    }

    /** One fertilizer pellet from the storage pushes one growing plant in the field along. */
    private static boolean fertilize(ServerLevel level, MachineBlockEntity m) {
        int slot = -1;
        for (int i = 0; i < m.kind.slots; i++) {
            if (m.getItem(i).is(ModContent.PELLET)) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            return false;
        }
        int r = m.size() / 2;
        var random = level.getRandom();
        for (int tries = 0; tries < 12; tries++) {
            BlockPos at = m.center().offset(random.nextInt(r * 2 + 1) - r, random.nextInt(3) - 1, random.nextInt(r * 2 + 1) - r);
            BlockState state = level.getBlockState(at);
            if ((state.getBlock() instanceof CropBlock || state.getBlock() instanceof SaplingBlock || state.getBlock() instanceof StemBlock)
                    && state.getBlock() instanceof BonemealableBlock plant && plant.isValidBonemealTarget(level, at, state, net.minecraft.world.level.block.BonemealSource.INTERACTION)) {
                plant.performBonemeal(level, random, at, state, net.minecraft.world.level.block.BonemealSource.INTERACTION);
                m.getItem(slot).shrink(1);
                return true;
            }
        }
        return false;
    }

    public static void pylon(ServerLevel level, BlockPos pos, MachineBlockEntity m) {
        ItemStack out = m.getItem(MachineBlockEntity.PYLON_BUCKETS);
        boolean room = out.isEmpty() || out.is(Items.BUCKET) && out.getCount() < out.getMaxStackSize();
        if (room && m.getItem(MachineBlockEntity.PYLON_WATER).is(Items.WATER_BUCKET)
                && m.tank().insert(new BarelyCoreFluidStack(Fluids.WATER, 1000), true) == 1000) {
            m.tank().insert(new BarelyCoreFluidStack(Fluids.WATER, 1000), false);
            m.setItem(MachineBlockEntity.PYLON_WATER, ItemStack.EMPTY);
            m.setItem(MachineBlockEntity.PYLON_BUCKETS, new ItemStack(Items.BUCKET, out.getCount() + 1));
        }
        if (Math.floorMod(level.getGameTime(), 20) == 0) {
            keep(level, pos, m);
        }
        boolean on = m.tank().getStack(0).amount() > 0 && m.pay(m.cost());
        m.running = on;
        if (!on) {
            return;
        }
        long time = level.getGameTime() + pos.asLong();
        if (m.active && Math.floorMod(time, 60) == 0) {
            Logic.effect(m, level, "orbs", Vec3.atCenterOf(pos).add(0, 1.2, 0), 1.0F, 50);
            Logic.sound(m, level, pos, "hydro_pylon");
        }
        if (Math.floorMod(time, 20) == 0) {
            water(level, pos, m, Rules.tillPerSecond(m.tier("speed"), m.size()));
        }
    }

    private record Cover(ServerLevel level, BlockPos center, int radius, long until) {
    }

    /** The fields of the Hydration Stations that ticked lately, by station. */
    private static final Map<BlockPos, Cover> COVERED = new HashMap<>();

    /** Holds the station's farmland above the moisture it reverts at, with or without power and water. */
    public static void keep(ServerLevel level, BlockPos pos, MachineBlockEntity m) {
        int r = m.size() / 2;
        BlockPos center = m.center();
        COVERED.put(pos.immutable(), new Cover(level, center, r, level.getGameTime() + 40));
        for (BlockPos at : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 0, r))) {
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof FarmlandBlock && state.getValue(FarmlandBlock.MOISTURE) < 3) {
                level.setBlock(at, state.setValue(FarmlandBlock.MOISTURE, 3), 2);
            }
        }
    }

    /** Whether a standing Hydration Station covers this block, so nothing may trample it. */
    public static boolean protects(ServerLevel level, BlockPos at) {
        long now = level.getGameTime();
        COVERED.values().removeIf(c -> c.level == level && c.until < now);
        for (var entry : COVERED.entrySet()) {
            Cover c = entry.getValue();
            int dy = at.getY() - c.center.getY();
            if (c.level == level && dy >= -2 && dy <= 0 && Math.abs(at.getX() - c.center.getX()) <= c.radius
                    && Math.abs(at.getZ() - c.center.getZ()) <= c.radius
                    && level.getBlockEntity(entry.getKey()) instanceof MachineBlockEntity m && m.kind == Kind.PYLON) {
                return true;
            }
        }
        return false;
    }

    /** Air, or grass and the like that a hoe would get past. */
    private static boolean clear(BlockState above) {
        return above.isAir() || above.canBeReplaced() && above.getFluidState().isEmpty();
    }

    public static void water(ServerLevel level, BlockPos pos, MachineBlockEntity m, int till) {
        m.tank().extract(0, 5, false);
        boolean worked = fertilize(level, m);
        int r = m.size() / 2;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = -2; dy <= 0; dy++) {
                    BlockPos at = m.center().offset(dx, dy, dz);
                    BlockState state = level.getBlockState(at);
                    if (state.getBlock() instanceof FarmlandBlock) {
                        if (state.getValue(FarmlandBlock.MOISTURE) < 7) {
                            worked = true;
                            level.setBlock(at, state.setValue(FarmlandBlock.MOISTURE, 7), 2);
                        }
                    } else if (till > 0 && (state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK)) && clear(level.getBlockState(at.above()))) {
                        if (!level.getBlockState(at.above()).isAir()) {
                            level.destroyBlock(at.above(), true);
                        }
                        level.setBlock(at, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7), 3);
                        till--;
                        worked = true;
                    }
                }
            }
        }
        if (worked) {
            m.activity();
        }
    }
}
