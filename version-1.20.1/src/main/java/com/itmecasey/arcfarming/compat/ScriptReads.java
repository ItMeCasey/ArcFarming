package com.itmecasey.arcfarming.compat;

import com.itmecasey.arcfarming.block.FencePostBlockEntity;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.arcfarming.script.ArcApi;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Answers the script API's reads from the running server. */
public final class ScriptReads implements ArcApi.Reader {
    private final MinecraftServer server;

    public ScriptReads(MinecraftServer server) {
        this.server = server;
    }

    private BlockEntity at(String dimension, int x, int y, int z) {
        ResourceLocation id = ResourceLocation.tryParse(dimension);
        BlockPos pos = new BlockPos(x, y, z);
        for (ServerLevel level : server.getAllLevels()) {
            if (level.dimension().location().equals(id)) {
                return level.isLoaded(pos) ? level.getBlockEntity(pos) : null;
            }
        }
        return null;
    }

    @Override
    public Map<String, Object> machineAt(String dimension, int x, int y, int z) {
        if (!(at(dimension, x, y, z) instanceof MachineBlockEntity m)) {
            return null;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("kind", m.kind.id);
        out.put("energy", m.energy());
        out.put("capacity", m.kind.capacity);
        out.put("size", m.size());
        out.put("running", m.running);
        out.put("tank", m.tank() == null ? 0 : m.tank().getStack(0).amount());
        out.put("tankCapacity", m.kind.tank);
        out.put("penCap", m.penCap);
        out.put("fuelMode", m.fuelMode);
        Map<String, Integer> chips = new LinkedHashMap<>();
        MachineBlockEntity.ACCEPTED.forEach(augment -> chips.put(augment, m.tier(augment)));
        out.put("chips", chips);
        return out;
    }

    @Override
    public Map<String, Object> fenceAt(String dimension, int x, int y, int z) {
        if (!(at(dimension, x, y, z) instanceof FencePostBlockEntity post)) {
            return null;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("energy", post.battery().amount());
        out.put("capacity", post.battery().capacity());
        out.put("spans", post.spans());
        out.put("running", post.active());
        return out;
    }
}
