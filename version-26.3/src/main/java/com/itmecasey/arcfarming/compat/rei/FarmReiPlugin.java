package com.itmecasey.arcfarming.compat.rei;

import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.compat.ViewerData;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.forge.REIPluginClient;
import me.shedaniel.rei.plugin.common.displays.DefaultInformationDisplay;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/** REI: the Bio-Reactor's processes and item info. Only REI loads this class. */
@REIPluginClient
public class FarmReiPlugin implements REIClientPlugin {
    private static final CategoryIdentifier<PageDisplay> ID = CategoryIdentifier.of(ViewerData.CATEGORY);

    /** Opens the Bio-Reactor category, for the dev client's screenshots. */
    public static void show() {
        me.shedaniel.rei.api.client.view.ViewSearchBuilder.builder().addCategory(ID).open();
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new Category());
        registry.configure(ID, config -> config.addWorkstations(EntryStacks.of(ViewerData.station())));
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        for (ViewerData.Page page : ViewerData.pages()) {
            registry.add(new PageDisplay(page));
        }
        for (String name : ViewerData.infoItems()) {
            var item = ModContent.items().get(name);
            registry.add(DefaultInformationDisplay.createFromEntry(EntryStacks.of(item), new ItemStack(item).getHoverName())
                    .line(ViewerData.info(name)));
        }
    }

    static final class PageDisplay extends BasicDisplay {
        /** These displays never travel, so the serializer only exists because REI asks every display for one. */
        private static final DisplaySerializer<PageDisplay> SERIALIZER = DisplaySerializer.of(
                MapCodec.unit(() -> {
                    throw new UnsupportedOperationException("Arc Farming REI displays are client-side only");
                }),
                StreamCodec.of((buf, display) -> {
                    throw new UnsupportedOperationException("Arc Farming REI displays are client-side only");
                }, buf -> {
                    throw new UnsupportedOperationException("Arc Farming REI displays are client-side only");
                }),
                false);

        private final Component text;

        PageDisplay(ViewerData.Page page) {
            super(page.inputs().stream().map(EntryIngredients::ofItemStacks).toList(),
                    List.of(EntryIngredients.of(page.output())), Optional.of(page.id()));
            text = page.text();
        }

        @Override
        public CategoryIdentifier<?> getCategoryIdentifier() {
            return ID;
        }

        @Override
        public DisplaySerializer<? extends PageDisplay> getSerializer() {
            return SERIALIZER;
        }
    }

    private static final class Category implements DisplayCategory<PageDisplay> {
        @Override
        public CategoryIdentifier<? extends PageDisplay> getCategoryIdentifier() {
            return ID;
        }

        @Override
        public Component getTitle() {
            return ViewerData.title();
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(ViewerData.station());
        }

        @Override
        public int getDisplayHeight() {
            return ViewerData.HEIGHT + 8;
        }

        @Override
        public int getDisplayWidth(PageDisplay display) {
            return ViewerData.WIDTH + 8;
        }

        @Override
        public List<Widget> setupDisplay(PageDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int ox = bounds.x + 4;
            int oy = bounds.y + 4;
            List<EntryIngredient> inputs = display.getInputEntries();
            for (int i = 0; i < inputs.size(); i++) {
                widgets.add(Widgets.createSlot(new Point(ox + (i == 0 ? ViewerData.FIRST_X : ViewerData.SECOND_X) + 1, oy + ViewerData.SLOT_Y + 1))
                        .entries(inputs.get(i)).markInput());
            }
            widgets.add(Widgets.createArrow(new Point(ox + 58, oy + ViewerData.SLOT_Y + 1)));
            widgets.add(Widgets.createSlot(new Point(ox + ViewerData.OUTPUT_X + 1, oy + ViewerData.SLOT_Y + 1))
                    .entries(display.getOutputEntries().get(0)).markOutput());
            widgets.add(Widgets.createLabel(new Point(ox + ViewerData.WIDTH / 2, oy + ViewerData.TEXT_Y), display.text));
            return widgets;
        }
    }
}
