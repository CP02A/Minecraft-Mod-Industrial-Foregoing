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

import com.hrznstudio.titanium.api.transfer.IFluidStorage;
import com.hrznstudio.titanium.api.transfer.IFluidTank;
import com.hrznstudio.titanium.api.transfer.IItemSlot;
import com.hrznstudio.titanium.api.transfer.IItemStorage;
import com.hrznstudio.titanium.fabric.transfer.FabricFluidStorage;
import com.hrznstudio.titanium.fluid.TitaniumFluidStack;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * Views of Fabric transfer storages as Titanium storages. Each operation runs in its own transaction, nested in the
 * transaction that is currently open on the thread if there is one. Fluid amounts are converted between droplets and
 * millibuckets, amounts below a millibucket are ignored.
 */
public final class FabricStorages {

    private FabricStorages() {
    }

    public static Transaction open() {
        return Transaction.isOpen() ? Transaction.openNested(Transaction.getCurrentUnsafe()) : Transaction.openOuter();
    }

    public static IItemStorage items(Storage<ItemVariant> storage) {
        return new ItemView(storage);
    }

    public static IFluidStorage fluids(Storage<FluidVariant> storage) {
        return new FluidView(storage);
    }

    private static <T> List<StorageView<T>> views(Storage<T> storage) {
        if (storage instanceof SlottedStorage<T> slotted) {
            return new ArrayList<>(slotted.getSlots());
        }
        List<StorageView<T>> views = new ArrayList<>();
        for (StorageView<T> view : storage) {
            views.add(view);
        }
        return views;
    }

    private static <T> StorageView<T> view(Storage<T> storage, int index) {
        if (storage instanceof SlottedStorage<T> slotted) {
            return index >= 0 && index < slotted.getSlotCount() ? slotted.getSlot(index) : null;
        }
        List<StorageView<T>> views = views(storage);
        return index >= 0 && index < views.size() ? views.get(index) : null;
    }

    private static ItemStack toStack(StorageView<ItemVariant> view) {
        if (view == null || view.isResourceBlank() || view.getAmount() <= 0) return ItemStack.EMPTY;
        return view.getResource().toStack((int) Math.min(view.getAmount(), Integer.MAX_VALUE));
    }

    private static TitaniumFluidStack toFluidStack(StorageView<FluidVariant> view) {
        if (view == null || view.isResourceBlank()) return TitaniumFluidStack.EMPTY;
        return FabricFluidStorage.toTitanium(view.getResource(), FabricFluidStorage.toMillibuckets(view.getAmount()));
    }

    private record ItemView(Storage<ItemVariant> storage) implements IItemStorage {

        @Override
        public int getSlots() {
            return storage instanceof SlottedStorage<ItemVariant> slotted ? slotted.getSlotCount() : views(storage).size();
        }

        @Override
        public IItemSlot getSlot(int slot) {
            return new IItemSlot() {
                @Override
                public ItemStack getStack() {
                    return getStackInSlot(slot);
                }

                @Override
                public void setStack(ItemStack stack) {
                    StorageView<ItemVariant> view = view(storage, slot);
                    if (view == null) return;
                    try (Transaction tx = open()) {
                        if (!view.isResourceBlank()) view.extract(view.getResource(), view.getAmount(), tx);
                        if (!stack.isEmpty() && view instanceof SingleSlotStorage<ItemVariant> single) {
                            single.insert(ItemVariant.of(stack), stack.getCount(), tx);
                        }
                        tx.commit();
                    }
                }

                @Override
                public int getCapacity(ItemStack stack) {
                    return getSlotLimit(slot);
                }

                @Override
                public boolean canInsert(ItemStack stack) {
                    return isItemValid(slot, stack);
                }

                @Override
                public boolean canExtract(ItemStack stack) {
                    return true;
                }

                @Override
                public void onContentsChanged() {
                }
            };
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return toStack(view(storage, slot));
        }

