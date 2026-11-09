package com.buuz135.industrial.block.transportstorage.transporter.filter;

import com.buuz135.industrial.proxy.block.filter.IFilter;
import com.buuz135.industrial.proxy.block.filter.RegulatorFilter;
import com.hrznstudio.titanium.fluid.TitaniumFluidStack;
import com.hrznstudio.titanium.api.transfer.IFluidStorage;
import org.jetbrains.annotations.NotNull;

public class FluidFilter extends RegulatorFilter<TitaniumFluidStack, IFluidStorage> {
    public FluidFilter(int locX, int locY, int sizeX, int sizeY, int smallMultiplier, int bigMultiplier, int maxAmount, String label) {
        super(locX, locY, sizeX, sizeY, smallMultiplier, bigMultiplier, maxAmount, label);
    }

    /**
     * Used to check if provided TitaniumFluidStack matches the filter. This method ignores regulation rule.
     *
     * @param stack         TitaniumFluidStack to check
     * @param handler Capability of this filter.
     * @return True if provided TitaniumFluidStack matches, false otherwise.
     */
    @Override
    public boolean matches(TitaniumFluidStack stack, IFluidStorage handler) {
        if (isEmpty()) return !isWhitelisted();

        for (IFilter.GhostSlot slot : this.getFilterSlots()) {
            TitaniumFluidStack original = com.buuz135.industrial.utils.TransferCompat.fluidContained(slot.getStack());
            if (!original.isEmpty() && TitaniumFluidStack.isSameFluidSameComponents(original, stack)) return isWhitelisted();
        }

        return !isWhitelisted();
    }

    /**
     * Used to get the amount to extract of the provided TitaniumFluidStack.
     *
     * @param stack         TitaniumFluidStack to check.
     * @param handler Capability of this filter.
     * @return Amount to extract, complying to the regulation rule.
     */
    @Override
    public int getExtractAmount(TitaniumFluidStack stack, IFluidStorage handler) {
        if (!matches(stack, handler)) return 0;
        if (isEmpty() || !isRegulated() || !isWhitelisted()) return stack.getAmount();

        // Fluid - Minimum Left in storage (0 or above)
        return Math.max(0, getStorageAmount(stack, handler) - getFilterAmount(stack));
    }

    /**
     * Used to get the possible amount of TitaniumFluidStack to insert.
     *
     * @param stack         TitaniumFluidStack to check.
     * @param handler Capability of this filter.
     * @return Possible amount to insert, complying to the regulation rule.
     */
    @Override
    public int getInsertAmount(TitaniumFluidStack stack, IFluidStorage handler) {
        if (!matches(stack, handler)) return 0;
        if (isEmpty() || !isRegulated() || !isWhitelisted()) return stack.getAmount();

        // Maximum amount in storage - items (0 or above)
        return Math.max(0, getFilterAmount(stack) - getStorageAmount(stack, handler));
    }

    /**
     * Used to get the amount of the item set in the filter. Checks all slots of the filter.
     * @param stack Fluid to look for.
     * @return Amount of the item.
     * @apiNote If not Regulated, will return either 0 or 1.
     */
    public int getFilterAmount(TitaniumFluidStack stack) {
        int amount = 0;

        for (IFilter.GhostSlot slot : this.getFilterSlots()) {
            TitaniumFluidStack original = com.buuz135.industrial.utils.TransferCompat.fluidContained(slot.getStack());
            if (!original.isEmpty() && TitaniumFluidStack.isSameFluidSameComponents(original, stack)) {
                if (!isRegulated()) return 1;
                amount += slot.getAmount();
            }
        }

        return amount;
    }

    /**
     * Used to get the amount of the item in the provided IFluidStorage.
     * @param stack Fluid to look for.
     * @return Amount of the item.
     */
    public int getStorageAmount(TitaniumFluidStack stack, @NotNull IFluidStorage handler) {
        int amount = 0;

        for (int i = 0; i < handler.getTanks(); i++) {
            if (handler.isFluidValid(i, stack) && TitaniumFluidStack.isSameFluidSameComponents(handler.getFluidInTank(i), stack)) {
                amount += handler.getFluidInTank(i).getAmount();
            }
        }

        return amount;
    }
}
