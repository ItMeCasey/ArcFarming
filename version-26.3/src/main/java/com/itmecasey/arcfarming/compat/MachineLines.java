package com.itmecasey.arcfarming.compat;

import com.itmecasey.arcfarming.Rules;
import com.itmecasey.arcfarming.block.FencePostBlockEntity;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;

/** What the in-world info mods show for a machine or fence post. */
public final class MachineLines {
    private MachineLines() {
    }

    public static List<Component> lines(BlockEntity entity) {
        List<Component> out = new ArrayList<>();
        if (entity instanceof MachineBlockEntity m) {
            out.add(Component.translatable("overlay.arcfarming.energy", m.energy(), m.kind.capacity));
            if (m.tank() != null) {
                out.add(Component.translatable("overlay.arcfarming.tank", m.tank().getStack(0).amount(), m.kind.tank));
            }
            if (m.kind.area != Rules.Area.NONE) {
                out.add(Component.translatable("overlay.arcfarming.field", m.size(), m.size()));
            }
            out.add(state(m.running));
        } else if (entity instanceof FencePostBlockEntity post) {
            out.add(Component.translatable("overlay.arcfarming.energy", post.battery().amount(), post.battery().capacity()));
            out.add(Component.translatable("overlay.arcfarming.spans", post.spans()));
            out.add(state(post.active()));
        }
        return out;
    }

    private static Component state(boolean running) {
        return Component.translatable(running ? "overlay.arcfarming.running" : "overlay.arcfarming.idle");
    }
}
