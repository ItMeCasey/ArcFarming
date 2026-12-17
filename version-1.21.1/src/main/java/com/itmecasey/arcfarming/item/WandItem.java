package com.itmecasey.arcfarming.item;

import com.itmecasey.arcfarming.Kind;
import com.itmecasey.arcfarming.block.FencePostBlock;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.arcfarming.logic.Logic;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sneak-click a machine to inspect it. Sneak-clicking a Harvester and then a Planter links them; sneak-clicking a Separator
 * and then any block sets where its babies go.
 */
public class WandItem extends Item {
    /** The machine each player sneak-clicked last. */
    private static final Map<UUID, BlockPos> SELECTED = new ConcurrentHashMap<>();

    public WandItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null) {
            return InteractionResult.PASS;
        }
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        ServerPlayer player = (ServerPlayer) context.getPlayer();
        BlockPos pos = context.getClickedPos();
        BlockPos selected = SELECTED.get(player.getUUID());
        MachineBlockEntity before = selected != null && level.getBlockEntity(selected) instanceof MachineBlockEntity b ? b : null;
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            if (before != null && before.kind == Kind.HARVESTER && machine.kind == Kind.PLANTER) {
                before.link = pos.immutable();
                before.sync();
                SELECTED.remove(player.getUUID());
                say(player, Component.translatable("message.arcfarming.linked"));
            } else {
                SELECTED.put(player.getUUID(), pos.immutable());
                say(player, describe(level, machine));
            }
            Logic.sound(level, pos, "wand");
            return InteractionResult.SUCCESS;
        }
        BlockState clicked = level.getBlockState(pos);
        if (clicked.getBlock() instanceof FencePostBlock && player.isSecondaryUseActive() && context.getClickedFace().getAxis().isHorizontal()) {
            FencePostBlock.toggle(level, pos, clicked, context.getClickedFace(), player);
            return InteractionResult.SUCCESS;
        }
        if (before != null && before.kind == Kind.SEPARATOR) {
            before.dropPoint = pos.immutable();
            before.sync();
            SELECTED.remove(player.getUUID());
            say(player, Component.translatable("message.arcfarming.drop_point", pos.getX(), pos.getY(), pos.getZ()));
            Logic.sound(level, pos, "wand");
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    private static void say(ServerPlayer player, Component line) {
        player.displayClientMessage(line, true);
    }

    private static Component describe(ServerLevel level, MachineBlockEntity m) {
        var line = Component.empty().append(m.getDisplayName());
        line.append(Component.literal("  " + m.energy() + " / " + m.kind.capacity + " FE"));
        if (m.kind.area != com.itmecasey.arcfarming.Rules.Area.NONE) {
            line.append(Component.literal("  " + m.size() + "x" + m.size()));
        }
        if (m.tank() != null) {
            line.append(Component.literal("  " + m.tank().getStack(0).amount() + " / " + m.kind.tank + " mB"));
        }
        if (m.kind == Kind.RANCHER || m.kind == Kind.BREEDER || m.kind == Kind.SEPARATOR) {
            int count = level.getEntitiesOfClass(Animal.class, m.area(1, 3), Animal::isAlive).size();
            line.append(Component.translatable("message.arcfarming.animals", count));
        }
        if (m.kind == Kind.HARVESTER || m.kind == Kind.PLANTER) {
            int crops = 0, mature = 0, r = m.size() / 2;
            for (BlockPos at : BlockPos.betweenClosed(m.getBlockPos().offset(-r, -1, -r), m.getBlockPos().offset(r, 2, r))) {
                BlockState state = level.getBlockState(at);
                if (state.getBlock() instanceof CropBlock crop) {
                    crops++;
                    mature += crop.isMaxAge(state) ? 1 : 0;
                }
            }
            line.append(Component.translatable("message.arcfarming.crops", mature, crops));
        }
        return line;
    }
}
