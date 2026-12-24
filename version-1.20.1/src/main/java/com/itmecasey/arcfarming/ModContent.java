package com.itmecasey.arcfarming;

import com.itmecasey.arcdriller.item.UpgradeChipItem;
import com.itmecasey.arcfarming.block.BarrierBlock;
import com.itmecasey.arcfarming.block.FencePostBlock;
import com.itmecasey.arcfarming.block.FencePostBlockEntity;
import com.itmecasey.arcfarming.block.MachineBlock;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.arcfarming.item.WandItem;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import com.itmecasey.arcfarming.item.GuideBookItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Every block, item and block entity type the mod adds. */
public final class ModContent {
    public static final String MODID = ModInfo.ID;
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, SoundEvent> SOUNDS = new LinkedHashMap<>();
    public static final Map<Kind, MachineBlock> MACHINES = new EnumMap<>(Kind.class);

    public static final BlockEntityType<MachineBlockEntity> MACHINE_ENTITY;
    public static final FencePostBlock FENCE;
    public static final BlockEntityType<FencePostBlockEntity> FENCE_ENTITY;
    public static final BarrierBlock BARRIER;
    public static final WandItem WAND;
    public static final Item EMPTY_CANISTER;
    public static final Item CANISTER;
    public static final Item PELLET;
    public static final Item DRONE;
    public static final Item BOOK;

    static {
        for (String name : Names.SOUNDS) {
            SOUNDS.put(name, SoundEvent.createVariableRangeEvent(id(name)));
        }
        for (Kind kind : Kind.values()) {
            MachineBlock block = new MachineBlock(props(kind.id), kind);
            MACHINES.put(kind, block);
            addBlock(kind.id, block);
        }
        MACHINE_ENTITY = com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations.blockEntityType(MachineBlockEntity::new, MACHINES.values().toArray(Block[]::new));
        FENCE = new FencePostBlock(props("fence_emitter"));
        addBlock("fence_emitter", FENCE);
        FENCE_ENTITY = com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations.blockEntityType(FencePostBlockEntity::new, FENCE);
        BARRIER = new BarrierBlock(BlockBehaviour.Properties.of()
                .strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().replaceable().pushReaction(PushReaction.DESTROY)
                .sound(SoundType.GLASS).lightLevel(state -> 6).dynamicShape());
        BLOCKS.put("arc_barrier", BARRIER);
        WAND = new WandItem(itemProps("livestock_wand").stacksTo(1));
        ITEMS.put("livestock_wand", WAND);
        EMPTY_CANISTER = item("empty_bio_fuel_canister");
        CANISTER = item("bio_fuel_canister");
        PELLET = item("fertilizer_pellet");
        chip("replant");
        chip("magnet");
        BOOK = new GuideBookItem(itemProps("guide_book").stacksTo(1));
        ITEMS.put("guide_book", BOOK);
        DRONE = item("harvester_drone");
    }

    private ModContent() {
    }

    private static BlockBehaviour.Properties props(String name) {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion();
    }

    private static void addBlock(String name, Block block) {
        BLOCKS.put(name, block);
        ITEMS.put(name, new BlockItem(block, itemProps(name)));
    }

    private static Item item(String name) {
        Item item = new Item(itemProps(name));
        ITEMS.put(name, item);
        return item;
    }

    private static void chip(String augment) {
        String name = augment + "_upgrade";
        ITEMS.put(name, new UpgradeChipItem(itemProps(name).stacksTo(1), augment));
    }

    private static Item.Properties itemProps(String name) {
        return new Item.Properties();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.tryBuild(MODID, path);
    }

    public static Map<String, Item> items() {
        return ITEMS;
    }

    public static Map<String, Block> blocks() {
        return BLOCKS;
    }

    public static Map<String, SoundEvent> sounds() {
        return SOUNDS;
    }
}
