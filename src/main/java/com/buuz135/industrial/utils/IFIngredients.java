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
package com.buuz135.industrial.utils;

import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import java.util.Arrays;

/**
 * Replacements for the {@code Ingredient.of(ItemStack...)} and {@code Ingredient.of(TagKey)} factories
 * removed in 1.21.2+. Ingredients are now item/holder-set based and carry no stack components.
 */
public final class IFIngredients {

    private IFIngredients() {
    }

    private static net.minecraft.core.HolderGetter<Item> datagenItemLookup;

    /** Set by the recipe data provider so tags resolve through the datagen lookup (BuiltInRegistries has no tags then). */
    public static void setItemLookup(@javax.annotation.Nullable net.minecraft.core.HolderGetter<Item> lookup) {
        datagenItemLookup = lookup;
    }

    public static net.minecraft.core.HolderGetter<Item> itemLookup() {
        return datagenItemLookup != null ? datagenItemLookup : BuiltInRegistries.ITEM;
    }

    public static Ingredient of(TagKey<Item> tag) {
        if (datagenItemLookup != null) return Ingredient.of(datagenItemLookup.getOrThrow(tag));
        return Ingredient.of(BuiltInRegistries.ITEM.get(tag).orElseGet(() -> HolderSet.emptyNamed(BuiltInRegistries.ITEM, tag)));
    }

    /**
     * 26.1 ingredients cannot be empty and are item based. A single stack carrying non-default components (e.g. an
     * enchanted book or potion) becomes a component-matching ingredient; empty stacks are ignored.
     */
    public static Ingredient of(ItemStack... stacks) {
        var nonEmpty = Arrays.stream(stacks).filter(stack -> !stack.isEmpty()).toList();
        if (nonEmpty.isEmpty()) throw new IllegalArgumentException("Ingredient needs at least one non-empty stack");
        if (nonEmpty.size() == 1 && !nonEmpty.getFirst().getComponentsPatch().isEmpty()) {
            return net.neoforged.neoforge.common.crafting.DataComponentIngredient.of(false, nonEmpty.getFirst());
        }
        return Ingredient.of(nonEmpty.stream().map(ItemStack::getItem));
    }

    public static Ingredient of(ItemLike... items) {
        return Ingredient.of(items);
    }

    /**
     * Replacement for the removed {@code Ingredient#getItems()}: one stack per matching item.
     */
    public static ItemStack[] getItems(Ingredient ingredient) {
        return ingredient.items().map(ItemStack::new).toArray(ItemStack[]::new);
    }

    /** Replacement for {@code SizedIngredient#getItems()}: stacks carry the sized count. */
    public static ItemStack[] getItems(net.neoforged.neoforge.common.crafting.SizedIngredient ingredient) {
        return ingredient.ingredient().items().map(holder -> new ItemStack(holder, ingredient.count())).toArray(ItemStack[]::new);
    }

    /** Replacement for {@code SizedFluidIngredient#getFluids()}: stacks carry the sized amount. */
    public static net.neoforged.neoforge.fluids.FluidStack[] getFluids(net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient ingredient) {
        return ingredient.ingredient().fluids().stream().map(holder -> new net.neoforged.neoforge.fluids.FluidStack(holder, ingredient.amount())).toArray(net.neoforged.neoforge.fluids.FluidStack[]::new);
    }
}
