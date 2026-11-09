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

import com.hrznstudio.titanium.component.IComponentHarness;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import com.hrznstudio.titanium.component.fluid.SidedFluidTankComponent;
import com.hrznstudio.titanium.component.sideness.IFacingComponent;
import net.minecraft.world.item.DyeColor;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

import java.util.function.Predicate;

/**
 * Titanium's 26.1 tanks are transfer-API handlers and no longer inherit {@code FluidTank#setValidator}.
 * This restores the validator, and re-declares the fluent setters so builder chains keep this type.
 */
public class IFSidedFluidTankComponent<T extends IComponentHarness> extends SidedFluidTankComponent<T> {

    private Predicate<FluidStack> validator = stack -> true;

    public IFSidedFluidTankComponent(String name, int amount, int posX, int posY, int pos) {
        super(name, amount, posX, posY, pos);
    }

    public IFSidedFluidTankComponent<T> setValidator(Predicate<FluidStack> validator) {
        this.validator = validator;
        return this;
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        return super.isValid(index, resource) && (resource.isEmpty() || validator.test(resource.toStack(1)));
    }

    @Override
    public IFSidedFluidTankComponent<T> disableFacingAddon() {
        super.disableFacingAddon();
        return this;
    }

    @Override
    public IFSidedFluidTankComponent<T> setColor(int color) {
        super.setColor(color);
        return this;
    }

    @Override
    public IFSidedFluidTankComponent<T> setColor(DyeColor color) {
        super.setColor(color);
        return this;
    }

    @Override
    public IFSidedFluidTankComponent<T> setFacingHandlerPos(int x, int y) {
        super.setFacingHandlerPos(x, y);
        return this;
    }

    @Override
    public IFSidedFluidTankComponent<T> setValidFaceModes(IFacingComponent.FaceMode... modes) {
        super.setValidFaceModes(modes);
        return this;
    }

    @Override
    public IFSidedFluidTankComponent<T> setComponentHarness(T harness) {
        super.setComponentHarness(harness);
        return this;
    }

    @Override
    public IFSidedFluidTankComponent<T> setTankType(FluidTankComponent.Type type) {
        super.setTankType(type);
        return this;
    }

    @Override
    public IFSidedFluidTankComponent<T> setTankAction(FluidTankComponent.Action action) {
        super.setTankAction(action);
        return this;
    }

    @Override
    public IFSidedFluidTankComponent<T> setOnContentChange(Runnable onContentChange) {
        super.setOnContentChange(onContentChange);
        return this;
    }
}
