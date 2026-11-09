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

package com.buuz135.industrial.utils;

import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.material.Fluid;

public class FluidUtils {
    // TODO
    // should item colors from ItemStackUtils also be cached?
    // invalidate cache on resource reload
    public static ConcurrentHashMap<Identifier, Integer> colorCache = new ConcurrentHashMap<>();

    /**
     * 26.1: fluid textures/tints live in client fluid models (RegisterFluidModelsEvent), not IClientFluidTypeExtensions.
     */
    public static FluidModel getFluidModel(Fluid fluid) {
        return Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.defaultFluidState());
    }

    public static TextureAtlasSprite getStillSprite(Fluid fluid) {
        return getFluidModel(fluid).stillMaterial().sprite();
    }

    public static TextureAtlasSprite getFlowingSprite(Fluid fluid) {
        return getFluidModel(fluid).flowingMaterial().sprite();
    }

    public static int getTint(FluidStack stack) {
        FluidModel model = getFluidModel(stack.getFluid());
        return model.fluidTintSource() == null ? -1 : model.fluidTintSource().colorAsStack(stack);
    }

    public static int getTint(Fluid fluid) {
        FluidModel model = getFluidModel(fluid);
        return model.fluidTintSource() == null ? -1 : model.fluidTintSource().color(fluid.defaultFluidState());
    }

    public static int getFluidColor(FluidStack stack) {
        TextureAtlasSprite sprite = getStillSprite(stack.getFluid());
        int textureColor = colorCache.computeIfAbsent(sprite.contents().name(), id -> ColorUtils.getColorFrom(sprite));
        return ARGB.multiply(textureColor, getTint(stack));
    }

    public static int getFluidColor(Fluid fluid) {
        TextureAtlasSprite sprite = getStillSprite(fluid);
        int textureColor = colorCache.computeIfAbsent(sprite.contents().name(), id -> ColorUtils.getColorFrom(sprite));
        return ARGB.multiply(textureColor, getTint(fluid));
    }
}