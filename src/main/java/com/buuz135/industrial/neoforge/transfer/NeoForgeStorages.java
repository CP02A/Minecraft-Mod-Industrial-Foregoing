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
import com.hrznstudio.titanium.api.transfer.IFluidTank;
import com.hrznstudio.titanium.api.transfer.IItemSlot;
import com.hrznstudio.titanium.api.transfer.IItemStorage;
import com.hrznstudio.titanium.fluid.TitaniumFluidStack;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.ResourceStack;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import javax.annotation.Nonnull;

/**
 * Views of NeoForge transfer handlers as Titanium storages. Each operation runs in its own transaction, nested in the
 * transaction that is currently open on the thread if there is one.
 */
public final class NeoForgeStorages {

    private NeoForgeStorages() {
    }

    @SuppressWarnings("deprecation")
    static Transaction open() {
        return Transaction.open(Transaction.getCurrentOpenedTransaction());
    }

    public static FluidResource toResource(TitaniumFluidStack stack) {
        return stack.isEmpty() ? FluidResource.EMPTY : FluidResource.of(stack.getFluidHolder(), stack.getComponentsPatch());
    }

    public static TitaniumFluidStack toStack(FluidResource resource, int amount) {
        return resource.isEmpty() || amount <= 0 ? TitaniumFluidStack.EMPTY : new TitaniumFluidStack(resource.typeHolder(), amount, resource.getComponentsPatch());
    }

    public static IItemStorage items(ResourceHandler<ItemResource> handler) {
        return new ItemView(handler);
    }

    public static IFluidStorage fluids(ResourceHandler<FluidResource> handler) {
        return new FluidView(handler);
    }

    public static IEnergyStorage energy(EnergyHandler handler) {
        return new EnergyView(handler);
    }

    private record ItemView(ResourceHandler<ItemResource> handler) implements IItemStorage {

        @Override
        public int getSlots() {
            return handler.size();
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
                    try (Transaction tx = open()) {
                        ItemResource current = handler.getResource(slot);
                        if (!current.isEmpty()) handler.extract(slot, current, handler.getAmountAsInt(slot), tx);
                        if (!stack.isEmpty()) handler.insert(slot, ItemResource.of(stack), stack.getCount(), tx);
                        tx.commit();
                    }
                }

                @Override
                public int getCapacity(ItemStack stack) {
                    return handler.getCapacityAsInt(slot, stack.isEmpty() ? ItemResource.EMPTY : ItemResource.of(stack));
                }

                @Override
                public boolean canInsert(ItemStack stack) {
                    return !stack.isEmpty() && handler.isValid(slot, ItemResource.of(stack));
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
            ItemResource resource = handler.getResource(slot);
            return resource.isEmpty() ? ItemStack.EMPTY : resource.toStack(handler.getAmountAsInt(slot));
        }

        @Override
        public int getSlotLimit(int slot) {
            return handler.getCapacityAsInt(slot, ItemResource.EMPTY);
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            return !stack.isEmpty() && handler.isValid(slot, ItemResource.of(stack));
        }

        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) return ItemStack.EMPTY;
            try (Transaction tx = open()) {
                int inserted = handler.insert(slot, ItemResource.of(stack), stack.getCount(), tx);
                if (!simulate) tx.commit();
                return inserted >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
            }
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemResource resource = handler.getResource(slot);
            if (resource.isEmpty() || amount <= 0) return ItemStack.EMPTY;
            try (Transaction tx = open()) {
                int extracted = handler.extract(slot, resource, amount, tx);
                if (!simulate) tx.commit();
                return extracted <= 0 ? ItemStack.EMPTY : resource.toStack(extracted);
            }
        }

        @Override
        public ItemStack insertItem(@Nonnull ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) return ItemStack.EMPTY;
            try (Transaction tx = open()) {
                int inserted = ResourceHandlerUtil.insertStacking(handler, ItemResource.of(stack), stack.getCount(), tx);
                if (!simulate) tx.commit();
                return inserted >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
            }
        }
    }

    private record FluidView(ResourceHandler<FluidResource> handler) implements IFluidStorage {

        @Override
        public int getTanks() {
            return handler.size();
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
                    try (Transaction tx = open()) {
                        FluidResource current = handler.getResource(tank);
                        if (!current.isEmpty()) handler.extract(tank, current, handler.getAmountAsInt(tank), tx);
                        if (!stack.isEmpty()) handler.insert(tank, toResource(stack), stack.getAmount(), tx);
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
                    if (resource.isEmpty()) return 0;
                    try (Transaction tx = open()) {
                        int filled = handler.insert(tank, toResource(resource), resource.getAmount(), tx);
                        if (!simulate) tx.commit();
                        return filled;
                    }
                }

                @Override
                public TitaniumFluidStack drain(int maxDrain, boolean simulate) {
                    FluidResource current = handler.getResource(tank);
                    if (current.isEmpty() || maxDrain <= 0) return TitaniumFluidStack.EMPTY;
                    try (Transaction tx = open()) {
                        int drained = handler.extract(tank, current, maxDrain, tx);
                        if (!simulate) tx.commit();
                        return toStack(current, drained);
                    }
                }
            };
        }

        @Override
        public TitaniumFluidStack getFluidInTank(int tank) {
            return toStack(handler.getResource(tank), handler.getAmountAsInt(tank));
        }

        @Override
        public int getTankCapacity(int tank) {
            return handler.getCapacityAsInt(tank, handler.getResource(tank));
        }

        @Override
        public boolean isFluidValid(int tank, TitaniumFluidStack stack) {
            return !stack.isEmpty() && handler.isValid(tank, toResource(stack));
        }

        @Override
        public int fill(TitaniumFluidStack resource, boolean simulate) {
            if (resource.isEmpty()) return 0;
            try (Transaction tx = open()) {
                int filled = handler.insert(toResource(resource), resource.getAmount(), tx);
                if (!simulate) tx.commit();
                return filled;
            }
        }

        @Override
        public TitaniumFluidStack drain(TitaniumFluidStack resource, boolean simulate) {
            if (resource.isEmpty()) return TitaniumFluidStack.EMPTY;
            FluidResource fluid = toResource(resource);
            try (Transaction tx = open()) {
                int drained = handler.extract(fluid, resource.getAmount(), tx);
                if (!simulate) tx.commit();
                return toStack(fluid, drained);
            }
        }

        @Override
        public TitaniumFluidStack drain(int maxDrain, boolean simulate) {
            if (maxDrain <= 0) return TitaniumFluidStack.EMPTY;
            try (Transaction tx = open()) {
                ResourceStack<FluidResource> drained = ResourceHandlerUtil.extractFirst(handler, resource -> true, maxDrain, tx);
                if (drained == null || drained.isEmpty()) return TitaniumFluidStack.EMPTY;
                if (!simulate) tx.commit();
                return toStack(drained.resource(), drained.amount());
            }
        }
    }

    private record EnergyView(EnergyHandler handler) implements IEnergyStorage {

        @Override
        public int getEnergyStored() {
            return handler.getAmountAsInt();
        }

        @Override
        public int getMaxEnergyStored() {
            return handler.getCapacityAsInt();
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            if (maxReceive <= 0) return 0;
            try (Transaction tx = open()) {
                int received = handler.insert(maxReceive, tx);
                if (!simulate) tx.commit();
                return received;
            }
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            if (maxExtract <= 0) return 0;
            try (Transaction tx = open()) {
                int extracted = handler.extract(maxExtract, tx);
                if (!simulate) tx.commit();
                return extracted;
            }
        }
    }
}
