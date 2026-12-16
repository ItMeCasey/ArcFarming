package com.itmecasey.arcfarming.menu;

import com.itmecasey.arcfarming.FarmConfig;
import com.itmecasey.arcfarming.Kind;
import com.itmecasey.arcfarming.Menus;
import com.itmecasey.arcfarming.block.MachineBlock;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.barelycore.api.inventory.MenuTransfers;
import com.itmecasey.barelycore.api.inventory.PlayerInventorySlots;
import com.itmecasey.barelycore.api.inventory.SlotRange;
import com.itmecasey.barelycore.api.layout.UpgradeStripLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The screen of every machine: its storage, three chip slots, and buttons for grid, mode and pen cap. */
public class MachineMenu extends AbstractContainerMenu {
    public static final int STORAGE_X = 8;
    public static final int STORAGE_Y = 36;
    public static final int INVENTORY_Y = 112;
    public static final int BUTTON_GRID = 0;
    public static final int BUTTON_MODE = 1;
    public static final int BUTTON_CAP_DOWN = 2;
    public static final int BUTTON_CAP_UP = 3;
    public static final UpgradeStripLayout STRIP = new UpgradeStripLayout(176, MachineBlockEntity.CHIPS);

    public final Kind kind;
    private final Container machine;
    private final ContainerData data;

    /** Client side: the kind comes from the block that was clicked. */
    public MachineMenu(int id, Inventory inventory, BlockPos pos) {
        this(id, inventory, kindAt(inventory, pos));
    }

    private MachineMenu(int id, Inventory inventory, Kind kind) {
        this(id, inventory, kind, new SimpleContainer(kind.slots + MachineBlockEntity.CHIPS), new SimpleContainerData(7));
    }

    public MachineMenu(int id, Inventory inventory, MachineBlockEntity machine, ContainerData data) {
        this(id, inventory, machine.kind, machine, data);
    }

    private MachineMenu(int id, Inventory inventory, Kind kind, Container machine, ContainerData data) {
        super(Menus.MACHINE.type(), id);
        this.kind = kind;
        this.machine = machine;
        this.data = data;
        for (int i = 0; i < kind.slots; i++) {
            addSlot(slot(i, STORAGE_X + (i % 9) * 18, STORAGE_Y + (i / 9) * 18));
        }
        for (int i = 0; i < MachineBlockEntity.CHIPS; i++) {
            addSlot(slot(kind.slots + i, STRIP.slot(i).x() + 1, STRIP.slot(i).y() + 1));
        }
        addStandardInventorySlots(inventory, 8, INVENTORY_Y);
        addDataSlots(data);
    }

    private static Kind kindAt(Inventory inventory, BlockPos pos) {
        return inventory.player.level().getBlockState(pos).getBlock() instanceof MachineBlock block ? block.kind() : Kind.HARVESTER;
    }

    private Slot slot(int index, int x, int y) {
        return new Slot(machine, index, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return MachineBlockEntity.fits(kind, index, stack);
            }
        };
    }

    public int energy() {
        return (data.get(0) & 0xFFFF) | data.get(1) << 16;
    }

    public int fluidAmount() {
        return data.get(2) & 0xFFFF;
    }

    public boolean grid() {
        return (data.get(3) & 1) != 0;
    }

    public boolean fuelMode() {
        return (data.get(3) & 2) != 0;
    }

    public int penCap() {
        return data.get(4);
    }

    public int size() {
        return data.get(5);
    }

    public int fluidId() {
        return data.get(6);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(machine instanceof MachineBlockEntity be)) {
            return false;
        }
        switch (id) {
            case BUTTON_GRID -> be.showGrid = !be.showGrid;
            case BUTTON_MODE -> {
                be.fuelMode = !be.fuelMode;
            }
            case BUTTON_CAP_DOWN -> be.penCap = Math.max(1, be.penCap - (be.penCap > 10 ? 5 : 1));
            case BUTTON_CAP_UP -> be.penCap = Math.min(FarmConfig.maxPenCap.get(), be.penCap + (be.penCap >= 10 ? 5 : 1));
            default -> {
                return false;
            }
        }
        be.sync();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int own = kind.slots + MachineBlockEntity.CHIPS;
        boolean moved = MenuTransfers.moveBetweenMachineAndPlayer(this::moveItemStackTo, stack, new SlotRange(0, own),
                new PlayerInventorySlots(new SlotRange(own, own + 27), new SlotRange(own + 27, own + 36)), index);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return machine.stillValid(player);
    }
}
