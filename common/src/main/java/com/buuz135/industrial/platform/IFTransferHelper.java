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
package com.buuz135.industrial.platform;

import com.hrznstudio.titanium.api.transfer.IEnergyStorage;
import com.hrznstudio.titanium.api.transfer.IFluidStorage;
import com.hrznstudio.titanium.api.transfer.IItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * Looks up the item, fluid and energy storages that other blocks, entities and items expose through the transfer
 * system of the platform, as Titanium storages. Fluid amounts are in millibuckets.
 */
public interface IFTransferHelper {

    @Nullable
    IItemStorage itemBlock(Level level, BlockPos pos, @Nullable Direction side);

    @Nullable
    IFluidStorage fluidBlock(Level level, BlockPos pos, @Nullable Direction side);

    @Nullable
    IEnergyStorage energyBlock(Level level, BlockPos pos, @Nullable Direction side);

    @Nullable
    IItemStorage itemEntityAutomation(Entity entity, @Nullable Direction side);

    @Nullable
    IFluidStorage fluidEntity(Entity entity, @Nullable Direction side);

    /**
     * Fluid storage of an item. Changes made through the returned storage are written into the given stack, which
     * should be a single item.
     */
    @Nullable
    IFluidStorage fluidItem(ItemStack stack);

    /**
     * Energy storage of an item. Changes are written into the given stack.
     */
    @Nullable
    IEnergyStorage energyItem(ItemStack stack);

    /**
     * Item storage of an item (for example a backpack). Changes are written into the given stack.
     */
    @Nullable
    IItemStorage itemItem(ItemStack stack);

    /**
     * Makes the platform drop its cached storages of the block entity, after the exposed storages changed.
     */
    void invalidate(net.minecraft.world.level.block.entity.BlockEntity blockEntity);
}
