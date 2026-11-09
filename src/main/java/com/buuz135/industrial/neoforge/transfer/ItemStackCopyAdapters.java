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
package com.buuz135.industrial.neoforge.transfer;

import com.hrznstudio.titanium.api.transfer.IEnergyStorage;
import com.hrznstudio.titanium.api.transfer.IFluidStorage;
import com.hrznstudio.titanium.fluid.TitaniumFluidStack;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.function.Function;

/**
 * NeoForge item capabilities for storages that are bound to an {@link ItemStack}: each operation runs on a copy of the
 * accessed stack and the copy is committed through the {@link ItemAccess}, so simulation and transactions work.
 */
public final class ItemStackCopyAdapters {

    private ItemStackCopyAdapters() {
    }

    private static ItemStack copyOf(ItemAccess access) {
        return access.getResource().toStack(1);
    }

    private static boolean commit(ItemAccess access, ItemStack modified, TransactionContext transaction) {
        return access.exchange(ItemResource.of(modified), 1, transaction) == 1;
    }

    public record Energy(ItemAccess access, Function<ItemStack, ? extends IEnergyStorage> factory) implements EnergyHandler {

        @Override
        public long getAmountAsLong() {
            IEnergyStorage storage = factory.apply(copyOf(access));
            return storage instanceof com.buuz135.industrial.item.infinity.InfinityEnergyStorage<?> infinity ? infinity.getLongEnergyStored() : storage.getEnergyStored();
        }

        @Override
        public long getCapacityAsLong() {
            IEnergyStorage storage = factory.apply(copyOf(access));
            return storage instanceof com.buuz135.industrial.item.infinity.InfinityEnergyStorage<?> infinity ? infinity.getLongCapacity() : storage.getMaxEnergyStored();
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

    public record Fluid(ItemAccess access, Function<ItemStack, ? extends IFluidStorage> factory) implements ResourceHandler<FluidResource> {

        @Override
        public int size() {
            return factory.apply(copyOf(access)).getTanks();
        }

        @Override
        public FluidResource getResource(int index) {
            return NeoForgeStorages.toResource(factory.apply(copyOf(access)).getFluidInTank(index));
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
            return factory.apply(copyOf(access)).isFluidValid(index, NeoForgeStorages.toStack(resource, 1));
        }

        @Override
        public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
            if (resource.isEmpty() || amount <= 0) return 0;
            ItemStack copy = copyOf(access);
            int filled = factory.apply(copy).fill(NeoForgeStorages.toStack(resource, amount), false);
            return filled > 0 && commit(access, copy, transaction) ? filled : 0;
        }

        @Override
        public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
            if (resource.isEmpty() || amount <= 0) return 0;
            ItemStack copy = copyOf(access);
            TitaniumFluidStack drained = factory.apply(copy).drain(NeoForgeStorages.toStack(resource, amount), false);
            return !drained.isEmpty() && commit(access, copy, transaction) ? drained.getAmount() : 0;
        }
    }
}
