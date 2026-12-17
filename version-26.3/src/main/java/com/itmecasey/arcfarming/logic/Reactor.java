package com.itmecasey.arcfarming.logic;

import com.itmecasey.arcfarming.ArcFarming;
import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.barelycore.api.compat.BarelyCoreEnergyStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.compat.BarelyCoreTransfers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Organic matter into FE, or into Bio-Fuel. */
public final class Reactor {
    /** FE from one compostable item. */
    public static final int FE_PER_ITEM = 4_000;
    public static final int FE_PER_CANISTER = 120_000;
    public static final int MB_PER_ITEM = 100;

    private Reactor() {
    }

    public static boolean organic(ItemStack stack) {
        return stack.has(DataComponents.COMPOSTABLE);
    }

    public static void tick(ServerLevel level, BlockPos pos, MachineBlockEntity m) {
        boolean on = m.fuelMode ? fuel(level, m) : power(m);
        m.running = on;
        if (on && Math.floorMod(level.getGameTime() + pos.asLong(), 60) == 0) {
            Logic.effect(m, level, "orbs", Vec3.atCenterOf(pos).add(0, 0.9, 0), 0.7F, 50);
            Logic.sound(m, level, pos, "bio_reactor");
        }
        push(level, pos, m);
    }

    public static boolean power(MachineBlockEntity m) {
        if (m.work <= 0 && m.energy() < m.kind.capacity) {
            for (int i = 0; i < m.kind.slots; i++) {
                ItemStack stack = m.getItem(i);
                if (stack.is(ModContent.CANISTER)) {
                    m.work = FE_PER_CANISTER;
                    m.setItem(i, new ItemStack(ModContent.EMPTY_CANISTER));
                    break;
                }
                if (organic(stack)) {
                    m.work = FE_PER_ITEM;
                    stack.shrink(1);
                    break;
                }
            }
            if (m.work <= 0 && m.tank().getStack(0).amount() >= 10) {
                m.tank().extract(0, 10, false);
                m.work = FE_PER_CANISTER / 100;
            }
        }
        int made = Math.min(m.kind.power, Math.min(m.work, m.kind.capacity - m.energy()));
        if (made <= 0) {
            return false;
        }
        m.battery().set(m.energy() + made);
        m.work -= made;
        m.setChanged();
        return true;
    }

    private static boolean fuel(ServerLevel level, MachineBlockEntity m) {
        if (level.getGameTime() % 20 != 0) {
            return m.running;
        }
        return refine(m);
    }

    /** One second of fuel mode: fills empty canisters from the tank, then turns one item into Bio-Fuel. */
    public static boolean refine(MachineBlockEntity m) {
        for (int i = 0; i < m.kind.slots; i++) {
            ItemStack stack = m.getItem(i);
            if (stack.is(ModContent.EMPTY_CANISTER) && m.tank().getStack(0).amount() >= 1000) {
                ItemStack full = new ItemStack(ModContent.CANISTER);
                if (stack.getCount() == 1) {
                    m.tank().extract(0, 1000, false);
                    m.setItem(i, full);
                } else if (m.hasFreeSlot()) {
                    m.tank().extract(0, 1000, false);
                    stack.shrink(1);
                    m.store(full);
                }
            }
        }
        var batch = new BarelyCoreFluidStack(ArcFarming.bioFuel.source().get(), MB_PER_ITEM);
        if (m.tank().insert(batch, true) != MB_PER_ITEM) {
            return false;
        }
        for (int i = 0; i < m.kind.slots; i++) {
            ItemStack stack = m.getItem(i);
            if (organic(stack)) {
                stack.shrink(1);
                m.tank().insert(batch, false);
                m.setChanged();
                return true;
            }
        }
        return false;
    }

    private static void push(ServerLevel level, BlockPos pos, MachineBlockEntity m) {
        for (Direction side : Direction.values()) {
            int offered = Math.min(m.energy(), 10_000);
            if (offered <= 0) {
                return;
            }
            BarelyCoreEnergyStorage target = BarelyCoreTransfers.energy(level, pos.relative(side), side.getOpposite());
            if (target != null && m.givesOut(com.itmecasey.arcfarming.Resource.ENERGY, side)) {
                int taken = target.insert(offered, false);
                m.battery().set(m.energy() - taken);
            }
        }
    }
}
