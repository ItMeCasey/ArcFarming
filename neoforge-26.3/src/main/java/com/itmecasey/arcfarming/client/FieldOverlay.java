package com.itmecasey.arcfarming.client;

import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.Rules;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.barelycore.api.client.overlay.BlockOverlays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** The soft grid over a machine's field: shown while the machine works, and for every machine while the wand is held. */
public final class FieldOverlay {
    private static final Map<BlockPos, MachineBlockEntity> KNOWN = new HashMap<>();
    private static final Map<BlockPos, Integer> SHOWN = new HashMap<>();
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
        if (level == null || minecraft.player == null || level.getGameTime() % 5 != 0) {
            return;
        }
        boolean wand = minecraft.player.getMainHandItem().is(ModContent.WAND) || minecraft.player.getOffhandItem().is(ModContent.WAND);
        var entries = KNOWN.entrySet().iterator();
        while (entries.hasNext()) {
            var entry = entries.next();
            BlockPos pos = entry.getKey();
            MachineBlockEntity machine = entry.getValue();
            boolean gone = machine.isRemoved();
            boolean show = !gone && (wand || (machine.running && machine.showGrid));
            int size = machine.shownSize();
            Integer now = SHOWN.get(pos);
            Identifier id = ModContent.id("field/" + pos.asLong());
            if (show && (now == null || now != size)) {
                BlockOverlays.put(level, id, definition(pos, size));
                SHOWN.put(pos, size);
            } else if (!show && now != null) {
                BlockOverlays.remove(level, id);
                SHOWN.remove(pos);
            }
            if (gone) {
                entries.remove();
            }
        }
    }

    private static BlockOverlays.Definition definition(BlockPos pos, int size) {
        Set<BlockPos> cells = new HashSet<>();
        int r = size / 2;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (x != 0 || z != 0) {
                    cells.add(pos.offset(x, -1, z));
                }
            }
        }
        List<BlockOverlays.Element> elements = List.of(new BlockOverlays.OutlineGroup(cells, 0x8000D2FF, 0x1800D2FF, false));
        return new BlockOverlays.Definition(pos, Direction.UP, Vec3.ZERO, 64, state -> true, (level, at) -> elements);
    }
}
