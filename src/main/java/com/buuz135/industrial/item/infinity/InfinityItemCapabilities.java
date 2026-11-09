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
package com.buuz135.industrial.item.infinity;

import com.buuz135.industrial.utils.Reference;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.function.Function;

/**
 * 26.1 item capabilities for IF's stack-backed storages (infinity tools, meat feeder, ...).
 * <p>
 * The storages read and write data components on the stack they were created for. Two kinds of capability:
 * <ul>
 *     <li>{@link #ENERGY}/{@link #FLUID}: IF-internal, Void context, return the storage bound to the real stack
 *     (used by Titanium's ItemStackHarness for GUI addons and by IF code that holds the stack).</li>
 *     <li>NeoForge's {@code Capabilities.Energy.ITEM}/{@code Capabilities.Fluid.ITEM}: adapters that apply each
 *     operation to a copy of the accessed stack and commit it with {@link ItemAccess#exchange}, so simulation and
 *     rollback follow the transaction.</li>
 * </ul>
 */
public final class InfinityItemCapabilities {

    public static final ItemCapability<InfinityEnergyStorage, Void> ENERGY =
            ItemCapability.createVoid(Identifier.fromNamespaceAndPath(Reference.MOD_ID, "stack_energy"), InfinityEnergyStorage.class);
    public static final ItemCapability<IFluidHandler, Void> FLUID =
            ItemCapability.createVoid(Identifier.fromNamespaceAndPath(Reference.MOD_ID, "stack_fluid"), IFluidHandler.class);

    private InfinityItemCapabilities() {
    }

    private static ItemStack copyOf(ItemAccess access) {
        return access.getResource().toStack(1);
    }

    private static boolean commit(ItemAccess access, ItemStack modified, TransactionContext transaction) {
        return access.exchange(ItemResource.of(modified), 1, transaction) == 1;
    }

    public record EnergyAdapter(ItemAccess access, Function<ItemStack, InfinityEnergyStorage> factory) implements EnergyHandler {

        @Override
        public long getAmountAsLong() {
            return factory.apply(copyOf(access)).getLongEnergyStored();
        }

        @Override
        public long getCapacityAsLong() {
            return factory.apply(copyOf(access)).getLongCapacity();
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            ItemStack copy = copyOf(access);
            int received = factory.apply(copy).receiveEnergy(amount, false);
            return received > 0 && commit(access, copy, transaction) ? received : 0;
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            ItemStack copy = copyOf(access);
            int extracted = factory.apply(copy).extractEnergy(amount, false);
            return extracted > 0 && commit(access, copy, transaction) ? extracted : 0;
        }
    }

    public record FluidAdapter(ItemAccess access, Function<ItemStack, IFluidHandler> factory) implements ResourceHandler<FluidResource> {

        @Override
        public int size() {
            return factory.apply(copyOf(access)).getTanks();
        }

        @Override
        public FluidResource getResource(int index) {
            return FluidResource.of(factory.apply(copyOf(access)).getFluidInTank(index));
        }

        @Override
        public long getAmountAsLong(int index) {
            return factory.apply(copyOf(access)).getFluidInTank(index).getAmount();
        }

        @Override
        public long getCapacityAsLong(int index, FluidResource resource) {
            return factory.apply(copyOf(access)).getTankCapacity(index);
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
            return factory.apply(copyOf(access)).isFluidValid(index, resource.toStack(1));
        }

        @Override
        public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
            if (resource.isEmpty() || amount <= 0) return 0;
            ItemStack copy = copyOf(access);
            int filled = factory.apply(copy).fill(resource.toStack(amount), IFluidHandler.FluidAction.EXECUTE);
            return filled > 0 && commit(access, copy, transaction) ? filled : 0;
        }

        @Override
        public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
            if (resource.isEmpty() || amount <= 0) return 0;
            ItemStack copy = copyOf(access);
            FluidStack drained = factory.apply(copy).drain(resource.toStack(amount), IFluidHandler.FluidAction.EXECUTE);
            return !drained.isEmpty() && commit(access, copy, transaction) ? drained.getAmount() : 0;
        }
    }
}
