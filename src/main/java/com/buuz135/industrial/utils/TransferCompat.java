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

import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import javax.annotation.Nullable;

/**
 * Bridges the pre-26.1 NeoForge handler API (IFluidHandler/IItemHandler/IEnergyStorage with
 * FluidAction/simulate flags) onto the 26.1 transfer API (ResourceHandler + Transaction).
 * <p>
 * Lets the existing machine logic keep its shape while the capabilities themselves are
 * exposed and queried through the new API.
 */
public final class TransferCompat {

    private TransferCompat() {
    }

    // ---------------------------------------------------------------- capability lookups (legacy views)

    @Nullable
    public static IFluidHandler fluidBlock(Level level, BlockPos pos, @Nullable Direction side) {
        ResourceHandler<FluidResource> handler = level.getCapability(Capabilities.Fluid.BLOCK, pos, side);
        return handler == null ? null : IFluidHandler.of(handler);
    }

    @Nullable
    public static IItemHandler itemBlock(Level level, BlockPos pos, @Nullable Direction side) {
        ResourceHandler<ItemResource> handler = level.getCapability(Capabilities.Item.BLOCK, pos, side);
        return handler == null ? null : IItemHandler.of(handler);
    }

    @Nullable
    public static IEnergyStorage energyBlock(Level level, BlockPos pos, @Nullable Direction side) {
        EnergyHandler handler = level.getCapability(Capabilities.Energy.BLOCK, pos, side);
        return handler == null ? null : IEnergyStorage.of(handler);
    }

    @Nullable
    public static IFluidHandler fluidEntity(Entity entity, @Nullable Direction side) {
        ResourceHandler<FluidResource> handler = entity.getCapability(Capabilities.Fluid.ENTITY, side);
        return handler == null ? null : IFluidHandler.of(handler);
    }

    @Nullable
    public static IItemHandler itemEntityAutomation(Entity entity, @Nullable Direction side) {
        ResourceHandler<ItemResource> handler = entity.getCapability(Capabilities.Item.ENTITY_AUTOMATION, side);
        return handler == null ? null : IItemHandler.of(handler);
    }

    /**
     * Legacy view of an item's fluid capability. Changes made through the returned handler are
     * written back into {@code stack} (the stack is the container).
     */
    @Nullable
    public static IFluidHandler fluidItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        ResourceHandler<FluidResource> handler = ItemAccess.forStack(stack).getCapability(Capabilities.Fluid.ITEM);
        return handler == null ? null : IFluidHandler.of(handler);
    }

    @Nullable
    public static IEnergyStorage energyItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        EnergyHandler handler = ItemAccess.forStack(stack).getCapability(Capabilities.Energy.ITEM);
        return handler == null ? null : IEnergyStorage.of(handler);
    }

    @Nullable
    public static IItemHandler itemItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        ResourceHandler<ItemResource> handler = ItemAccess.forStack(stack).getCapability(Capabilities.Item.ITEM);
        return handler == null ? null : IItemHandler.of(handler);
    }

    // ---------------------------------------------------------------- tanks

    /** Legacy {@code IFluidHandler#fill} on any fluid resource handler. */
    public static int fill(ResourceHandler<FluidResource> handler, FluidStack stack, IFluidHandler.FluidAction action) {
        return IFluidHandler.of(handler).fill(stack, action);
    }

    /** Legacy {@code IFluidHandler#drain(int, FluidAction)} on any fluid resource handler. */
    public static FluidStack drain(ResourceHandler<FluidResource> handler, int amount, IFluidHandler.FluidAction action) {
        return IFluidHandler.of(handler).drain(amount, action);
    }

    /** Legacy {@code IFluidHandler#drain(FluidStack, FluidAction)} on any fluid resource handler. */
    public static FluidStack drain(ResourceHandler<FluidResource> handler, FluidStack stack, IFluidHandler.FluidAction action) {
        return IFluidHandler.of(handler).drain(stack, action);
    }

    /** Old Titanium {@code FluidTankComponent#fillForced}: ignores the tank's fill/drain action. */
    public static int fillForced(FluidTankComponent<?> tank, FluidStack stack, IFluidHandler.FluidAction action) {
        if (stack.isEmpty()) return 0;
        try (var tx = Transaction.openRoot()) {
            int inserted = tank.insertForced(FluidResource.of(stack), stack.getAmount(), tx);
            if (action.execute()) tx.commit();
            return inserted;
        }
    }

    /** Old Titanium {@code FluidTankComponent#drainForced(int, FluidAction)}. */
    public static FluidStack drainForced(FluidTankComponent<?> tank, int amount, IFluidHandler.FluidAction action) {
        FluidStack current = tank.getFluid();
        if (current.isEmpty() || amount <= 0) return FluidStack.EMPTY;
        FluidResource resource = FluidResource.of(current);
        try (var tx = Transaction.openRoot()) {
            int extracted = tank.extractForced(resource, amount, tx);
            if (action.execute()) tx.commit();
            return resource.toStack(extracted);
        }
    }

    /** Old Titanium {@code FluidTankComponent#drainForced(FluidStack, FluidAction)}. */
    public static FluidStack drainForced(FluidTankComponent<?> tank, FluidStack stack, IFluidHandler.FluidAction action) {
        if (stack.isEmpty() || !FluidStack.isSameFluidSameComponents(stack, tank.getFluid())) return FluidStack.EMPTY;
        return drainForced(tank, stack.getAmount(), action);
    }

    // ---------------------------------------------------------------- energy

    public static int receiveEnergy(EnergyHandler handler, int amount, boolean simulate) {
        try (var tx = Transaction.openRoot()) {
            int inserted = handler.insert(amount, tx);
            if (!simulate) tx.commit();
            return inserted;
        }
    }

    public static int extractEnergy(EnergyHandler handler, int amount, boolean simulate) {
        try (var tx = Transaction.openRoot()) {
            int extracted = handler.extract(amount, tx);
            if (!simulate) tx.commit();
            return extracted;
        }
    }
}
