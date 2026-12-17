package com.itmecasey.arcfarming.logic;

import com.itmecasey.arcfarming.Kind;
import com.itmecasey.arceffects.api.Anchor;
import com.itmecasey.arceffects.api.ArcEffects;
import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.Rules;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.arcfarming.script.ScriptEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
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
                if (m.kind == Kind.SEPARATOR && m.target != null) {
                    m.running = true;
                    Ranch.glide(level, pos, m);
                    return;
                }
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

    static void event(String name, ServerLevel level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state, int count) {
        if (ScriptEvents.heard(name)) {
            fire(name, level, pos, BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(), count);
        }
    }

    static void event(String name, ServerLevel level, BlockPos pos, Entity entity, int count) {
        if (ScriptEvents.heard(name)) {
            fire(name, level, pos, BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString(), count);
        }
    }

    private static void fire(String name, ServerLevel level, BlockPos pos, String subject, int count) {
        ScriptEvents.fire(new ScriptEvents.Event(name, level.dimension().location().toString(), pos.getX(), pos.getY(), pos.getZ(), subject, count));
    }

    public static void effect(MachineBlockEntity m, ServerLevel level, String preset, Vec3 at, float radius, int life) {
        if (!m.effects) {
            return;
        }
        // Arc Effects are rebuilt on the CPU every frame while they play, so a machine gets one short bolt at a time and
        // ordinary particles for the rest. Full presets on every operation cost most of the frame rate.
        long now = level.getGameTime();
        if (m.kind != Kind.DOCK && now >= m.nextArc) {
            m.nextArc = now + 24;
            Vec3 top = Vec3.atBottomCenterOf(m.getBlockPos()).add(0, 1.0, 0);
            Vec3 end = at;
            if (end.distanceToSqr(top) < 2.5) {
                // the machine's own effect has nowhere to reach, so it strikes a spot in its field
                var random = level.getRandom();
                int size = Math.max(3, m.size());
                end = Vec3.atBottomCenterOf(m.center()).add(random.nextInt(size) - size / 2, 0.1, random.nextInt(size) - size / 2);
            }
            ArcEffects.beam("straight", "lightning").color(CYAN).width(0.6F).life(7).light(0).silent()
                    .from(Anchor.at(top)).to(Anchor.at(end)).play(level);
        }
        int count = preset.equals("dissolve") ? 6 : 10;
        double spread = radius * 0.4;
        level.sendParticles(new DustParticleOptions(Vec3.fromRGB24(CYAN).toVector3f(), 0.9F), at.x, at.y, at.z, count, spread, spread, spread, 0);
    }

    public static void sound(MachineBlockEntity m, ServerLevel level, BlockPos pos, String name) {
        if (!m.mute) {
            sound(level, pos, name);
        }
    }

    public static void sound(ServerLevel level, BlockPos pos, String name) {
        level.playSound(null, pos, ModContent.sounds().get(name), SoundSource.BLOCKS, 0.35F, 1.0F);
    }
}