        @Override
        public int getSlotLimit(int slot) {
            StorageView<ItemVariant> view = view(storage, slot);
            return view == null ? 0 : (int) Math.min(view.getCapacity(), Integer.MAX_VALUE);
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            if (stack.isEmpty() || !(view(storage, slot) instanceof SingleSlotStorage<ItemVariant> single)) return false;
            try (Transaction tx = open()) {
                return single.insert(ItemVariant.of(stack), 1, tx) > 0;
            }
        }

        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) return ItemStack.EMPTY;
            if (!(view(storage, slot) instanceof SingleSlotStorage<ItemVariant> single)) return stack;
            try (Transaction tx = open()) {
                long inserted = single.insert(ItemVariant.of(stack), stack.getCount(), tx);
                if (!simulate) tx.commit();
                return inserted >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - (int) inserted);
            }
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            StorageView<ItemVariant> view = view(storage, slot);
            if (view == null || view.isResourceBlank() || amount <= 0) return ItemStack.EMPTY;
            ItemVariant resource = view.getResource();
            try (Transaction tx = open()) {
                long extracted = view.extract(resource, amount, tx);
                if (!simulate) tx.commit();
                return extracted <= 0 ? ItemStack.EMPTY : resource.toStack((int) extracted);
            }
        }

        @Override
        public ItemStack insertItem(@Nonnull ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) return ItemStack.EMPTY;
            try (Transaction tx = open()) {
                long inserted = StorageUtil.tryInsertStacking(storage, ItemVariant.of(stack), stack.getCount(), tx);
                if (!simulate) tx.commit();
                return inserted >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - (int) inserted);
            }
        }
    }

    private record FluidView(Storage<FluidVariant> storage) implements IFluidStorage {

        @Override
        public int getTanks() {
            return storage instanceof SlottedStorage<FluidVariant> slotted ? slotted.getSlotCount() : views(storage).size();
        }

        @Override
        public IFluidTank getTank(int tank) {
            return new IFluidTank() {
                @Override
                public TitaniumFluidStack getFluid() {
                    return getFluidInTank(tank);
                }

                @Override
                public void setFluid(TitaniumFluidStack stack) {
                    StorageView<FluidVariant> view = view(storage, tank);
                    if (view == null) return;
                    try (Transaction tx = open()) {
                        if (!view.isResourceBlank()) view.extract(view.getResource(), view.getAmount(), tx);
                        if (!stack.isEmpty() && view instanceof SingleSlotStorage<FluidVariant> single) {
                            single.insert(FabricFluidStorage.toVariant(stack), FabricFluidStorage.toDroplets(stack.getAmount()), tx);
                        }
                        tx.commit();
                    }
                }

                @Override
                public int getCapacity() {
                    return getTankCapacity(tank);
                }

                @Override
                public boolean canFill(TitaniumFluidStack stack) {
                    return isFluidValid(tank, stack);
                }

                @Override
                public boolean canDrain(TitaniumFluidStack stack) {
                    return true;
                }

                @Override
                public void onContentsChanged() {
                }

                @Override
                public int fill(TitaniumFluidStack resource, boolean simulate) {
                    if (resource.isEmpty() || !(view(storage, tank) instanceof SingleSlotStorage<FluidVariant> single)) return 0;
                    try (Transaction tx = open()) {
                        long filled = single.insert(FabricFluidStorage.toVariant(resource), FabricFluidStorage.toDroplets(resource.getAmount()), tx);
                        if (!simulate) tx.commit();
                        return FabricFluidStorage.toMillibuckets(filled);
                    }
                }

                @Override
                public TitaniumFluidStack drain(int maxDrain, boolean simulate) {
                    StorageView<FluidVariant> view = view(storage, tank);
                    if (view == null || view.isResourceBlank() || maxDrain <= 0) return TitaniumFluidStack.EMPTY;
                    FluidVariant resource = view.getResource();
                    try (Transaction tx = open()) {
                        long drained = view.extract(resource, FabricFluidStorage.toDroplets(maxDrain), tx);
                        if (!simulate) tx.commit();
                        return FabricFluidStorage.toTitanium(resource, FabricFluidStorage.toMillibuckets(drained));
                    }
                }
            };
        }

        @Override
        public TitaniumFluidStack getFluidInTank(int tank) {
            return toFluidStack(view(storage, tank));
        }

        @Override
        public int getTankCapacity(int tank) {
            StorageView<FluidVariant> view = view(storage, tank);
            return view == null ? 0 : FabricFluidStorage.toMillibuckets(view.getCapacity());
        }

        @Override
        public boolean isFluidValid(int tank, TitaniumFluidStack stack) {
            if (stack.isEmpty() || !(view(storage, tank) instanceof SingleSlotStorage<FluidVariant> single)) return false;
            try (Transaction tx = open()) {
                return single.insert(FabricFluidStorage.toVariant(stack), FabricFluidStorage.toDroplets(1), tx) > 0;
            }
        }

        @Override
        public int fill(TitaniumFluidStack resource, boolean simulate) {
            if (resource.isEmpty()) return 0;
            try (Transaction tx = open()) {
                long filled = storage.insert(FabricFluidStorage.toVariant(resource), FabricFluidStorage.toDroplets(resource.getAmount()), tx);
                if (!simulate) tx.commit();
                return FabricFluidStorage.toMillibuckets(filled);
            }
        }

        @Override
        public TitaniumFluidStack drain(TitaniumFluidStack resource, boolean simulate) {
            if (resource.isEmpty()) return TitaniumFluidStack.EMPTY;
            FluidVariant variant = FabricFluidStorage.toVariant(resource);
            try (Transaction tx = open()) {
                long drained = storage.extract(variant, FabricFluidStorage.toDroplets(resource.getAmount()), tx);
                if (!simulate) tx.commit();
                return FabricFluidStorage.toTitanium(variant, FabricFluidStorage.toMillibuckets(drained));
            }
        }

        @Override
        public TitaniumFluidStack drain(int maxDrain, boolean simulate) {
            if (maxDrain <= 0) return TitaniumFluidStack.EMPTY;
            try (Transaction tx = open()) {
                ResourceAmount<FluidVariant> drained = StorageUtil.extractAny(storage, FabricFluidStorage.toDroplets(maxDrain), tx);
                if (drained == null || drained.amount() <= 0) return TitaniumFluidStack.EMPTY;
                if (!simulate) tx.commit();
                return FabricFluidStorage.toTitanium(drained.resource(), FabricFluidStorage.toMillibuckets(drained.amount()));
            }
        }
    }
}
