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

import com.buuz135.industrial.item.infinity.item.ItemInfinityBackpack;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.module.ModuleTool;
import com.buuz135.industrial.utils.IFAttachments;
import com.buuz135.industrial.worlddata.BackpackDataManager;
import com.hrznstudio.titanium.api.transfer.IFluidStorage;
import com.hrznstudio.titanium.api.transfer.IItemStorage;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import com.hrznstudio.titanium.fluid.TitaniumFluidStack;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.function.Function;

/**
 * Item storages of Industrial Foregoing's own items. They are bound to the given stack: changes are written into it.
 * The loader modules expose them to other mods through the platform transfer systems.
 */
public final class InfinityItemCapabilities {

    /**
     * Energy of the infinity tools.
     */
    public static final Function<ItemStack, InfinityEnergyStorage<?>> ENERGY = InfinityItemCapabilities::energy;
    /**
     * Fluid tanks of the infinity tools and the meat feeder.
     */
    public static final Function<ItemStack, IFluidStorage> FLUID = InfinityItemCapabilities::fluid;

    private InfinityItemCapabilities() {
    }

    @Nullable
    public static InfinityEnergyStorage<?> energy(ItemStack stack) {
        return stack.getItem() instanceof ItemInfinity itemInfinity ? itemInfinity.getEnergyConstructor(stack).create() : null;
    }

    @Nullable
    public static IFluidStorage fluid(ItemStack stack) {
        if (stack.getItem() instanceof ItemInfinity itemInfinity) return itemInfinity.getTankConstructor(stack).create();
        if (stack.is(ModuleTool.MEAT_FEEDER.get())) return createMeatFeederTank(stack);
        return null;
    }

    public static InfinityTankStorage createMeatFeederTank(ItemStack stack) {
        return new InfinityTankStorage(stack, new InfinityTankStorage.TankDefinition("meat", 512_000, 0, 0, fluidStack -> fluidStack.is(ModuleCore.MEAT.getSourceFluid().get()), true, true, FluidTankComponent.Type.SMALL, new TitaniumFluidStack(ModuleCore.MEAT.getSourceFluid().get(), 1000)));
    }

    /**
     * @return the item storage of a backpack, or null if the backpack has no storage (yet) on this side
     */
    @Nullable
    public static IItemStorage backpackItems(ItemStack stack) {
        if (stack.getItem() instanceof ItemInfinityBackpack && stack.has(IFAttachments.INFINITY_BACKPACK_ID.get())) {
            String id = stack.get(IFAttachments.INFINITY_BACKPACK_ID.get());
            if (BackpackDataManager.CLIENT_SIDE_BACKPACKS.containsKey(id)) {
                return BackpackDataManager.CLIENT_SIDE_BACKPACKS.get(id);
            }
            BackpackDataManager manager = BackpackDataManager.getServerData();
            if (manager != null) {
                return manager.getBackpack(id);
            }
        }
        return null;
    }
}
