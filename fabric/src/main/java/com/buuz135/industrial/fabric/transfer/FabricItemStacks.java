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
package com.buuz135.industrial.fabric.transfer;

import com.buuz135.industrial.item.infinity.InfinityEnergyStorage;
import com.hrznstudio.titanium.api.transfer.IEnergyStorage;
import com.hrznstudio.titanium.api.transfer.IFluidStorage;
import com.hrznstudio.titanium.fabric.transfer.FabricFluidStorage;
import com.hrznstudio.titanium.fluid.TitaniumFluidStack;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;

/**
 * Item stack helpers for the Fabric transfer API.
 */
public final class FabricItemStacks {

    private FabricItemStacks() {
    }

    /**
     * @return a context whose changes are written into the given stack, as long as the item stays the same
     */
    public static ContainerItemContext inPlace(ItemStack stack) {
        return ContainerItemContext.ofSingleSlot(new InPlaceSlot(stack));
    }

    /**
     * Replaces the count and the components of the target with those of the source, which must be the same item.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void copyInto(ItemStack target, ItemStack source) {
        DataComponentPatch.SplitResult current = target.getComponentsPatch().split();
        List<DataComponentType> types = new ArrayList<>(current.added().keySet());
        types.addAll(current.removed());
        for (DataComponentType type : types) {
            target.set(type, target.getPrototype().get(type));
        }
        target.applyComponents(source.getComponentsPatch());
        target.setCount(source.getCount());
    }

    private static class InPlaceSlot extends SingleStackStorage {

        private final ItemStack stack;
        private final Item item;

        private InPlaceSlot(ItemStack stack) {
            this.stack = stack;
            this.item = stack.getItem();
        }

        @Override
        protected ItemStack getStack() {
            return stack;
        }

        @Override
        protected void setStack(ItemStack newStack) {
            if (newStack.isEmpty()) {
                stack.setCount(0);
            } else if (newStack.is(item)) {
                copyInto(stack, newStack);
            }
        }

        @Override
        protected boolean canInsert(ItemVariant variant) {
            // The stack can't change its item in place
            return variant.isOf(item);
        }
    }

    /**
     * Exposes an energy storage that works on an item stack through a context: each operation runs on a copy of the
     * stack, and the copy is exchanged into the context.
     */
    public record ContextEnergy(ContainerItemContext context, Function<ItemStack, ? extends IEnergyStorage> factory) implements IEnergyStorage {

        private IEnergyStorage read() {
            IEnergyStorage storage = factory.apply(context.getItemVariant().toStack());
            return storage == null ? EMPTY_ENERGY : storage;
        }

        @Override
        public int getEnergyStored() {
            return read() instanceof InfinityEnergyStorage<?> infinity ? (int) Math.min(infinity.getLongEnergyStored(), Integer.MAX_VALUE) : read().getEnergyStored();
        }

        @Override
        public int getMaxEnergyStored() {
            return read() instanceof InfinityEnergyStorage<?> infinity ? (int) Math.min(infinity.getLongCapacity(), Integer.MAX_VALUE) : read().getMaxEnergyStored();
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            ItemStack copy = context.getItemVariant().toStack();
            IEnergyStorage storage = factory.apply(copy);
            if (storage == null) return 0;
            int received = storage.receiveEnergy(maxReceive, false);
            return received > 0 && (simulate || exchange(context, copy)) ? received : 0;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            ItemStack copy = context.getItemVariant().toStack();
            IEnergyStorage storage = factory.apply(copy);
            if (storage == null) return 0;
            int extracted = storage.extractEnergy(maxExtract, false);
            return extracted > 0 && (simulate || exchange(context, copy)) ? extracted : 0;
        }

        private static boolean exchange(ContainerItemContext context, ItemStack modified) {
            try (Transaction tx = FabricStorages.open()) {
                if (context.exchange(ItemVariant.of(modified), 1, tx) == 1) {
                    tx.commit();
                    return true;
                }
            }
            return false;
        }
    }

    private static final IEnergyStorage EMPTY_ENERGY = new IEnergyStorage() {
        @Override
        public int getEnergyStored() {
            return 0;
        }

        @Override
        public int getMaxEnergyStored() {
            return 0;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return 0;
        }
    };

