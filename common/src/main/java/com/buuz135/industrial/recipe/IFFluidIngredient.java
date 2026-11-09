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

import com.hrznstudio.titanium.fluid.TitaniumFluidStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/**
 * A set of fluids with an amount, used by machine recipes. Serialized like NeoForge's simple sized fluid ingredients:
 * {@code {"ingredient": "<fluid id>" | "#<tag>" | [...], "amount": <mB>}}.
 */
public record IFFluidIngredient(HolderSet<Fluid> fluids, int amount) {

    public static final Codec<IFFluidIngredient> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryCodecs.holderSet(Registries.FLUID).fieldOf("ingredient").forGetter(IFFluidIngredient::fluids),
            ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(IFFluidIngredient::amount)
    ).apply(instance, IFFluidIngredient::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, IFFluidIngredient> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.holderSet(Registries.FLUID), IFFluidIngredient::fluids,
            ByteBufCodecs.VAR_INT, IFFluidIngredient::amount,
            IFFluidIngredient::new);

    public static IFFluidIngredient of(Fluid fluid, int amount) {
        return new IFFluidIngredient(HolderSet.direct(BuiltInRegistries.FLUID.wrapAsHolder(fluid)), amount);
    }

    public static IFFluidIngredient of(TitaniumFluidStack stack) {
        return of(stack.getFluid(), stack.getAmount());
    }

    public static IFFluidIngredient of(TagKey<Fluid> tag, int amount) {
        return new IFFluidIngredient(BuiltInRegistries.FLUID.get(tag).map(named -> (HolderSet<Fluid>) named).orElseGet(() -> HolderSet.emptyNamed(BuiltInRegistries.FLUID, tag)), amount);
    }

    /**
     * @return true if the fluid of the stack is part of the ingredient, ignoring the amount
     */
    public boolean testFluid(TitaniumFluidStack stack) {
        return !stack.isEmpty() && fluids.contains(stack.getFluidHolder());
    }

    /**
     * @return true if the stack holds a fluid of the ingredient and at least its amount
     */
    public boolean test(TitaniumFluidStack stack) {
        return testFluid(stack) && stack.getAmount() >= amount;
    }

    /**
     * @return a stack of each fluid of the ingredient with the ingredient amount
     */
    public List<TitaniumFluidStack> getFluids() {
        return fluids.stream().map(holder -> new TitaniumFluidStack(holder, amount)).toList();
    }
}
