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
package com.buuz135.industrial.plugin.jei;

import com.hrznstudio.titanium.fluid.TitaniumFluidStack;
import mezz.jei.api.gui.builder.IIngredientAcceptor;

import java.util.Collection;

/**
 * Adds Titanium fluid stacks to JEI slots through JEI's loader independent fluid methods. JEI uses the fluid unit of
 * the platform (droplets on Fabric), Titanium stacks are in millibuckets.
 */
public final class JEIFluids {

    private static long unitsPerMillibucket = 1;

    private JEIFluids() {
    }

    /**
     * @param bucketVolume the bucket volume of the platform, from JEI's platform fluid helper
     */
    public static void init(long bucketVolume) {
        unitsPerMillibucket = Math.max(1, bucketVolume / TitaniumFluidStack.BUCKET_VOLUME);
    }

    /**
     * @return the amount in JEI's fluid unit
     */
    public static long amount(int millibuckets) {
        return millibuckets * unitsPerMillibucket;
    }

    public static <T extends IIngredientAcceptor<T>> T add(T acceptor, TitaniumFluidStack stack) {
        if (stack.isEmpty()) return acceptor;
        return acceptor.add(stack.getFluid(), amount(stack.getAmount()), stack.getComponentsPatch());
    }

    public static <T extends IIngredientAcceptor<T>> T addAll(T acceptor, Collection<TitaniumFluidStack> stacks) {
        for (TitaniumFluidStack stack : stacks) {
            add(acceptor, stack);
        }
        return acceptor;
    }
}
