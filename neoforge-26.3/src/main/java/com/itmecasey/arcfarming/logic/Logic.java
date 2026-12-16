package com.itmecasey.arcfarming.logic;

import com.itmecasey.arceffects.api.Anchor;
import com.itmecasey.arceffects.api.ArcEffects;
import com.itmecasey.arcfarming.Kind;
import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.Rules;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Sends each machine's tick to its logic, and holds what several of them share. */
public final class Logic {
    public static final int CYAN = 0x00D2FF;

    private Logic() {
    }

    public static void tick(ServerLevel level, BlockPos pos, MachineBlockEntity m) {
        switch (m.kind) {
            case PYLON -> Fields.pylon(level, pos, m);
            case REACTOR -> Reactor.tick(level, pos, m);
            case DOCK -> Dock.tick(level, pos, m);
            default -> {
                if ((level.getGameTime() + pos.asLong()) % Rules.interval(m.tier("speed")) != 0) {
                    return;
                }
                if (m.energy() < m.cost()) {
                    m.running = false;
                    return;
                }
                if (m.tier("magnet") > 0 && m.kind.slots > 0) {
                    vacuum(level, m);
                }
                m.running = m.kind == Kind.SEPARATOR || m.kind == Kind.BREEDER || m.kind == Kind.PLANTER || m.hasFreeSlot();
                if (!m.running) {
                    return;
                }
                switch (m.kind) {
                    case PLANTER -> Fields.plant(level, pos, m);
                    case HARVESTER -> Fields.harvest(level, pos, m);
                    case RANCHER -> Ranch.rancher(level, pos, m);
                    case BREEDER -> Ranch.breeder(level, pos, m);
                    case SEPARATOR -> Ranch.separator(level, pos, m);
                    default -> {
                    }
                }
            }
        }
    }

    public static void vacuum(ServerLevel level, MachineBlockEntity m) {
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, m.area(1, 4), e -> e.isAlive() && !e.hasPickUpDelay())) {
            ItemStack left = m.store(drop.getItem());
            if (left.isEmpty()) {
                drop.discard();
            } else {
                drop.setItem(left);
            }
        }
    }

    public static void effect(ServerLevel level, String preset, Vec3 at, float radius, int life) {
        ArcEffects.preset(preset).color(CYAN).radius(radius).life(life).light(0).silent().from(Anchor.at(at)).at(at).play(level);
    }

    public static void sound(ServerLevel level, BlockPos pos, String name) {
        level.playSound(null, pos, ModContent.sounds().get(name), SoundSource.BLOCKS, 0.35F, 1.0F);
    }
}
