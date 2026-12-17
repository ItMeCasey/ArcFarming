package com.itmecasey.arcfarming.item;

import com.itmecasey.arcfarming.client.BookScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.level.Level;

/**
 * The guide book. On 1.20.1 a book's text is NBT on each stack rather than a default of the item, and vanilla only opens its
 * own written book, so the stack gets its pages here and the client opens it itself.
 */
public class GuideBookItem extends WrittenBookItem {
    public GuideBookItem(Properties properties) {
        super(properties);
    }

    /** Writes the text into a stack that does not have it yet, such as a freshly crafted one. */
    public static ItemStack fill(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains("pages")) {
            ListTag pages = new ListTag();
            for (int i = 1; i <= 14; i++) {
                pages.add(StringTag.valueOf(Component.Serializer.toJson(Component.translatable("book.arcfarming.page." + i))));
            }
            tag.put("pages", pages);
            tag.putString("title", "Arc Farming");
            tag.putString("author", "ItMeCasey");
            tag.putInt("generation", 0);
            tag.putBoolean("resolved", true);
        }
        return stack;
    }

    @Override
    public ItemStack getDefaultInstance() {
        return fill(new ItemStack(this));
    }

    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        fill(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        fill(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = fill(player.getItemInHand(hand));
        if (level.isClientSide()) {
            BookScreen.open(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
