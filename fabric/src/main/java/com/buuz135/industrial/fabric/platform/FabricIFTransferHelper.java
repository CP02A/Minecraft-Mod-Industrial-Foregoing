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
package com.buuz135.industrial.fabric.platform;

import com.buuz135.industrial.fabric.transfer.FabricItemStacks;
import com.buuz135.industrial.fabric.transfer.FabricStorages;
import com.buuz135.industrial.item.infinity.InfinityItemCapabilities;
import com.buuz135.industrial.platform.IFTransferHelper;
import com.hrznstudio.titanium.api.transfer.IEnergyStorage;
import com.hrznstudio.titanium.api.transfer.IFluidStorage;
import com.hrznstudio.titanium.api.transfer.IItemStorage;
import com.hrznstudio.titanium.fabric.TitaniumApiLookups;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;

public class FabricIFTransferHelper implements IFTransferHelper {

    @Nullable
    private static IItemStorage items(@Nullable Storage<ItemVariant> storage) {
        return storage == null ? null : FabricStorages.items(storage);
    }

    @Nullable
    private static IFluidStorage fluids(@Nullable Storage<FluidVariant> storage) {
        return storage == null ? null : FabricStorages.fluids(storage);
    }

    @Override
    public @Nullable IItemStorage itemBlock(Level level, BlockPos pos, @Nullable Direction side) {
        return items(ItemStorage.SIDED.find(level, pos, side));
    }

    @Override
    public @Nullable IFluidStorage fluidBlock(Level level, BlockPos pos, @Nullable Direction side) {
        return fluids(FluidStorage.SIDED.find(level, pos, side));
    }

    @Override
    public @Nullable IEnergyStorage energyBlock(Level level, BlockPos pos, @Nullable Direction side) {
        return TitaniumApiLookups.ENERGY.find(level, pos, side);
    }

    @Override
    public @Nullable IItemStorage itemEntityAutomation(Entity entity, @Nullable Direction side) {
        // Fabric has no entity item lookup, containers (chest minecarts, ...) are exposed directly
        return entity instanceof Container container ? items(ContainerStorage.of(container, side)) : null;
    }

    @Override
    public @Nullable IFluidStorage fluidEntity(Entity entity, @Nullable Direction side) {
        // Fabric has no entity fluid lookup
        return null;
    }

    @Override
    public @Nullable IFluidStorage fluidItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        // IF's own item tanks already write into the stack
        IFluidStorage own = InfinityItemCapabilities.fluid(stack);
        if (own != null) return own;
        return fluids(FabricItemStacks.inPlace(stack).find(FluidStorage.ITEM));
    }

    @Override
    public @Nullable IEnergyStorage energyItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        IEnergyStorage own = InfinityItemCapabilities.energy(stack);
        if (own != null) return own;
        return FabricItemStacks.inPlace(stack).find(TitaniumApiLookups.ENERGY_ITEM);
    }

    @Override
    public @Nullable IItemStorage itemItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        IItemStorage own = InfinityItemCapabilities.backpackItems(stack);
        if (own != null) return own;
        return items(FabricItemStacks.inPlace(stack).find(ItemStorage.ITEM));
    }

    @Override
    public void invalidate(BlockEntity blockEntity) {
        // Fabric lookups aren't cached by the provider
    }
}
