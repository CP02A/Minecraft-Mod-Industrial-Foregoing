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
package com.buuz135.industrial.fabric;

import com.buuz135.industrial.block.tool.tile.InfinityBackpackTile;
import com.buuz135.industrial.fabric.transfer.FabricItemStacks;
import com.buuz135.industrial.item.infinity.InfinityItemCapabilities;
import com.buuz135.industrial.module.ModuleTool;
import com.buuz135.industrial.utils.IFAttachments;
import com.buuz135.industrial.worlddata.BackpackDataManager;
import com.hrznstudio.titanium.api.transfer.IItemStorage;
import com.hrznstudio.titanium.fabric.TitaniumApiLookups;
import com.hrznstudio.titanium.fabric.transfer.FabricItemStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Exposes the storages of Industrial Foregoing's items and of the backpack block through the Fabric lookups.
 */
public final class FabricStorageRegistration {

    private FabricStorageRegistration() {
    }

    public static void register() {
        Item[] infinityItems = {ModuleTool.INFINITY_SAW.get(), ModuleTool.INFINITY_DRILL.get(), ModuleTool.INFINITY_HAMMER.get(), ModuleTool.INFINITY_TRIDENT.get(),
                ModuleTool.INFINITY_BACKPACK.get(), ModuleTool.INFINITY_LAUNCHER.get(), ModuleTool.INFINITY_NUKE.get()};
        TitaniumApiLookups.ENERGY_ITEM.registerForItems((stack, context) -> new FabricItemStacks.ContextEnergy(context, InfinityItemCapabilities::energy), infinityItems);
        FluidStorage.ITEM.registerForItems((stack, context) -> new FabricItemStacks.ContextFluid(context, InfinityItemCapabilities::fluid), infinityItems);
        FluidStorage.ITEM.registerForItems((stack, context) -> new FabricItemStacks.ContextFluid(context, InfinityItemCapabilities::fluid), ModuleTool.MEAT_FEEDER.get());
        ItemStorage.ITEM.registerForItems((stack, context) -> {
            IItemStorage storage = InfinityItemCapabilities.backpackItems(stack);
            return storage == null ? null : FabricItemStorage.of(storage);
        }, ModuleTool.INFINITY_BACKPACK.get());

        // Titanium already registered (empty) providers for the backpack block entity type, the fallbacks are asked
        // when they return nothing
        ItemStorage.SIDED.registerFallback((level, pos, state, blockEntity, direction) -> {
            if (blockEntity instanceof InfinityBackpackTile tile) {
                String id = tile.getBackpack().get(IFAttachments.INFINITY_BACKPACK_ID.get());
                BackpackDataManager manager = BackpackDataManager.getData(level);
                if (id != null && manager != null && manager.getBackpack(id) != null) {
                    return FabricItemStorage.of(manager.getBackpack(id));
                }
            }
            return null;
        });
        // The backpack stack of the tile is modified in place; the tile saves it with the rest of its data.
        FluidStorage.SIDED.registerFallback((level, pos, state, blockEntity, direction) -> {
            if (blockEntity instanceof InfinityBackpackTile tile && !tile.getBackpack().isEmpty()) {
                ItemStack backpack = tile.getBackpack();
                return FabricItemStacks.inPlace(backpack).find(FluidStorage.ITEM);
            }
            return null;
        });
        TitaniumApiLookups.ENERGY.registerFallback((level, pos, state, blockEntity, direction) -> {
            if (blockEntity instanceof InfinityBackpackTile tile && !tile.getBackpack().isEmpty()) {
                return InfinityItemCapabilities.energy(tile.getBackpack());
            }
            return null;
        });
    }
}