    /**
     * Exposes the Titanium fluid storage of an item stack through a context: each operation runs on a copy of the
     * stack, and the copy is exchanged into the context within the transaction.
     */
    public static class ContextFluid implements SlottedStorage<FluidVariant> {

        private final ContainerItemContext context;
        private final Function<ItemStack, ? extends IFluidStorage> factory;

        public ContextFluid(ContainerItemContext context, Function<ItemStack, ? extends IFluidStorage> factory) {
            this.context = context;
            this.factory = factory;
        }

        private IFluidStorage read() {
            return factory.apply(context.getItemVariant().toStack());
        }

        @Override
        public int getSlotCount() {
            IFluidStorage storage = read();
            return storage == null ? 0 : storage.getTanks();
        }

        @Override
        public SingleSlotStorage<FluidVariant> getSlot(int slot) {
            return new Tank(slot);
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            ItemStack copy = context.getItemVariant().toStack();
            IFluidStorage storage = factory.apply(copy);
            if (storage == null) return 0;
            int filled = storage.fill(FabricFluidStorage.toTitanium(resource, FabricFluidStorage.toMillibuckets(maxAmount)), false);
            return filled > 0 && context.exchange(ItemVariant.of(copy), 1, transaction) == 1 ? FabricFluidStorage.toDroplets(filled) : 0;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            ItemStack copy = context.getItemVariant().toStack();
            IFluidStorage storage = factory.apply(copy);
            if (storage == null) return 0;
            TitaniumFluidStack drained = storage.drain(FabricFluidStorage.toTitanium(resource, FabricFluidStorage.toMillibuckets(maxAmount)), false);
            return !drained.isEmpty() && context.exchange(ItemVariant.of(copy), 1, transaction) == 1 ? FabricFluidStorage.toDroplets(drained.getAmount()) : 0;
        }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {
            List<StorageView<FluidVariant>> views = new ArrayList<>();
            for (int i = 0; i < getSlotCount(); i++) {
                views.add(new Tank(i));
            }
            return views.iterator();
        }

        private class Tank implements SingleSlotStorage<FluidVariant> {

            private final int tank;

            private Tank(int tank) {
                this.tank = tank;
            }

            private TitaniumFluidStack fluid() {
                IFluidStorage storage = read();
                return storage == null || tank >= storage.getTanks() ? TitaniumFluidStack.EMPTY : storage.getFluidInTank(tank);
            }

            @Override
            public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
                StoragePreconditions.notBlankNotNegative(resource, maxAmount);
                ItemStack copy = context.getItemVariant().toStack();
                IFluidStorage storage = factory.apply(copy);
                if (storage == null || tank >= storage.getTanks()) return 0;
                int filled = storage.getTank(tank).fill(FabricFluidStorage.toTitanium(resource, FabricFluidStorage.toMillibuckets(maxAmount)), false);
                return filled > 0 && context.exchange(ItemVariant.of(copy), 1, transaction) == 1 ? FabricFluidStorage.toDroplets(filled) : 0;
            }

            @Override
            public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
                StoragePreconditions.notBlankNotNegative(resource, maxAmount);
                ItemStack copy = context.getItemVariant().toStack();
                IFluidStorage storage = factory.apply(copy);
                if (storage == null || tank >= storage.getTanks()) return 0;
                TitaniumFluidStack drained = storage.getTank(tank).drain(FabricFluidStorage.toTitanium(resource, FabricFluidStorage.toMillibuckets(maxAmount)), false);
                return !drained.isEmpty() && context.exchange(ItemVariant.of(copy), 1, transaction) == 1 ? FabricFluidStorage.toDroplets(drained.getAmount()) : 0;
            }

            @Override
            public boolean isResourceBlank() {
                return fluid().isEmpty();
            }

            @Override
            public FluidVariant getResource() {
                return FabricFluidStorage.toVariant(fluid());
            }

            @Override
            public long getAmount() {
                return FabricFluidStorage.toDroplets(fluid().getAmount());
            }

            @Override
            public long getCapacity() {
                IFluidStorage storage = read();
                return storage == null || tank >= storage.getTanks() ? 0 : FabricFluidStorage.toDroplets(storage.getTankCapacity(tank));
            }
        }
    }
}
