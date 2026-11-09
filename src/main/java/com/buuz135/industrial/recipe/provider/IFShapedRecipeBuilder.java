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
import net.minecraft.advancements.criterion.InventoryChangeTrigger;
import net.minecraft.advancements.criterion.ItemPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.RegisteredCondition;

import java.util.ArrayList;
import java.util.List;

/**
 * Same API as Titanium's TitaniumShapedRecipeBuilder, but tags are resolved through the data generator's item
 * lookup ({@link IFIngredients#itemLookup()}). Titanium 26.1.2's builder resolves them against BuiltInRegistries,
 * which has no tags bound during datagen ("Missing tag" crash).
 */
public class IFShapedRecipeBuilder {
    private final ShapedRecipeBuilder delegate;
    private final List<ICondition> conditions = new ArrayList<>();
    private Identifier resourceLocation;
    private boolean criterion;

    public IFShapedRecipeBuilder(RecipeCategory category, ItemLike result, int count) {
        this.delegate = ShapedRecipeBuilder.shaped(IFIngredients.itemLookup(), category, result, count);
        this.resourceLocation = BuiltInRegistries.ITEM.getKey(result.asItem());
        condition(new RegisteredCondition<>(ResourceKey.create(Registries.ITEM, resourceLocation)));
    }

    public static IFShapedRecipeBuilder shapedRecipe(ItemLike result) {
        return shapedRecipe(result, 1);
    }

    public static IFShapedRecipeBuilder shapedRecipe(ItemLike result, int count) {
        return new IFShapedRecipeBuilder(RecipeCategory.MISC, result, count);
    }

    public IFShapedRecipeBuilder pattern(String row) {
        delegate.pattern(row);
        return this;
    }

    public IFShapedRecipeBuilder define(Character symbol, ItemLike item) {
        return define(symbol, Ingredient.of(item));
    }

    public IFShapedRecipeBuilder define(Character symbol, TagKey<Item> tag) {
        if (!criterion) {
            criterion = true;
            delegate.unlockedBy("has_item", InventoryChangeTrigger.TriggerInstance.hasItems(ItemPredicate.Builder.item().of(IFIngredients.itemLookup(), tag).build()));
        }
        delegate.define(symbol, tag);
        return this;
    }

    public IFShapedRecipeBuilder define(Character symbol, Ingredient ingredient) {
        if (!criterion) {
            criterion = true;
            ingredient.items().findFirst().ifPresent(item ->
                    delegate.unlockedBy("has_item", InventoryChangeTrigger.TriggerInstance.hasItems(item.value())));
        }
        delegate.define(symbol, ingredient);
        return this;
    }

    public IFShapedRecipeBuilder setName(Identifier resourceLocation) {
        this.resourceLocation = resourceLocation;
        return this;
    }

    public IFShapedRecipeBuilder condition(ICondition condition) {
        conditions.add(condition);
        return this;
    }

    public void save(RecipeOutput output) {
        delegate.save(output.withConditions(conditions.toArray(ICondition[]::new)), ResourceKey.create(Registries.RECIPE, resourceLocation));
    }
}
