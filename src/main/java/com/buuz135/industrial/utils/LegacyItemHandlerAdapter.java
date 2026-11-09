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

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Exposes a legacy, non-transactional {@link IItemHandler} as a 26.1 {@code ResourceHandler<ItemResource>}.
 * <p>
 * Each insert/extract is simulated against the legacy handler immediately and the real operation is replayed when
 * the outermost transaction commits (reverted transactions simply drop it). Limitation: simulated results inside one
 * transaction don't see each other's pending effects.
 */
public class LegacyItemHandlerAdapter implements ResourceHandler<ItemResource> {

    private final IItemHandler handler;
    private final Journal journal = new Journal();

    public LegacyItemHandlerAdapter(IItemHandler handler) {
        this.handler = handler;
    }

    @Override
    public int size() {
        return handler.getSlots();
    }

    @Override
    public ItemResource getResource(int index) {
        return ItemResource.of(handler.getStackInSlot(index));
    }

    @Override
    public long getAmountAsLong(int index) {
        return handler.getStackInSlot(index).getCount();
    }

    @Override
    public long getCapacityAsLong(int index, ItemResource resource) {
        return resource.isEmpty() ? handler.getSlotLimit(index) : Math.min(handler.getSlotLimit(index), resource.toStack().getMaxStackSize());
    }

    @Override
    public boolean isValid(int index, ItemResource resource) {
        return !resource.isEmpty() && handler.isItemValid(index, resource.toStack());
    }

    @Override
    public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
        if (resource.isEmpty() || amount <= 0) return 0;
        ItemStack stack = resource.toStack(amount);
        int inserted = amount - handler.insertItem(index, stack, true).getCount();
        if (inserted > 0) {
            journal.updateSnapshots(transaction);
            journal.pending.add(() -> handler.insertItem(index, resource.toStack(inserted), false));
        }
        return inserted;
    }

    @Override
    public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
        if (resource.isEmpty() || amount <= 0 || !resource.matches(handler.getStackInSlot(index))) return 0;
        int extracted = handler.extractItem(index, amount, true).getCount();
        if (extracted > 0) {
            journal.updateSnapshots(transaction);
            journal.pending.add(() -> handler.extractItem(index, extracted, false));
        }
        return extracted;
    }

    private static final class Journal extends SnapshotJournal<Integer> {
        private final List<Runnable> pending = new ArrayList<>();

        @Override
        protected Integer createSnapshot() {
            return pending.size();
        }

        @Override
        protected void revertToSnapshot(Integer size) {
            while (pending.size() > size) pending.removeLast();
        }

        @Override
        protected void onRootCommit(Integer originalState) {
            List<Runnable> toRun = new ArrayList<>(pending);
            pending.clear();
            toRun.forEach(Runnable::run);
        }
    }
}
