package com.itmecasey.arcfarming.compat;

import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.logic.Reactor;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** The Bio-Reactor's processes and the items' info texts, shared by every recipe viewer. */
public final class ViewerData {
    public static final ResourceLocation CATEGORY = ResourceLocation.fromNamespaceAndPath(com.itmecasey.arcfarming.ModInfo.ID, "bio_reactor"); // not ModContent.id: JEI loads this before blocks may be built
    public static final int WIDTH = 116;
    public static final int HEIGHT = 40;
    public static final int FIRST_X = 6;
    public static final int SECOND_X = 28;
    public static final int OUTPUT_X = 92;
    public static final int SLOT_Y = 4;
    public static final int TEXT_Y = 28;

    /** One process: what goes in (one list per slot), what comes out, and the amount written under it. */
    public record Page(ResourceLocation id, List<List<ItemStack>> inputs, ItemStack output, Component text) {
    }

    private ViewerData() {
    }

    public static Component title() {
        return station().getName();
    }

    public static Block station() {
        return ModContent.blocks().get("bio_reactor");
    }

    public static List<Page> pages() {
        List<ItemStack> organic = BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(Reactor::organic).toList();
        ItemStack empty = new ItemStack(ModContent.EMPTY_CANISTER);
        ItemStack full = new ItemStack(ModContent.CANISTER);
        return List.of(
                new Page(com.itmecasey.arcfarming.Ids.of("bio_reactor/power"), List.of(organic), new ItemStack(station()), fe(Reactor.FE_PER_ITEM)),
                new Page(com.itmecasey.arcfarming.Ids.of("bio_reactor/fuel"), List.of(organic, List.of(empty)), full,
                        Component.translatable("gui.arcfarming.reactor.items", 1000 / Reactor.MB_PER_ITEM)),
                new Page(com.itmecasey.arcfarming.Ids.of("bio_reactor/canister"), List.of(List.of(full)), empty, fe(Reactor.FE_PER_CANISTER)));
    }

    private static Component fe(int amount) {
        return Component.translatable("gui.arcfarming.reactor.fe", String.format(Locale.US, "%,d", amount));
    }

    public static Component info(String item) {
        return Component.translatable("info.arcfarming." + item);
    }

    /** Every item with an info text: all but the drone, which only exists to be drawn. */
    public static List<String> infoItems() {
        return ModContent.items().keySet().stream().filter(name -> !name.equals("harvester_drone")).toList();
    }
}
