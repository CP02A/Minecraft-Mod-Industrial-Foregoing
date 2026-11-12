/*
 * This file is part of Industrial Foregoing.
 *
 * Copyright 2021, Buuz135
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in the
 * Software without restriction, including without limitation the rights to use, copy,
 * modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
 * and to permit persons to whom the Software is furnished to do so, subject to the
 * following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies
 * or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
 * INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
 * PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE
 * FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE,
 * ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package com.buuz135.industrial.plugin.jei.category;

import com.buuz135.industrial.utils.IFIngredients;
import com.buuz135.industrial.plugin.jei.IndustrialRecipeTypes;
import com.buuz135.industrial.utils.Reference;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import com.hrznstudio.titanium.fluid.TitaniumFluidStack;

import javax.annotation.Nullable;

public class BioReactorRecipeCategory implements IRecipeCategory<BioReactorRecipeCategory.ReactorRecipeWrapper> {

    private IGuiHelper guiHelper;
    private IDrawable tankOverlay;
    private Component title;

    public BioReactorRecipeCategory(IGuiHelper guiHelper, String title) {
        this.guiHelper = guiHelper;
        tankOverlay = guiHelper.createDrawable(Identifier.fromNamespaceAndPath(Reference.MOD_ID, "textures/gui/jei.png"), 1, 207, 12, 48);
        this.title = Component.translatable(title);
    }

    @Override
    public RecipeType<ReactorRecipeWrapper> getRecipeType() {
        return IndustrialRecipeTypes.BIOREACTOR;
    }

    @Override
    public Component getTitle() {
        return title;
    }


    // JEI 29 removed IRecipeCategory#getBackground: the background is cached here, sized via getWidth/getHeight and drawn in draw()
    private IDrawable cachedBackground;

    public IDrawable getBackground() {
        if (cachedBackground == null) cachedBackground = createBackground();
        return cachedBackground;
    }

    private IDrawable createBackground() {
        return guiHelper.createDrawable(Identifier.fromNamespaceAndPath(Reference.MOD_ID, "textures/gui/jei.png"), 0, 27, 70, 50);
    }

    @Override
    public int getWidth() {
        return getBackground().getWidth();
    }

    @Override
    public int getHeight() {
        return getBackground().getHeight();
    }

    @Nullable
    @Override
    public IDrawable getIcon() {
        return null;
    }

    @Override
    public void draw(BioReactorRecipeCategory.ReactorRecipeWrapper recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        getBackground().draw(guiGraphics);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ReactorRecipeWrapper recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 1, 17).addIngredients(IFIngredients.of(recipe.stack));
        com.buuz135.industrial.plugin.jei.JEIFluids.add(builder.addSlot(RecipeIngredientRole.OUTPUT, 57, 1).setFluidRenderer(com.buuz135.industrial.plugin.jei.JEIFluids.amount(1000), false, 12, 48).setOverlay(tankOverlay, 0, 0), recipe.getFluid());
    }

    public static class ReactorRecipeWrapper {

        private TagKey<Item> stack;
        private TitaniumFluidStack fluid;

        public ReactorRecipeWrapper(TagKey<Item> stack, TitaniumFluidStack fluid) {
            this.stack = stack;
            this.fluid = fluid;
        }


        public TagKey<Item> getStack() {
            return stack;
        }

        public TitaniumFluidStack getFluid() {
            return fluid;
        }
    }

}
