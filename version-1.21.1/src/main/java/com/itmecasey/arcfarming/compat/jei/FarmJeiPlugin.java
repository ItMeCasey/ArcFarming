package com.itmecasey.arcfarming.compat.jei;

import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.compat.ViewerData;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** JEI: the Bio-Reactor's processes and item info. Only JEI loads this class. */
@JeiPlugin
public class FarmJeiPlugin implements IModPlugin {
    private static final RecipeType<ViewerData.Page> TYPE = RecipeType.create(ViewerData.CATEGORY.getNamespace(), ViewerData.CATEGORY.getPath(), ViewerData.Page.class);

    private static mezz.jei.api.runtime.IJeiRuntime runtime;

    @Override
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime available) {
        runtime = available;
    }

    /** Opens the Bio-Reactor category, for the dev client's screenshots. */
    public static void show() {
        runtime.getGuiRuntime().getRecipesGui().showTypes(List.of(TYPE));
    }

    @Override
    public ResourceLocation getPluginUid() {
        return com.itmecasey.arcfarming.Ids.of("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(TYPE, ViewerData.pages());
        for (String name : ViewerData.infoItems()) {
            registration.addItemStackInfo(new ItemStack(ModContent.items().get(name)), ViewerData.info(name));
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ViewerData.station()), TYPE);
    }

    private static final class Category implements IRecipeCategory<ViewerData.Page> {
        private final IDrawable icon;

        Category(IGuiHelper gui) {
            this.icon = gui.createDrawableItemLike(ViewerData.station());
        }

        @Override
        public RecipeType<ViewerData.Page> getRecipeType() {
            return TYPE;
        }

        @Override
        public Component getTitle() {
            return ViewerData.title();
        }

        @Override
        public int getWidth() {
            return ViewerData.WIDTH;
        }

        @Override
        public int getHeight() {
            return ViewerData.HEIGHT;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, ViewerData.Page page, IFocusGroup focuses) {
            for (int i = 0; i < page.inputs().size(); i++) {
                builder.addInputSlot((i == 0 ? ViewerData.FIRST_X : ViewerData.SECOND_X) + 1, ViewerData.SLOT_Y + 1)
                        .setStandardSlotBackground().addItemStacks(page.inputs().get(i));
            }
            builder.addOutputSlot(ViewerData.OUTPUT_X + 1, ViewerData.SLOT_Y + 1).setStandardSlotBackground().addItemStack(page.output());
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, ViewerData.Page page, IFocusGroup focuses) {
            builder.addRecipeArrowWidget().setPosition(58, ViewerData.SLOT_Y + 1);
            builder.addText(page.text(), ViewerData.WIDTH - ViewerData.FIRST_X, 10).setPosition(ViewerData.FIRST_X, ViewerData.TEXT_Y);
        }

        @Override
        public ResourceLocation getRegistryName(ViewerData.Page page) {
            return page.id();
        }
    }
}
