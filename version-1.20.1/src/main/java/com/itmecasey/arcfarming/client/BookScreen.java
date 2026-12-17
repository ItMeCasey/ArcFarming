package com.itmecasey.arcfarming.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.world.item.ItemStack;

/** Opens vanilla's book screen on the guide book: 1.20.1 only does that by itself for its own written book. Client only. */
public final class BookScreen {
    private BookScreen() {
    }

    public static void open(ItemStack stack) {
        Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.WrittenBookAccess(stack)));
    }
}
