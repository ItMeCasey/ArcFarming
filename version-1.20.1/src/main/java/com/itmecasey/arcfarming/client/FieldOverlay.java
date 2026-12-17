package com.itmecasey.arcfarming.client;

import com.itmecasey.arcfarming.Kind;
import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.Rules;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.barelycore.api.client.overlay.BlockOverlays;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * What the machines draw in the world: the grid over a field while the machine works (and for every machine while the wand
 * is held), and the crops on top of a Planter.
 */
public final class FieldOverlay {
    private static final Map<BlockPos, MachineBlockEntity> KNOWN = new HashMap<>();
    private static final Map<ResourceLocation, String> SHOWN = new HashMap<>();
    private static ClientLevel world;

    private FieldOverlay() {
    }

    public static void track(MachineBlockEntity machine) {
        if (machine.kind.area != Rules.Area.NONE) {
            KNOWN.put(machine.getBlockPos(), machine);
        }
    }

    static void tick(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (level != world) {
            world = level;
            KNOWN.clear();
            SHOWN.clear();
        }
        if (level == null || minecraft.player == null || level.getGameTime() % 2 != 0) {
            return;
        }
        boolean wand = minecraft.player.getMainHandItem().is(ModContent.WAND) || minecraft.player.getOffhandItem().is(ModContent.WAND);
        var entries = KNOWN.entrySet().iterator();
        while (entries.hasNext()) {
            var entry = entries.next();
            BlockPos pos = entry.getKey();
            MachineBlockEntity machine = entry.getValue();
            boolean gone = machine.isRemoved();
            boolean working = switch (machine.kind) {
                case PLANTER, PYLON -> machine.active;
                case DOCK, SEPARATOR -> true;
                default -> machine.running;
            };
            boolean show = !gone && machine.showGrid && (wand || working);
            BlockPos center = machine.center();
            int size = machine.shownSize();
            ResourceLocation field = ModContent.id("field/" + pos.asLong());
            update(level, field, show ? size + "@" + center.asLong() : null, () -> grid(center, size));
            if (machine.kind == Kind.SEPARATOR) {
                BlockPos drop = gone || !machine.showGrid ? null : machine.dropPoint;
                update(level, ModContent.id("landing/" + pos.asLong()), drop == null ? null : drop.toShortString(), () -> landing(drop));
            }
            if (machine.kind == Kind.PLANTER) {
                List<ResourceLocation> crops = gone ? List.of() : crops(machine);
                update(level, ModContent.id("crops/" + pos.asLong()), crops.isEmpty() ? null : crops.toString(),
                        () -> cropGrid(pos, machine));
            }
            if (gone) {
                entries.remove();
            }
        }
    }

    private static void update(ClientLevel level, ResourceLocation id, String wanted, java.util.function.Supplier<BlockOverlays.Definition> make) {
        String now = SHOWN.get(id);
        if (wanted == null) {
            if (now != null) {
                BlockOverlays.remove(level, id);
                SHOWN.remove(id);
            }
        } else if (!wanted.equals(now)) {
            BlockOverlays.put(level, id, make.get());
            SHOWN.put(id, wanted);
        }
    }

    /** The whole grid is one textured quad on the ground: an outline per cell costs far more to draw. */
    private static BlockOverlays.Definition grid(BlockPos center, int size) {
        List<BlockOverlays.Element> elements = List.of(
                new BlockOverlays.Texture(ModContent.id("textures/misc/grid_" + size + ".png"), size, size, 0xFFFFFFFF));
        return new BlockOverlays.Definition(center, Direction.UP, new Vec3(0, -0.99, 0), 64, state -> true, (level, at) -> elements);
    }

    /** Where a Separator's babies come down. */
    private static BlockOverlays.Definition landing(BlockPos drop) {
        List<BlockOverlays.Element> elements = List.of(
                new BlockOverlays.Texture(ModContent.id("textures/misc/grid_landing.png"), 5, 5, 0xFFFFFFFF));
        return new BlockOverlays.Definition(drop, Direction.UP, new Vec3(0, 0.01, 0), 64, state -> true, (level, at) -> elements);
    }

    /** What each slot grows, as the item to draw: the produce where the seed is not the crop. */
    private static List<ResourceLocation> crops(MachineBlockEntity planter) {
        List<ResourceLocation> ids = new ArrayList<>();
        boolean any = false;
        for (int i = 0; i < planter.kind.slots; i++) {
            ItemStack stack = planter.getItem(i);
            any |= !stack.isEmpty();
            ids.add(BuiltInRegistries.ITEM.getKey(stack.isEmpty() ? Items.AIR : produce(stack.getItem())));
        }
        return any ? ids : List.of();
    }

    private static Item produce(Item seed) {
        if (seed == Items.WHEAT_SEEDS) {
            return Items.WHEAT;
        }
        if (seed == Items.BEETROOT_SEEDS) {
            return Items.BEETROOT;
        }
        if (seed == Items.MELON_SEEDS) {
            return Items.MELON_SLICE;
        }
        if (seed == Items.PUMPKIN_SEEDS) {
            return Items.PUMPKIN;
        }
        return seed;
    }

    private static BlockOverlays.Definition cropGrid(BlockPos pos, MachineBlockEntity planter) {
        List<BlockOverlays.Element> elements = new ArrayList<>();
        List<ResourceLocation> ids = crops(planter);
        for (int i = 0; i < ids.size(); i++) {
            if (planter.getItem(i).isEmpty()) {
                continue;
            }
            // on the top face x runs east and y runs north
            Vec3 cell = new Vec3((i % 3 - 1) * 0.235, (1 - i / 3) * 0.235, 0);
            elements.add(new BlockOverlays.Item(ids.get(i), 0.22, ItemDisplayContext.GUI, cell, false));
        }
        return new BlockOverlays.Definition(pos, Direction.UP, new Vec3(0, -0.265, 0), 48, state -> true, (level, at) -> elements);
    }
}
