package com.itmecasey.arcfarming.block;

import com.itmecasey.arcdriller.item.UpgradeChipItem;
import com.itmecasey.arcfarming.ArcFarming;
import com.itmecasey.arcfarming.FarmConfig;
import com.itmecasey.arcfarming.Kind;
import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.Resource;
import com.itmecasey.arcfarming.Rules;
import com.itmecasey.arcfarming.client.FieldOverlay;
import com.itmecasey.arcfarming.logic.Dock;
import com.itmecasey.arcfarming.logic.Logic;
import com.itmecasey.arcfarming.menu.MachineMenu;
import com.itmecasey.barelycore.api.compat.BarelyCoreItemStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreTransfers;
import com.itmecasey.barelycore.api.gui.FaceState;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import com.itmecasey.barelycore.api.storage.BarelyCoreTank;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Storage, power, tank and chips of every machine. The work itself is in {@link Logic}. */
public class MachineBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int MAX_OFFSET = 16;
    public static final int MAX_OFFSET_Y = 8;

    public static final int CHIPS = 3;
    /** The Hydration Station's slots. */
    public static final int PYLON_WATER = 0;
    public static final int PYLON_PELLETS = 1;
    public static final int PYLON_BUCKETS = 2;
    public static final List<String> ACCEPTED = List.of("range", "speed", "fortune", "replant", "magnet");

    public final Kind kind;
    private NonNullList<ItemStack> items;
    private final BarelyCoreBattery battery;
    private final BarelyCoreTank tank;

    public boolean showGrid;
    public boolean fuelMode;
    public int penCap;
    public boolean running;
    /** A Planter's memory of what grew where, filled by the Harvester linked to it. */
    public final Map<BlockPos, Item> memory = new HashMap<>();
    /** The Planter a Harvester sends its seeds to. */
    @Nullable public BlockPos link;
    /** Where a Separator sends babies. */
    @Nullable public BlockPos dropPoint;
    /** Scratch state of the running machine. */
    public int work;
    public int cursor;
    @Nullable public UUID target;
    /** Where the baby a Separator is carrying was picked up. */
    @Nullable public net.minecraft.world.phys.Vec3 glideFrom;
    private int clientSize = -1;
    /** For each resource, two bits a face by {@link Direction#get3DDataValue}: an index into {@link Resource#states}. */
    public final int[] sides = new int[Resource.values().length];
    public boolean autoImport;
    public boolean autoExport;
    public boolean mute;
    public boolean effects = true;
    public int offsetX;
    public int offsetY;
    public int offsetZ;
    /** True for a moment after the machine planted or watered something. */
    public boolean active;
    private long activeUntil;
    /** The game time from which this machine may draw its next arc. */
    public long nextArc;
    private int shownItems;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            var stack = tank == null ? null : tank.getStack(0);
            return switch (index) {
                case 0 -> energy() & 0xFFFF;
                case 1 -> energy() >>> 16;
                case 2 -> stack == null ? 0 : stack.amount();
                case 3 -> (showGrid ? 1 : 0) | (fuelMode ? 2 : 0) | (running ? 4 : 0);
                case 4 -> penCap;
                case 5 -> size();
                case 7 -> sides[0];
                case 12 -> sides[1];
                case 13 -> sides[2];
                case 8 -> (autoImport ? 1 : 0) | (autoExport ? 2 : 0) | (mute ? 4 : 0) | (effects ? 8 : 0);
                case 9 -> offsetX + 64;
                case 10 -> offsetY + 64;
                case 11 -> offsetZ + 64;
                default -> stack == null || stack.isEmpty() ? 0 : BuiltInRegistries.FLUID.getId(stack.fluid());
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 14;
        }
    };

    public MachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.MACHINE_ENTITY, pos, state);
        kind = ((MachineBlock) state.getBlock()).kind();
        items = NonNullList.withSize(kind.slots + CHIPS, ItemStack.EMPTY);
        boolean source = kind == Kind.REACTOR;
        battery = new BarelyCoreBattery(kind.capacity, source ? 0 : kind.capacity, source ? 100_000 : 0, this::setChanged);
        tank = kind.tank > 0 ? new BarelyCoreTank(kind.tank, this::acceptsFluid, this::setChanged) : null;
        penCap = FarmConfig.defaultPenCap.get();
    }

    private boolean acceptsFluid(Fluid fluid) {
        return switch (kind) {
            case PYLON -> fluid == Fluids.WATER;
            case RANCHER -> fluid == milk();
            case REACTOR -> fluid == ArcFarming.bioFuel.source().get();
            default -> false;
        };
    }

    public static Fluid milk() {
        return com.itmecasey.arcfarming.LoaderHooks.milk.get();
    }

    public BarelyCoreBattery battery() {
        return battery;
    }

    public FaceState face(Resource resource, Direction side) {
        FaceState[] states = resource.states(kind);
        return states[(sides[resource.ordinal()] >> side.get3DDataValue() * 2 & 3) % states.length];
    }

    public void setFace(Resource resource, Direction side, int state) {
        int shift = side.get3DDataValue() * 2;
        int index = Math.floorMod(state, resource.states(kind).length);
        sides[resource.ordinal()] = sides[resource.ordinal()] & ~(3 << shift) | index << shift;
        if (level != null) {
            com.itmecasey.arcfarming.LoaderHooks.sidesChanged.accept(level, worldPosition);
        }
        setChanged();
    }

    public boolean takesIn(Resource resource, @Nullable Direction side) {
        return side == null || face(resource, side) == FaceState.BOTH || face(resource, side) == FaceState.IMPORT;
    }

    public boolean givesOut(Resource resource, @Nullable Direction side) {
        return side == null || face(resource, side) == FaceState.BOTH || face(resource, side) == FaceState.EXPORT;
    }

    /** The battery as that face shows it: nothing on a face that is closed to power. */
    @Nullable
    public BarelyCoreBattery battery(@Nullable Direction side) {
        return side == null || face(Resource.ENERGY, side) != FaceState.BLOCKED ? battery : null;
    }

    @Nullable
    public BarelyCoreTank tank(@Nullable Direction side) {
        return side == null || face(Resource.FLUID, side) != FaceState.BLOCKED ? tank : null;
    }

    /** The middle of the work area: the machine itself, unless the player moved the area. */
    public BlockPos center() {
        return worldPosition.offset(offsetX, offsetY, offsetZ);
    }

    /** Called when the machine visibly did its job, which is what its field grid waits for. */
    public void activity() {
        if (level != null) {
            activeUntil = level.getGameTime() + 40;
        }
    }

    private void autoMove(ServerLevel server) {
        for (Direction side : Direction.values()) {
            boolean in = autoImport && face(Resource.ITEMS, side) == FaceState.IMPORT;
            boolean out = autoExport && face(Resource.ITEMS, side) == FaceState.EXPORT;
            if (!in && !out) {
                continue;
            }
            BarelyCoreItemStorage other = BarelyCoreTransfers.items(server, worldPosition.relative(side), side.getOpposite());
            if (other == null) {
                continue;
            }
            for (int i = 0; out && i < kind.slots; i++) {
                if (!items.get(i).isEmpty() && exportable(i)) {
                    items.set(i, other.insert(items.get(i).copy(), false));
                }
            }
            for (int i = 0; in && i < other.size(); i++) {
                ItemStack offered = other.extract(i, 64, true);
                if (offered.isEmpty()) {
                    continue;
                }
                ItemStack left = store(offered);
                if (offered.getCount() > left.getCount()) {
                    other.extract(i, offered.getCount() - left.getCount(), false);
                }
            }
            setChanged();
        }
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        if (face(Resource.ITEMS, side) == FaceState.BLOCKED) {
            return new int[0];
        }
        return java.util.stream.IntStream.range(0, kind.slots).toArray();
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot < kind.slots && fits(kind, slot, stack) && takesIn(Resource.ITEMS, side);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot < kind.slots && exportable(slot) && givesOut(Resource.ITEMS, side);
    }

    /** The Hydration Station only hands back its empty buckets. */
    private boolean exportable(int slot) {
        return kind != Kind.PYLON || slot == PYLON_BUCKETS;
    }

    @Nullable
    public BarelyCoreTank tank() {
        return tank;
    }

    public int energy() {
        return battery.amount();
    }

    /** Takes FE for one operation if all of it is there. */
    public boolean pay(int fe) {
        if (battery.amount() < fe) {
            return false;
        }
        battery.set(battery.amount() - fe);
        setChanged();
        return true;
    }

    public int tier(String augment) {
        int tier = 0;
        for (int i = kind.slots; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (stack.getItem() instanceof UpgradeChipItem chip && chip.augment().equals(augment)) {
                tier += stack.getCount();
            }
        }
        return Math.min(5, tier);
    }

    public int size() {
        return Rules.size(kind.area, tier("range"));
    }

    public int cost() {
        return Rules.cost(kind.power, tier("range"), tier("speed"), tier("fortune"), FarmConfig.powerPercent.get());
    }

    /** The space the machine works in: its square, from a little below the block to above it. */
    public AABB area(int down, int up) {
        int r = size() / 2;
        BlockPos p = center();
        return new AABB(p.getX() - r, p.getY() - down, p.getZ() - r, p.getX() + r + 1, p.getY() + up + 1, p.getZ() + r + 1);
    }

    /** Puts as much of the stack as fits into the storage slots and returns the rest. */
    public ItemStack store(ItemStack stack) {
        ItemStack left = stack.copy();
        for (int pass = 0; pass < 2 && !left.isEmpty(); pass++) {
            for (int i = 0; i < kind.slots && !left.isEmpty(); i++) {
                ItemStack in = items.get(i);
                if (pass == 0 && !in.isEmpty() && ItemStack.isSameItemSameTags(in, left)) {
                    int n = Math.min(left.getCount(), in.getMaxStackSize() - in.getCount());
                    in.grow(n);
                    left.shrink(n);
                } else if (pass == 1 && in.isEmpty() && fits(kind, i, left)) {
                    items.set(i, left.split(left.getMaxStackSize()));
                }
            }
        }
        setChanged();
        return left;
    }

    public boolean hasFreeSlot() {
        for (int i = 0; i < kind.slots; i++) {
            if (items.get(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineBlockEntity machine) {
        boolean was = machine.running;
        boolean wasActive = machine.active;
        int sizeBefore = machine.clientSize;
        Logic.tick((ServerLevel) level, pos, machine);
        machine.active = level.getGameTime() < machine.activeUntil;
        if ((level.getGameTime() + pos.asLong()) % 20 == 0 && (machine.autoImport || machine.autoExport)) {
            machine.autoMove((ServerLevel) level);
        }
        if (machine.kind == Kind.PLANTER) {
            // the crops drawn on top of a Planter come from its slots, so the client needs them when they change
            int hash = 1;
            for (int i = 0; i < machine.kind.slots; i++) {
                hash = hash * 31 + (machine.items.get(i).isEmpty() ? 0 : BuiltInRegistries.ITEM.getId(machine.items.get(i).getItem()));
            }
            if (hash != machine.shownItems) {
                machine.shownItems = hash;
                machine.sync();
            }
        }
        if (state.getValue(MachineBlock.LIT) != machine.running) {
            level.setBlock(pos, state.setValue(MachineBlock.LIT, machine.running), 3);
        }
        machine.clientSize = machine.size();
        if (was != machine.running || wasActive != machine.active || sizeBefore != machine.clientSize) {
            machine.sync();
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, MachineBlockEntity machine) {
        FieldOverlay.track(machine);
    }

    public void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new MachineMenu(id, inventory, this, data);
    }

    // 1.20.1's container block entity leaves the slot handling to the subclass
    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack taken = ContainerHelper.removeItem(items, slot, amount);
        if (!taken.isEmpty()) {
            setChanged();
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public boolean stillValid(net.minecraft.world.entity.player.Player player) {
        return net.minecraft.world.Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    /** What may sit in a slot. */
    public static boolean fits(Kind kind, int slot, ItemStack stack) {
        if (slot >= kind.slots) {
            return stack.getItem() instanceof UpgradeChipItem chip && ACCEPTED.contains(chip.augment());
        }
        if (kind == Kind.PYLON) {
            return slot == PYLON_WATER ? stack.is(net.minecraft.world.item.Items.WATER_BUCKET)
                    : slot == PYLON_PELLETS && stack.is(ModContent.PELLET);
        }
        return true;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < kind.slots && fits(kind, slot, stack);
    }

    /** Called by the block when the machine is replaced or broken, after its contents and chips dropped. A dock takes its drone with it. */
    public void preRemoveSideEffects() {
        BlockPos pos = worldPosition;
        if (kind == Kind.DOCK && level instanceof ServerLevel server) {
            Dock.remove(server, pos);
        }
        if (kind == Kind.SEPARATOR && level instanceof ServerLevel server) {
            com.itmecasey.arcfarming.logic.Ranch.release(server, this);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("slots", kind.slots);
        battery.save(out, "energy");
        if (tank != null) {
            tank.save(out, "tank");
        }
        out.putBoolean("grid", showGrid);
        if (kind == Kind.SEPARATOR && target != null && glideFrom != null) {
            out.putString("carrying", target.toString());
            net.minecraft.world.phys.Vec3.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, glideFrom)
                    .result().ifPresent(tag -> out.put("glide_from", tag));
        }
        out.putBoolean("fuel_mode", fuelMode);
        out.putBoolean("running", running);
        out.putInt("pen_cap", penCap);
        out.putInt("work", work);
        out.putInt("range", tier("range"));
        for (Resource resource : Resource.values()) {
            out.putInt("sides_" + resource.name().toLowerCase(java.util.Locale.ROOT), sides[resource.ordinal()]);
        }
        out.putBoolean("auto_import", autoImport);
        out.putBoolean("auto_export", autoExport);
        out.putBoolean("mute", mute);
        out.putBoolean("effects", effects);
        out.putBoolean("active", active);
        out.putInt("offset_x", offsetX);
        out.putInt("offset_y", offsetY);
        out.putInt("offset_z", offsetZ);
        if (link != null) {
            out.putLong("link", link.asLong());
        }
        if (dropPoint != null) {
            out.putLong("drop_point", dropPoint.asLong());
        }
        StringBuilder remembered = new StringBuilder();
        memory.forEach((p, item) -> remembered.append(p.asLong()).append('=').append(BuiltInRegistries.ITEM.getKey(item)).append(';'));
        out.putString("memory", remembered.toString());
    }

    @Override
    public void load(CompoundTag input) {
        super.load(input);
        items = NonNullList.withSize(kind.slots + CHIPS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        // a Hydration Station saved with two slots had its chips where the bucket output is now
        int saved = (input.contains("slots") ? input.getInt("slots") : kind == Kind.PYLON ? 2 : kind.slots);
        if (saved < kind.slots) {
            for (int i = CHIPS - 1; i >= 0; i--) {
                items.set(kind.slots + i, items.get(saved + i));
                items.set(saved + i, ItemStack.EMPTY);
            }
        }
        battery.load(input, "energy");
        if (tank != null) {
            tank.load(input, "tank");
        }
        showGrid = (input.contains("grid") ? input.getBoolean("grid") : false);
        String carrying = (input.contains("carrying") ? input.getString("carrying") : "");
        if (!carrying.isEmpty()) {
            target = UUID.fromString(carrying);
            glideFrom = input.contains("glide_from") ? net.minecraft.world.phys.Vec3.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, input.get("glide_from")).result().orElse(null) : null;
        }
        fuelMode = (input.contains("fuel_mode") ? input.getBoolean("fuel_mode") : false);
        running = (input.contains("running") ? input.getBoolean("running") : false);
        penCap = (input.contains("pen_cap") ? input.getInt("pen_cap") : FarmConfig.defaultPenCap.get());
        work = (input.contains("work") ? input.getInt("work") : 0);
        for (Resource resource : Resource.values()) {
            sides[resource.ordinal()] = input.getInt("sides_" + resource.name().toLowerCase(java.util.Locale.ROOT));
        }
        autoImport = (input.contains("auto_import") ? input.getBoolean("auto_import") : false);
        autoExport = (input.contains("auto_export") ? input.getBoolean("auto_export") : false);
        mute = (input.contains("mute") ? input.getBoolean("mute") : false);
        effects = (input.contains("effects") ? input.getBoolean("effects") : true);
        active = (input.contains("active") ? input.getBoolean("active") : false);
        offsetX = (input.contains("offset_x") ? input.getInt("offset_x") : 0);
        offsetY = (input.contains("offset_y") ? input.getInt("offset_y") : 0);
        offsetZ = (input.contains("offset_z") ? input.getInt("offset_z") : 0);
        clientSize = Rules.size(kind.area, (input.contains("range") ? input.getInt("range") : 0));
        long none = Long.MIN_VALUE;
        long l = (input.contains("link") ? input.getLong("link") : none);
        link = l == none ? null : BlockPos.of(l);
        long d = (input.contains("drop_point") ? input.getLong("drop_point") : none);
        dropPoint = d == none ? null : BlockPos.of(d);
        memory.clear();
        for (String entry : (input.contains("memory") ? input.getString("memory") : "").split(";")) {
            int eq = entry.indexOf('=');
            if (eq > 0) {
                ResourceLocation id = ResourceLocation.tryParse(entry.substring(eq + 1));
                if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
                    memory.put(BlockPos.of(Long.parseLong(entry.substring(0, eq))), BuiltInRegistries.ITEM.get(id));
                }
            }
        }
    }

    /** The field size as the client knows it (chips are not synced on their own). */
    public int shownSize() {
        return clientSize > 0 ? clientSize : Rules.size(kind.area, 0);
    }
}
