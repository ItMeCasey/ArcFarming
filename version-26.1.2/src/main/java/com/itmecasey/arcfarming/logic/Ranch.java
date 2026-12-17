package com.itmecasey.arcfarming.logic;

import com.itmecasey.arceffects.api.Anchor;
import com.itmecasey.arceffects.api.ArcEffects;
import com.itmecasey.arcfarming.Rules;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Shearing and milking, feeding, and moving babies out. */
public final class Ranch {
    private static final int MILK_COOLDOWN = 600;

    private Ranch() {
    }

    public static void rancher(ServerLevel level, BlockPos pos, MachineBlockEntity m) {
        // eggs and scutes lie around on their own
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, m.area(1, 3), e -> e.isAlive() && produce(e.getItem()))) {
            ItemStack left = m.store(drop.getItem());
            if (left.isEmpty()) {
                drop.discard();
            } else {
                drop.setItem(left);
            }
        }
        if (m.work > 0) {
            m.work -= 1;
        }
        for (Animal animal : level.getEntitiesOfClass(Animal.class, m.area(1, 3), a -> a.isAlive() && !a.isBaby())) {
            boolean did = false;
            if (animal instanceof Sheep sheep && sheep.readyForShearing()) {
                if (!m.pay(m.cost())) {
                    return;
                }
                sheep.shear(level, SoundSource.BLOCKS, new ItemStack(Items.SHEARS));
                int bonus = m.tier("fortune") == 0 ? 0 : level.getRandom().nextInt(m.tier("fortune") + 1);
                for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, sheep.getBoundingBox().inflate(2), e -> produce(e.getItem()))) {
                    ItemStack wool = drop.getItem().copy();
                    wool.grow(bonus);
                    bonus = 0;
                    ItemStack left = m.store(wool);
                    if (left.isEmpty()) {
                        drop.discard();
                    } else {
                        drop.setItem(left);
                    }
                }
                did = true;
            } else if (animal instanceof AbstractCow && m.work == 0) {
                var milk = new BarelyCoreFluidStack(MachineBlockEntity.milk(), 1000);
                if (m.tank().insert(milk, true) == 1000 && m.pay(m.cost())) {
                    m.tank().insert(milk, false);
                    m.work = MILK_COOLDOWN / Rules.interval(m.tier("speed"));
                    did = true;
                }
            } else if (animal instanceof Armadillo armadillo && m.cursor-- <= 0) {
                if (m.pay(m.cost()) && armadillo.brushOffScute(null, new ItemStack(Items.BRUSH))) {
                    m.cursor = 60;
                    did = true;
                }
            }
            if (did) {
                Logic.event("ranched", level, pos, animal, 1);
                Logic.effect(m, level, "pulse", animal.position().add(0, 0.6, 0), 1.2F, 20);
                Logic.sound(m, level, pos, "rancher");
                return;
            }
        }
    }

    private static boolean produce(ItemStack stack) {
        return stack.is(ItemTags.WOOL) || stack.is(ItemTags.EGGS)
                || stack.is(Items.TURTLE_SCUTE) || stack.is(Items.ARMADILLO_SCUTE);
    }

    public static void breeder(ServerLevel level, BlockPos pos, MachineBlockEntity m) {
        List<Animal> animals = level.getEntitiesOfClass(Animal.class, m.area(1, 3), Animal::isAlive);
        if (animals.size() >= m.penCap) {
            return;
        }
        for (Animal first : animals) {
            if (!ready(first)) {
                continue;
            }
            EntityType<?> type = first.getType();
            Animal second = animals.stream().filter(a -> a != first && a.getType() == type && ready(a)).findFirst().orElse(null);
            if (second == null) {
                continue;
            }
            for (int slot = 0; slot < m.kind.slots; slot++) {
                ItemStack food = m.getItem(slot);
                if (food.getCount() >= 2 && first.isFood(food)) {
                    if (!m.pay(m.cost())) {
                        return;
                    }
                    food.shrink(2);
                    m.setChanged();
                    first.setInLove(null);
                    second.setInLove(null);
                    Logic.event("bred", level, pos, first, 2);
                    Logic.effect(m, level, "orbs", first.position().add(0, 1.2, 0), 0.6F, 30);
                    Logic.effect(m, level, "orbs", second.position().add(0, 1.2, 0), 0.6F, 30);
                    Logic.sound(m, level, pos, "breeder");
                    return;
                }
            }
        }
    }

    private static boolean ready(Animal animal) {
        return animal.getAge() == 0 && !animal.isBaby() && !animal.isInLove() && animal.canFallInLove();
    }

    /** Blocks a gliding baby covers in a tick. */
    private static final double GLIDE_SPEED = 0.3;
    /** How high above the straight line the middle of a glide rises, to clear fences. */
    private static final double GLIDE_LIFT = 1.6;

    public static void separator(ServerLevel level, BlockPos pos, MachineBlockEntity m) {
        if (m.dropPoint == null) {
            m.running = false;
            return;
        }
        Vec3 goal = Vec3.atBottomCenterOf(m.dropPoint.above());
        for (Animal baby : level.getEntitiesOfClass(Animal.class, m.area(1, 3),
                a -> a.isAlive() && a.isBaby() && !a.isLeashed() && !a.isPassenger() && a.position().distanceToSqr(goal) > 6.25)) {
            if (!m.pay(m.cost())) {
                m.running = false;
                return;
            }
            m.target = baby.getUUID();
            m.glideFrom = baby.position();
            m.cursor = 0;
            baby.getNavigation().stop();
            baby.setNoGravity(true);
            Logic.effect(m, level, "pulse", baby.position(), 0.8F, 15);
            Logic.sound(m, level, pos, "mob_separator");
            return;
        }
    }

    /** One tick of carrying the baby the Separator picked, along an arc to the drop point. */
    public static void glide(ServerLevel level, BlockPos pos, MachineBlockEntity m) {
        if (!(level.getEntity(m.target) instanceof Animal baby) || !baby.isAlive() || m.dropPoint == null || m.glideFrom == null) {
            release(level, m);
            return;
        }
        Vec3 goal = Vec3.atBottomCenterOf(m.dropPoint.above());
        int ticks = Math.max(10, (int) Math.ceil(m.glideFrom.distanceTo(goal) / GLIDE_SPEED));
        m.cursor++;
        double t = Math.min(1, m.cursor / (double) ticks);
        double eased = t * t * (3 - 2 * t);
        Vec3 at = m.glideFrom.lerp(goal, eased).add(0, GLIDE_LIFT * Math.sin(Math.PI * eased), 0);
        baby.teleportTo(at.x, at.y, at.z);
        baby.setDeltaMovement(Vec3.ZERO);
        baby.fallDistance = 0;
        if (m.effects && m.cursor % 20 == 1) {
            // a straight beam from above the machine: the tether preset's own path sags into the ground
            ArcEffects.beam("straight", "tether").color(Logic.CYAN).life(Math.min(21, ticks - m.cursor + 2)).light(0).silent()
                    .from(Anchor.at(Vec3.atBottomCenterOf(pos).add(0, 1.25, 0))).to(Anchor.on(baby, 0.5, 0.8, 0.5)).play(level);
        }
        if (t >= 1) {
            Logic.event("separated", level, pos, baby, 1);
            release(level, m);
        }
    }

    /** Lets go of the baby being carried, if there is one. */
    public static void release(ServerLevel level, MachineBlockEntity m) {
        if (m.target != null && level.getEntity(m.target) instanceof Animal baby) {
            baby.setNoGravity(false);
        }
        m.target = null;
        m.glideFrom = null;
        m.cursor = 0;
    }
}
