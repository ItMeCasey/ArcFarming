package com.itmecasey.arcfarming.block;

import com.itmecasey.arcfarming.FarmConfig;
import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.barelycore.api.storage.BarelyCoreBattery;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A fence post. It owns the spans to the nearest post south and east of it, pays for them and keeps their barrier blocks in
 * place. Posts share power with the posts they link to, so powering one powers the whole pen.
 */
public class FencePostBlockEntity extends BlockEntity {
    private final BarelyCoreBattery battery = new BarelyCoreBattery(25_000, 25_000, 0, this::setChanged);
    /** Barrier blocks this post has placed. */
    private final List<BlockPos> placed = new ArrayList<>();
    private int spans;
    /** A bit per horizontal direction whose fence the player switched off. */
    private int off;
    /** How far the drawn fence reaches south and east of this post, 0 for none. The client draws the ribbons from these. */
    private int southSpan;
    private int eastSpan;

    public int southSpan() {
        return southSpan;
    }

    public int eastSpan() {
        return eastSpan;
    }

    public FencePostBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.FENCE_ENTITY, pos, state);
    }

    public BarelyCoreBattery battery() {
        return battery;
    }

    /** The spans this post owns. */
    public int spans() {
        return spans;
    }

    /** True while this post keeps a barrier up. */
    public boolean active() {
        return !placed.isEmpty();
    }

    /** The nearest post in a direction within the span limit, or null. */
    public FencePostBlockEntity nearest(ServerLevel level, Direction direction) {
        for (int i = 1; i <= FarmConfig.fenceSpan.get(); i++) {
            BlockPos at = worldPosition.relative(direction, i);
            if (!level.isLoaded(at)) {
                return null;
            }
            if (level.getBlockEntity(at) instanceof FencePostBlockEntity post) {
                return post;
            }
        }
        return null;
    }

    public void tick(ServerLevel level) {
        if ((level.getGameTime() + worldPosition.asLong()) % 10 == 0) {
            share(level);
            rebuild(level);
        }
        int cost = FarmConfig.fencePower.get() * spans;
        if (cost > 0 && !placed.isEmpty()) {
            battery.set(Math.max(0, battery.amount() - cost));
            if (battery.amount() == 0) {
                clear(level);
            }
        }
    }

    private void share(ServerLevel level) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            FencePostBlockEntity other = nearest(level, direction);
            if (other != null && other.battery.amount() < battery.amount() - 1) {
                int moved = other.battery.insert((battery.amount() - other.battery.amount()) / 2, false);
                battery.set(battery.amount() - moved);
            }
        }
    }

    public boolean closed(Direction side) {
        return (off & 1 << side.get2DDataValue()) != 0;
    }

    /** Switches the fence on one side of this post and returns whether it is now on. */
    public boolean toggle(ServerLevel level, Direction side) {
        FencePostBlockEntity other = nearest(level, side);
        // either post of a span may have switched it off; turning it on clears both
        boolean wasOff = closed(side) || other != null && other.closed(side.getOpposite());
        if (wasOff) {
            off &= ~(1 << side.get2DDataValue());
            if (other != null) {
                other.off &= ~(1 << side.getOpposite().get2DDataValue());
                other.setChanged();
            }
        } else {
            off |= 1 << side.get2DDataValue();
        }
        rebuild(level);
        if (other != null) {
            other.rebuild(level);
        }
        return wasOff;
    }

    public void rebuild(ServerLevel level) {
        List<BlockPos> wanted = new ArrayList<>();
        int south = 0;
        int east = 0;
        spans = 0;
        for (Direction direction : new Direction[] {Direction.SOUTH, Direction.EAST}) {
            FencePostBlockEntity other = nearest(level, direction);
            if (other == null || closed(direction) || other.closed(direction.getOpposite())) {
                continue;
            }
            int length = other.worldPosition.distManhattan(worldPosition);
            if (direction == Direction.SOUTH) {
                south = length;
            } else {
                east = length;
            }
            spans++;
            for (BlockPos at = worldPosition.relative(direction); !at.equals(other.worldPosition); at = at.relative(direction)) {
                wanted.add(at.immutable());
                wanted.add(at.above().immutable());
            }
        }
        if (battery.amount() < Math.max(1, FarmConfig.fencePower.get() * spans)) {
            wanted.clear();
            south = 0;
            east = 0;
        }
        show(level, south, east);
        for (BlockPos old : placed) {
            if (!wanted.contains(old) && level.getBlockState(old).is(ModContent.BARRIER)) {
                level.setBlock(old, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        placed.clear();
        for (BlockPos at : wanted) {
            BlockState there = level.getBlockState(at);
            if (there.isAir()) {
                Direction.Axis axis = at.getX() == worldPosition.getX() ? Direction.Axis.Z : Direction.Axis.X;
                level.setBlock(at, ModContent.BARRIER.defaultBlockState().setValue(BarrierBlock.AXIS, axis).setValue(BarrierBlock.TOP, at.getY() > worldPosition.getY()), 3);
                placed.add(at);
            } else if (there.is(ModContent.BARRIER)) {
                placed.add(at);
            }
        }
        setChanged();
    }

    private void show(ServerLevel level, int south, int east) {
        if (south != southSpan || east != eastSpan) {
            southSpan = south;
            eastSpan = east;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void clear(ServerLevel level) {
        for (BlockPos at : placed) {
            if (level.getBlockState(at).is(ModContent.BARRIER)) {
                level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        placed.clear();
        setChanged();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server) {
            clear(server);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        battery.save(out, "energy");
        out.putInt("spans", spans);
        out.putInt("off", off);
        out.putInt("south", southSpan);
        out.putInt("east", eastSpan);
        StringBuilder text = new StringBuilder();
        placed.forEach(p -> text.append(p.asLong()).append(';'));
        out.putString("placed", text.toString());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        battery.load(input, "energy");
        spans = input.getIntOr("spans", 0);
        off = input.getIntOr("off", 0);
        southSpan = input.getIntOr("south", 0);
        eastSpan = input.getIntOr("east", 0);
        placed.clear();
        for (String entry : input.getStringOr("placed", "").split(";")) {
            if (!entry.isEmpty()) {
                placed.add(BlockPos.of(Long.parseLong(entry)));
            }
        }
    }

    /** The box the lasers are drawn in. Forge reads it from here; the other loaders ignore it. */
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(getBlockPos()).expandTowards(eastSpan(), 0, southSpan()).inflate(0.2);
    }
}
