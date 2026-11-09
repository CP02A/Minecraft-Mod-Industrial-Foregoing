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

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import java.util.Optional;

/**
 * An ingredient with a count. Serialized like NeoForge's {@code SizedIngredient} nested codec:
 * {@code {"ingredient": <ingredient>, "count": <count>}} (the count is always written and defaults to 1).
 */
public record IFSizedIngredient(Ingredient ingredient, int count) {

    public static final Codec<IFSizedIngredient> NESTED_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Ingredient.CODEC.fieldOf("ingredient").forGetter(IFSizedIngredient::ingredient),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("count").xmap(count -> count.orElse(1), Optional::of).forGetter(IFSizedIngredient::count)
    ).apply(instance, IFSizedIngredient::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, IFSizedIngredient> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, IFSizedIngredient::ingredient,
            ByteBufCodecs.VAR_INT, IFSizedIngredient::count,
            IFSizedIngredient::new);

    public IFSizedIngredient {
        if (count <= 0) throw new IllegalArgumentException("Size must be positive");
    }

    public static IFSizedIngredient of(ItemLike item, int count) {
        return new IFSizedIngredient(Ingredient.of(item), count);
    }

    /**
     * @return true if the stack matches the ingredient and has at least the required count
     */
    public boolean test(ItemStack stack) {
        return ingredient.test(stack) && stack.getCount() >= count;
    }
}
