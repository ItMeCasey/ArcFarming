package com.itmecasey.arcfarming.menu;

import com.itmecasey.arcfarming.FarmConfig;
import com.itmecasey.arcfarming.Kind;
import com.itmecasey.arcfarming.Menus;
import com.itmecasey.arcfarming.Resource;
import com.itmecasey.arcfarming.block.MachineBlock;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.barelycore.api.gui.FaceState;
import com.itmecasey.barelycore.api.inventory.MenuTransfers;
import com.itmecasey.barelycore.api.inventory.PlayerInventorySlots;
import com.itmecasey.barelycore.api.inventory.SlotRange;
import com.itmecasey.barelycore.api.layout.FaceLabel;
import com.itmecasey.barelycore.api.layout.UpgradeStripLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The screen of every machine: its storage, three chip slots, and the settings its side panel changes. */
public class MachineMenu extends AbstractContainerMenu {
    public static final int BAR_COLUMN = 18;
    public static final int STORAGE_Y = 36;
    public static final int WIDTH = 176;
    /** The upgrade strip starts at the panel's top; Core's layout puts it this far down on its own. */
    public static final int STRIP_LIFT = UpgradeStripLayout.Y;

    public static final int BUTTON_GRID = 0;
    public static final int BUTTON_MODE = 1;
    public static final int BUTTON_CAP_DOWN = 2;
    public static final int BUTTON_CAP_UP = 3;
    public static final int BUTTON_MUTE = 4;
    public static final int BUTTON_EFFECTS = 5;
    public static final int BUTTON_AUTO_IMPORT = 6;
    public static final int BUTTON_AUTO_EXPORT = 7;
    /** All off, copy and reset, three buttons for each resource. */
    public static final int BUTTON_BULK = 60;
    /** Six buttons: x down, x up, y down, y up, z down, z up. */
    public static final int BUTTON_OFFSET = 11;
    public static final int BUTTON_OFFSET_RESET = 17;
    /** Twelve buttons for each resource: six faces forward, then six backward. */
    public static final int BUTTON_FACE = 20;

    public final Kind kind;
    public final BlockPos pos;
    private final Container machine;
    private final ContainerData data;

    /** Client side: the kind comes from the block that was clicked. */
    public MachineMenu(int id, Inventory inventory, BlockPos pos) {
        this(id, inventory, kindAt(inventory, pos), pos);
    }

    private MachineMenu(int id, Inventory inventory, Kind kind, BlockPos pos) {
        this(id, inventory, kind, pos, new SimpleContainer(kind.slots + MachineBlockEntity.CHIPS), new SimpleContainerData(14));
    }

    public MachineMenu(int id, Inventory inventory, MachineBlockEntity machine, ContainerData data) {
        this(id, inventory, machine.kind, machine.getBlockPos(), machine, data);
    }

