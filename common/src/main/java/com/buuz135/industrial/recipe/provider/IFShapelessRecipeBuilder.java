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
 * FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR
 * OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER
 * DEALINGS IN THE SOFTWARE.
 */
package com.buuz135.industrial.recipe.provider;

import com.buuz135.industrial.utils.IFIngredients;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

/**
 * Same API as Titanium's TitaniumShapelessRecipeBuilder, resolving tags via the datagen item lookup
 * (see {@link IFShapedRecipeBuilder}).
 */
public class IFShapelessRecipeBuilder {
    private final ShapelessRecipeBuilder delegate;
    private boolean criterion;

    public IFShapelessRecipeBuilder(RecipeCategory category, ItemLike result, int count) {
        this.delegate = ShapelessRecipeBuilder.shapeless(IFIngredients.itemLookup(), category, result, count);
    }

    public static IFShapelessRecipeBuilder shapelessRecipe(ItemLike result) {
        return shapelessRecipe(result, 1);
    }

    public static IFShapelessRecipeBuilder shapelessRecipe(ItemLike result, int count) {
        return new IFShapelessRecipeBuilder(RecipeCategory.MISC, result, count);
    }

    public IFShapelessRecipeBuilder requires(ItemLike item) {
        return requires(Ingredient.of(item), 1);
    }

    public IFShapelessRecipeBuilder requires(Ingredient ingredient, int quantity) {
        if (!criterion) {
            criterion = true;
            ingredient.items().findFirst().ifPresent(item ->
                    delegate.unlockedBy("has_item", InventoryChangeTrigger.TriggerInstance.hasItems(item.value())));
        }
        delegate.requires(ingredient, quantity);
        return this;
    }

    public IFShapelessRecipeBuilder requires(TagKey<Item> tag) {
        if (!criterion) {
            criterion = true;
            delegate.unlockedBy("has_item", InventoryChangeTrigger.TriggerInstance.hasItems(ItemPredicate.Builder.item().of(IFIngredients.itemLookup(), tag).build()));
        }
        delegate.requires(tag);
        return this;
    }

    public void save(RecipeOutput output) {
        delegate.save(output);
    }
}
