package com.itmecasey.arcfarming.compat.bei;

import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.compat.ViewerData;
import com.itmecasey.bei.api.BeiPlugin;
import com.itmecasey.bei.api.CustomRecipe;
import com.itmecasey.bei.api.IBeiPlugin;
import com.itmecasey.bei.api.ICategoryRegistration;
import com.itmecasey.bei.api.IRecipeRegistration;
import com.itmecasey.bei.api.RecipeCategory;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** Barely Enough Items: the Bio-Reactor's processes and a text page per item. Only BEI loads this class. */
@BeiPlugin
public class FarmBeiPlugin implements IBeiPlugin {
    private RecipeCategory reactor;
    private RecipeCategory info;

    @Override
    public void registerCategories(ICategoryRegistration registration) {
        reactor = RecipeCategory.builder(ViewerData.CATEGORY)
                .title(ViewerData.title())
                .station(new ItemStack(ViewerData.station()))
                .size(ViewerData.WIDTH, ViewerData.HEIGHT)
                .input(ViewerData.FIRST_X, ViewerData.SLOT_Y)
                .input(ViewerData.SECOND_X, ViewerData.SLOT_Y)
                .output(ViewerData.OUTPUT_X, ViewerData.SLOT_Y)
                .painter((g, recipe, mouseX, mouseY) -> paintProcess(g, recipe))
                .build();
        registration.register(reactor);
        info = RecipeCategory.builder(com.itmecasey.arcfarming.Ids.of("info"))
                .title(Component.translatable("itemGroup.arcfarming"))
                .station(new ItemStack(ModContent.BOOK))
                .size(150, 80)
                .input(66, 2)
                .output(66, 58)
                .painter((g, recipe, mouseX, mouseY) -> paintInfo(g, recipe))
                .build();
        registration.register(info);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (ViewerData.Page page : ViewerData.pages()) {
            CustomRecipe.Builder builder = CustomRecipe.builder().id(page.id().toString()).data(page);
            page.inputs().forEach(builder::input);
            registration.add(reactor, builder.output(page.output()).build());
        }
        for (String name : ViewerData.infoItems()) {
            ItemStack stack = new ItemStack(ModContent.items().get(name));
            registration.add(info, CustomRecipe.builder().id("arcfarming:info/" + name).data(name)
                    .input(List.of(stack)).output(stack).build());
        }
    }

    private static void paintProcess(GuiGraphicsExtractor g, CustomRecipe recipe) {
        if (recipe.data() instanceof ViewerData.Page page) {
            g.text(Minecraft.getInstance().font, page.text(), ViewerData.FIRST_X, ViewerData.TEXT_Y, 0xFF404040, false);
        }
    }

    private static void paintInfo(GuiGraphicsExtractor g, CustomRecipe recipe) {
        if (recipe.data() instanceof String name) {
            var font = Minecraft.getInstance().font;
            int y = 22;
            for (FormattedCharSequence line : font.split(ViewerData.info(name), 146)) {
                g.text(font, line, 2, y, 0xFF404040, false);
                y += 9;
            }
        }
    }
}
