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

import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Recipe access that works on both logical sides.
 * <p>
 * Since 1.21.2 recipes are no longer synced to clients wholesale. The server sends IF's recipe types through
 * NeoForge's OnDatapackSyncEvent and the client keeps the RecipeMap from RecipesReceivedEvent, so client code
 * (GUIs, JEI) can keep looking recipes up.
 */
public final class IFRecipes {

    private static final List<Supplier<? extends RecipeType<?>>> SYNCED_TYPES = new ArrayList<>();
    private static RecipeMap clientRecipes = RecipeMap.EMPTY;

    private IFRecipes() {
    }

    public static void registerSyncedType(Supplier<? extends RecipeType<?>> type) {
        SYNCED_TYPES.add(type);
    }

    /**
     * Replacement for NeoForge's {@code RecipeType.simple}: a recipe type whose string form is its id.
     */
    public static <T extends Recipe<?>> RecipeType<T> simpleType(net.minecraft.resources.Identifier id) {
        return new RecipeType<>() {
            @Override
            public String toString() {
                return id.toString();
            }
        };
    }

    public static List<RecipeType<?>> syncedTypes() {
        return SYNCED_TYPES.stream().<RecipeType<?>>map(Supplier::get).toList();
    }

    public static void setClientRecipes(RecipeMap map) {
        clientRecipes = map;
    }

    public static <T extends Recipe<?>> List<RecipeHolder<T>> getRecipeHolders(Level level, RecipeType<T> type) {
        RecipeMap map = level != null && level.recipeAccess() instanceof RecipeManager manager ? manager.recipes : clientRecipes;
        return new ArrayList<>(map.byType((RecipeType) type));
    }

    public static <T extends Recipe<?>> List<T> getRecipes(Level level, RecipeType<T> type) {
        return getRecipeHolders(level, type).stream().map(RecipeHolder::value).toList();
    }
}
