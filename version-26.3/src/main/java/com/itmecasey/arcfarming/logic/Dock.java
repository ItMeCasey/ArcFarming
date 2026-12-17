package com.itmecasey.arcfarming.logic;

import com.itmecasey.arcfarming.FarmConfig;
import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.barelycore.api.compat.BarelyCoreItemStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreTransfers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Docking Pad flies its drone: a display entity showing the drone model, moved by the dock. It fetches the nearest
 * drop in the field, puts it in the dock's slots and comes back to unload into an adjacent inventory.
 */
public final class Dock {
    public static final String TAG = "arcfarming_drone";
    private static final double SPEED = 0.28;

    private Dock() {
    }

    public static void tick(ServerLevel level, BlockPos pos, MachineBlockEntity m) {
        Entity drone = drone(level, pos);
        Vec3 home = Vec3.atBottomCenterOf(pos).add(0, 0.75, 0);
        long time = level.getGameTime();
        if (drone == null) {
            if (time % 20 == 0) {
                spawn(level, pos, home);
            }
            m.running = false;
            return;
        }
        boolean docked = drone.position().distanceToSqr(home) < 0.04;
        int fe = Math.max(0, m.kind.power * FarmConfig.powerPercent.get() / 100);
        if (docked && time % 20 == 0) {
            unload(level, pos, m);
            if (m.energy() > 0) {
                Logic.effect(m, level, "orbs", home, 0.8F, 25);
            }
        }
        ItemEntity target = null;
        if (m.target != null && level.getEntity(m.target) instanceof ItemEntity item && item.isAlive()) {
            target = item;
        } else {
            m.target = null;
            if (time % 10 == 0 && m.hasFreeSlot() && m.energy() > fe * 100) {
                for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, m.area(2, 6), e -> e.isAlive() && !e.hasPickUpDelay())) {
                    if (target == null || item.distanceToSqr(drone) < target.distanceToSqr(drone)) {
                        target = item;
                    }
                }
                if (target != null) {
                    m.target = target.getUUID();
                    Logic.sound(m, level, pos, "drone_dock");
                }
            }
        }
        Vec3 goal = home;
        if (target != null && m.hasFreeSlot() && m.energy() >= fe) {
            goal = target.position().add(0, 0.5, 0);
            if (drone.position().distanceToSqr(goal) < 0.5) {
                ItemStack left = m.store(target.getItem());
                if (left.isEmpty()) {
                    target.discard();
                } else {
                    target.setItem(left);
                }
                m.target = null;
            }
        }
        boolean flying = !docked && m.pay(fe);
        if (!docked || (target != null && m.energy() >= fe)) {
            Vec3 step = goal.subtract(drone.position());
            if (step.length() > SPEED) {
                step = step.normalize().scale(SPEED);
            }
            drone.setPos(drone.position().add(step));
            if (step.horizontalDistanceSqr() > 1.0E-4) {
                drone.setYRot((float) Math.toDegrees(Math.atan2(-step.x, step.z)));
            }
        }
        m.running = flying;
    }

    private static Entity drone(ServerLevel level, BlockPos pos) {
        Entity found = null;
        for (Entity entity : level.getEntities((Entity) null, new AABB(pos).inflate(34, 20, 34),
                e -> e instanceof Display.ItemDisplay && e.entityTags().contains(TAG + "@" + pos.asLong()))) {
            if (found == null) {
                found = entity;
            } else {
                entity.discard();
            }
        }
        return found;
    }

    private static void spawn(ServerLevel level, BlockPos pos, Vec3 at) {
        Entity drone = EntityTypes.ITEM_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
        if (drone == null) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        list.add(DoubleTag.valueOf(at.x));
        list.add(DoubleTag.valueOf(at.y));
        list.add(DoubleTag.valueOf(at.z));
        tag.put("Pos", list);
        CompoundTag item = new CompoundTag();
        item.putString("id", ModContent.MODID + ":harvester_drone");
        tag.put("item", item);
        tag.putInt("teleport_duration", 3);
        drone.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        drone.addTag(TAG + "@" + pos.asLong());
        level.addFreshEntity(drone);
    }

    /** Puts the dock's drone there now instead of at the next spawn tick. For the self test. */
    public static void ensure(ServerLevel level, BlockPos pos) {
        if (drone(level, pos) == null) {
            spawn(level, pos, Vec3.atBottomCenterOf(pos).add(0, 0.75, 0));
        }
    }

    public static void remove(ServerLevel level, BlockPos pos) {
        Entity drone = drone(level, pos);
        if (drone != null) {
            drone.discard();
        }
    }

    private static void unload(ServerLevel level, BlockPos pos, MachineBlockEntity m) {
        for (Direction side : Direction.values()) {
            BarelyCoreItemStorage out = BarelyCoreTransfers.items(level, pos.relative(side), side.getOpposite());
            if (out == null || !m.givesOut(com.itmecasey.arcfarming.Resource.ITEMS, side) || level.getBlockEntity(pos.relative(side)) instanceof MachineBlockEntity) {
                continue;
            }
            for (int i = 0; i < m.kind.slots; i++) {
                ItemStack stack = m.getItem(i);
                if (!stack.isEmpty()) {
                    m.setItem(i, out.insert(stack.copy(), false));
                }
            }
            m.setChanged();
        }
    }
}