    private MachineMenu(int id, Inventory inventory, Kind kind, BlockPos pos, Container machine, ContainerData data) {
        super(Menus.MACHINE.type(), id);
        this.kind = kind;
        this.pos = pos;
        this.machine = machine;
        this.data = data;
        int columns = columns(kind);
        int left = storageLeft(kind);
        // a short grid sits in the middle of the height the bars take
        int top = STORAGE_Y + (rows(kind) - (kind.slots + columns - 1) / columns) * 9;
        for (int i = 0; i < kind.slots; i++) {
            if (kind == Kind.PYLON) {
                // bucket in with the empty one below it, fertilizer a slot's width to the right
                addSlot(slot(i, left + (i == MachineBlockEntity.PYLON_PELLETS ? 36 : 0),
                        STORAGE_Y + (i == MachineBlockEntity.PYLON_BUCKETS ? 36 : 0)));
            } else {
                addSlot(slot(i, left + (i % columns) * 18, top + (i / columns) * 18));
            }
        }
        UpgradeStripLayout strip = strip(kind);
        for (int i = 0; i < MachineBlockEntity.CHIPS; i++) {
            addSlot(slot(kind.slots + i, strip.slot(i).x() + 1, strip.slot(i).y() + 1 - STRIP_LIFT));
        }
        int playerLeft = 8;
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(playerSlot(inventory, 9 + row * 9 + column, playerLeft + column * 18, inventoryY(kind) + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(playerSlot(inventory, column, playerLeft + column * 18, inventoryY(kind) + 58));
        }
        addDataSlots(data);
    }

    public static int bars(Kind kind) {
        return kind.tank > 0 ? 2 : 1;
    }

    public static int columns(Kind kind) {
        return switch (kind) {
            case PLANTER, DOCK -> 3;
            case RANCHER, BREEDER, REACTOR -> 6;
            case HARVESTER -> 7;
            default -> Math.max(1, kind.slots);
        };
    }

    public static int rows(Kind kind) {
        return Math.max(3, (kind.slots + columns(kind) - 1) / columns(kind));
    }

    public static int inventoryY(Kind kind) {
        return STORAGE_Y + rows(kind) * 18 + 22;
    }

    public static int height(Kind kind) {
        return inventoryY(kind) + 82;
    }

    /** The first slot's x: the slots are centered between the bars and the right side of the panel. */
    public static int storageLeft(Kind kind) {
        int from = 7 + BAR_COLUMN * bars(kind);
        int to = WIDTH - 7;
        return from + (to - from - columns(kind) * 18) / 2 + 1;
    }

    /** The chip slots, a few pixels clear of the panel's right edge. */
    public static UpgradeStripLayout strip(Kind kind) {
        return new UpgradeStripLayout(WIDTH + 4, MachineBlockEntity.CHIPS);
    }

    private static Kind kindAt(Inventory inventory, BlockPos pos) {
        return inventory.player.level().getBlockState(pos).getBlock() instanceof MachineBlock block ? block.kind() : Kind.HARVESTER;
    }

    private Slot playerSlot(Inventory inventory, int index, int x, int y) {
        return new Slot(inventory, index, x, y, index < 9 ? Slot.Section.HOTBAR : Slot.Section.INVENTORY);
    }

    private Slot slot(int index, int x, int y) {
        return new Slot(machine, index, x, y, Slot.Section.CONTAINER) {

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

    public boolean autoImport() {
        return (data.get(8) & 1) != 0;
    }

    public boolean autoExport() {
        return (data.get(8) & 2) != 0;
    }

    public boolean mute() {
        return (data.get(8) & 4) != 0;
    }

    public boolean effects() {
        return (data.get(8) & 8) != 0;
    }

    /** How far the work area is moved along x (0), y (1) or z (2). */
    public int offset(int axis) {
        return data.get(9 + axis) - 64;
    }

    /** The side of the block a face label means, for a block whose front faces {@code front}. */
    public static Direction direction(FaceLabel face, Direction front) {
        return switch (face) {
            case TOP -> Direction.UP;
            case BOTTOM -> Direction.DOWN;
            case FRONT -> front;
            case BACK -> front.getOpposite();
            case LEFT -> front.getClockWise();
            case RIGHT -> front.getCounterClockWise();
        };
    }

    public FaceState state(Resource resource, Direction side) {
        int[] slots = {7, 12, 13};
        FaceState[] states = resource.states(kind);
        return states[(data.get(slots[resource.ordinal()]) >> side.get3DDataValue() * 2 & 3) % states.length];
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(machine instanceof MachineBlockEntity be)) {
            return false;
        }
        int resources = Resource.values().length;
        if (id >= BUTTON_FACE && id < BUTTON_FACE + 12 * resources) {
            Resource resource = Resource.values()[(id - BUTTON_FACE) / 12];
            int index = (id - BUTTON_FACE) % 12;
            Direction side = direction(FaceLabel.values()[index % 6], be.getBlockState().getValue(MachineBlock.FACING));
            int now = be.sides[resource.ordinal()] >> side.get3DDataValue() * 2 & 3;
            be.setFace(resource, side, now + (index < 6 ? 1 : -1));
            be.sync();
            return true;
        }
        if (id >= BUTTON_BULK && id < BUTTON_BULK + 3 * resources) {
            Resource resource = Resource.values()[(id - BUTTON_BULK) / 3];
            int value = switch ((id - BUTTON_BULK) % 3) {
                case 0 -> resource.states(kind).length - 1;
                case 1 -> be.sides[resource.ordinal()] >> Direction.UP.get3DDataValue() * 2 & 3;
                default -> 0;
            };
            for (Direction side : Direction.values()) {
                be.setFace(resource, side, value);
            }
            be.sync();
            return true;
        }
        if (id >= BUTTON_OFFSET && id < BUTTON_OFFSET + 6) {
            int axis = (id - BUTTON_OFFSET) / 2;
            int step = (id - BUTTON_OFFSET) % 2 == 0 ? -1 : 1;
            int max = axis == 1 ? MachineBlockEntity.MAX_OFFSET_Y : MachineBlockEntity.MAX_OFFSET;
            switch (axis) {
                case 0 -> be.offsetX = Math.clamp(be.offsetX + step, -max, max);
                case 1 -> be.offsetY = Math.clamp(be.offsetY + step, -max, max);
                default -> be.offsetZ = Math.clamp(be.offsetZ + step, -max, max);
            }
            be.sync();
            return true;
        }
        switch (id) {
            case BUTTON_GRID -> be.showGrid = !be.showGrid;
            case BUTTON_MODE -> be.fuelMode = !be.fuelMode;
            case BUTTON_CAP_DOWN -> be.penCap = Math.max(1, be.penCap - (be.penCap > 10 ? 5 : 1));
            case BUTTON_CAP_UP -> be.penCap = Math.min(FarmConfig.maxPenCap.get(), be.penCap + (be.penCap >= 10 ? 5 : 1));
            case BUTTON_MUTE -> be.mute = !be.mute;
            case BUTTON_EFFECTS -> be.effects = !be.effects;
            case BUTTON_AUTO_IMPORT -> be.autoImport = !be.autoImport;
            case BUTTON_AUTO_EXPORT -> be.autoExport = !be.autoExport;
            case BUTTON_OFFSET_RESET -> {
                be.offsetX = 0;
                be.offsetY = 0;
                be.offsetZ = 0;
            }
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
