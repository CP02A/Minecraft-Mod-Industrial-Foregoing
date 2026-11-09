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

import com.buuz135.industrial.platform.IFServices;
import com.hrznstudio.titanium.api.transfer.IEnergyStorage;
import com.hrznstudio.titanium.api.transfer.IFluidStorage;
import com.hrznstudio.titanium.api.transfer.IItemStorage;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import com.hrznstudio.titanium.fluid.TitaniumFluidStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * Short-hands for the storages of other blocks, entities and items (through {@link IFServices#TRANSFER}) and for
 * Titanium tank and energy operations.
 */
public final class TransferCompat {

    private TransferCompat() {
    }

    // ---------------------------------------------------------------- lookups

    @Nullable
    public static IFluidStorage fluidBlock(Level level, BlockPos pos, @Nullable Direction side) {
        return IFServices.TRANSFER.fluidBlock(level, pos, side);
    }

    @Nullable
    public static IItemStorage itemBlock(Level level, BlockPos pos, @Nullable Direction side) {
        return IFServices.TRANSFER.itemBlock(level, pos, side);
    }

    @Nullable
    public static IEnergyStorage energyBlock(Level level, BlockPos pos, @Nullable Direction side) {
        return IFServices.TRANSFER.energyBlock(level, pos, side);
    }

    @Nullable
    public static IFluidStorage fluidEntity(Entity entity, @Nullable Direction side) {
        return IFServices.TRANSFER.fluidEntity(entity, side);
    }

    @Nullable
    public static IItemStorage itemEntityAutomation(Entity entity, @Nullable Direction side) {
        return IFServices.TRANSFER.itemEntityAutomation(entity, side);
    }

    /**
     * Fluid storage of an item. Changes made through the returned storage are written into {@code stack}.
     */
    @Nullable
    public static IFluidStorage fluidItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return IFServices.TRANSFER.fluidItem(stack);
    }

    @Nullable
    public static IEnergyStorage energyItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return IFServices.TRANSFER.energyItem(stack);
    }

    @Nullable
    public static IItemStorage itemItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return IFServices.TRANSFER.itemItem(stack);
    }

    /**
     * @return the first fluid contained in the item, or empty
     */
    public static TitaniumFluidStack fluidContained(ItemStack stack) {
        IFluidStorage storage = fluidItem(stack.copyWithCount(1));
        if (storage == null) return TitaniumFluidStack.EMPTY;
        for (int i = 0; i < storage.getTanks(); i++) {
            TitaniumFluidStack fluid = storage.getFluidInTank(i);
            if (!fluid.isEmpty()) return fluid;
        }
        return TitaniumFluidStack.EMPTY;
    }

    // ---------------------------------------------------------------- tanks

    public static int fill(IFluidStorage handler, TitaniumFluidStack stack, boolean simulate) {
        return handler.fill(stack, simulate);
    }

    public static TitaniumFluidStack drain(IFluidStorage handler, int amount, boolean simulate) {
        return handler.drain(amount, simulate);
    }

    public static TitaniumFluidStack drain(IFluidStorage handler, TitaniumFluidStack stack, boolean simulate) {
        return handler.drain(stack, simulate);
    }

    /**
     * Fills the tank ignoring its fill/drain action.
     */
    public static int fillForced(FluidTankComponent<?> tank, TitaniumFluidStack stack, boolean simulate) {
        return tank.fillForced(stack, simulate);
    }

    public static TitaniumFluidStack drainForced(FluidTankComponent<?> tank, int amount, boolean simulate) {
        return tank.drainForced(amount, simulate);
    }

    public static TitaniumFluidStack drainForced(FluidTankComponent<?> tank, TitaniumFluidStack stack, boolean simulate) {
        return tank.drainForced(stack, simulate);
    }

    // ---------------------------------------------------------------- energy

    public static int receiveEnergy(IEnergyStorage handler, int amount, boolean simulate) {
        return handler.receiveEnergy(amount, simulate);
    }

    public static int extractEnergy(IEnergyStorage handler, int amount, boolean simulate) {
        return handler.extractEnergy(amount, simulate);
    }
}
