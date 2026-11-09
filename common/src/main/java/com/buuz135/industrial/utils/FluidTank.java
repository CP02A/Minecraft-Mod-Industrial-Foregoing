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

import com.hrznstudio.titanium.api.transfer.IFluidStorage;
import com.hrznstudio.titanium.api.transfer.IFluidTank;
import com.hrznstudio.titanium.fluid.TitaniumFluidStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.function.Predicate;

/**
 * Simple single fluid tank, replacing NeoForge's removed {@code FluidTank}.
 */
public class FluidTank implements IFluidTank, IFluidStorage {

    private final int capacity;
    private final Predicate<TitaniumFluidStack> validator;
    private TitaniumFluidStack fluid = TitaniumFluidStack.EMPTY;

    public FluidTank(int capacity) {
        this(capacity, stack -> true);
    }

    public FluidTank(int capacity, Predicate<TitaniumFluidStack> validator) {
        this.capacity = capacity;
        this.validator = validator;
    }

    @Override
    public TitaniumFluidStack getFluid() {
        return fluid;
    }

    @Override
    public void setFluid(TitaniumFluidStack stack) {
        this.fluid = stack;
    }

    @Override
    public int getCapacity() {
        return capacity;
    }

    public boolean isFluidValid(TitaniumFluidStack stack) {
        return validator.test(stack);
    }

    @Override
    public boolean canFill(TitaniumFluidStack stack) {
        return isFluidValid(stack);
    }

    @Override
    public boolean canDrain(TitaniumFluidStack stack) {
        return true;
    }

    @Override
    public void onContentsChanged() {
    }

    @Override
    public int getFluidAmount() {
        return fluid.getAmount();
    }

    @Override
    public int fill(TitaniumFluidStack resource, boolean simulate) {
        return IFluidTank.super.fill(resource, simulate);
    }

    @Override
    public TitaniumFluidStack drain(int maxDrain, boolean simulate) {
        return IFluidTank.super.drain(maxDrain, simulate);
    }

    @Override
    public TitaniumFluidStack drain(TitaniumFluidStack resource, boolean simulate) {
        return IFluidTank.super.drain(resource, simulate);
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public IFluidTank getTank(int tank) {
        return this;
    }

    public boolean isEmpty() {
        return fluid.isEmpty();
    }

    public void serialize(ValueOutput output) {
        output.store("Fluid", TitaniumFluidStack.OPTIONAL_CODEC, fluid);
    }

    public void deserialize(ValueInput input) {
        this.fluid = input.read("Fluid", TitaniumFluidStack.OPTIONAL_CODEC).orElse(TitaniumFluidStack.EMPTY);
    }
}
