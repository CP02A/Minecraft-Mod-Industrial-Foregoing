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
package com.buuz135.industrial.recipe;

import com.buuz135.industrial.utils.IFIngredients;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import java.util.List;

/**
 * Small helpers for the 1.21.2+/26.1 recipe API (recipe keys, tag ingredients, ingredient display stacks).
 */
public final class IFRecipeHelper {

    private IFRecipeHelper() {
    }

    public static ResourceKey<Recipe<?>> key(Identifier id) {
        return ResourceKey.create(Registries.RECIPE, id);
    }

    public static SizedIngredient sized(TagKey<Item> tag, int count) {
        return new SizedIngredient(IFIngredients.of(tag), count);
    }

    public static FluidIngredient fluidTag(TagKey<Fluid> tag) {
        return FluidIngredient.of(BuiltInRegistries.FLUID.get(tag).orElseGet(() -> HolderSet.emptyNamed(BuiltInRegistries.FLUID, tag)));
    }

    public static SizedFluidIngredient sizedFluid(FluidStack stack) {
        return new SizedFluidIngredient(FluidIngredient.of(stack.getFluid()), stack.getAmount());
    }

    /**
     * Replacement for the removed {@code Ingredient#getItems()}: one stack (count 1) per matching item.
     */
    public static List<ItemStack> stacks(Ingredient ingredient) {
        return ingredient.items().map(ItemStack::new).toList();
    }

    public static List<ItemStack> stacks(SizedIngredient ingredient) {
        return ingredient.ingredient().items().map(holder -> new ItemStack(holder, ingredient.count())).toList();
    }

    /**
     * Replacement for the removed {@code SizedFluidIngredient#getFluids()}.
     */
    public static List<FluidStack> fluids(SizedFluidIngredient ingredient) {
        return ingredient.ingredient().fluids().stream().map(holder -> new FluidStack(holder, ingredient.amount())).toList();
    }
}
