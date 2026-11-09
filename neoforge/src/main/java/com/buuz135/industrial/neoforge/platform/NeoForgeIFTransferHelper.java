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
package com.buuz135.industrial.neoforge.platform;

import com.buuz135.industrial.neoforge.transfer.NeoForgeStorages;
import com.buuz135.industrial.platform.IFTransferHelper;
import com.hrznstudio.titanium.api.transfer.IEnergyStorage;
import com.hrznstudio.titanium.api.transfer.IFluidStorage;
import com.hrznstudio.titanium.api.transfer.IItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;

import javax.annotation.Nullable;

public class NeoForgeIFTransferHelper implements IFTransferHelper {

    @Nullable
    private static IItemStorage items(@Nullable ResourceHandler<ItemResource> handler) {
        return handler == null ? null : NeoForgeStorages.items(handler);
    }

    @Nullable
    private static IFluidStorage fluids(@Nullable ResourceHandler<FluidResource> handler) {
        return handler == null ? null : NeoForgeStorages.fluids(handler);
    }

    @Nullable
    private static IEnergyStorage energy(@Nullable EnergyHandler handler) {
        return handler == null ? null : NeoForgeStorages.energy(handler);
    }

    @Override
    public @Nullable IItemStorage itemBlock(Level level, BlockPos pos, @Nullable Direction side) {
        return items(level.getCapability(Capabilities.Item.BLOCK, pos, side));
    }

    @Override
    public @Nullable IFluidStorage fluidBlock(Level level, BlockPos pos, @Nullable Direction side) {
        return fluids(level.getCapability(Capabilities.Fluid.BLOCK, pos, side));
    }

    @Override
    public @Nullable IEnergyStorage energyBlock(Level level, BlockPos pos, @Nullable Direction side) {
        return energy(level.getCapability(Capabilities.Energy.BLOCK, pos, side));
    }

    @Override
    public @Nullable IItemStorage itemEntityAutomation(Entity entity, @Nullable Direction side) {
        return items(entity.getCapability(Capabilities.Item.ENTITY_AUTOMATION, side));
    }

    @Override
    public @Nullable IFluidStorage fluidEntity(Entity entity, @Nullable Direction side) {
        return fluids(entity.getCapability(Capabilities.Fluid.ENTITY, side));
    }

    @Override
    public @Nullable IFluidStorage fluidItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return fluids(ItemAccess.forStack(stack).getCapability(Capabilities.Fluid.ITEM));
    }

    @Override
    public @Nullable IEnergyStorage energyItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return energy(ItemAccess.forStack(stack).getCapability(Capabilities.Energy.ITEM));
    }

    @Override
    public @Nullable IItemStorage itemItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return items(ItemAccess.forStack(stack).getCapability(Capabilities.Item.ITEM));
    }

    @Override
    public void invalidate(BlockEntity blockEntity) {
        blockEntity.invalidateCapabilities();
    }
}
