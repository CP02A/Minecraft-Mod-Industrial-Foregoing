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
package com.buuz135.industrial.neoforge;

import com.buuz135.industrial.block.tool.tile.InfinityBackpackTile;
import com.buuz135.industrial.item.infinity.InfinityItemCapabilities;
import com.buuz135.industrial.module.ModuleTool;
import com.buuz135.industrial.neoforge.transfer.ItemStackCopyAdapters;
import com.buuz135.industrial.utils.IFAttachments;
import com.buuz135.industrial.worlddata.BackpackDataManager;
import com.hrznstudio.titanium.api.transfer.IItemStorage;
import com.hrznstudio.titanium.neoforge.transfer.ItemStorageResourceHandler;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.access.ItemAccess;

/**
 * Exposes the storages of Industrial Foregoing's items and of the backpack block through NeoForge capabilities.
 */
public final class NeoForgeCapabilities {

    private NeoForgeCapabilities() {
    }

    public static void register(RegisterCapabilitiesEvent event) {
        Item[] infinityItems = {ModuleTool.INFINITY_SAW.get(), ModuleTool.INFINITY_DRILL.get(), ModuleTool.INFINITY_HAMMER.get(), ModuleTool.INFINITY_TRIDENT.get(),
                ModuleTool.INFINITY_BACKPACK.get(), ModuleTool.INFINITY_LAUNCHER.get(), ModuleTool.INFINITY_NUKE.get()};
        event.registerItem(Capabilities.Energy.ITEM, (stack, access) -> new ItemStackCopyAdapters.Energy(access, InfinityItemCapabilities::energy), infinityItems);
        event.registerItem(Capabilities.Fluid.ITEM, (stack, access) -> new ItemStackCopyAdapters.Fluid(access, InfinityItemCapabilities::fluid), infinityItems);
        event.registerItem(Capabilities.Fluid.ITEM, (stack, access) -> new ItemStackCopyAdapters.Fluid(access, InfinityItemCapabilities::fluid), ModuleTool.MEAT_FEEDER.get());
        event.registerItem(Capabilities.Item.ITEM, (stack, access) -> {
            IItemStorage storage = InfinityItemCapabilities.backpackItems(stack);
            return storage == null ? null : new ItemStorageResourceHandler(storage);
        }, ModuleTool.INFINITY_BACKPACK.get());

        event.registerBlockEntity(Capabilities.Item.BLOCK, ModuleTool.INFINITY_BACKPACK_BLOCK.type().get(), (object, context) -> {
            if (object instanceof InfinityBackpackTile tile) {
                String id = tile.getBackpack().get(IFAttachments.INFINITY_BACKPACK_ID);
                BackpackDataManager manager = BackpackDataManager.getData(tile.getLevel());
                if (manager != null && manager.getBackpack(id) != null) {
                    return new ItemStorageResourceHandler(manager.getBackpack(id));
                }
            }
            return null;
        });
        // The backpack stack of the tile is modified in place; the tile saves it with the rest of its data.
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModuleTool.INFINITY_BACKPACK_BLOCK.type().get(), (object, context) ->
                object instanceof InfinityBackpackTile tile && !tile.getBackpack().isEmpty() ? ItemAccess.forStack(tile.getBackpack()).getCapability(Capabilities.Fluid.ITEM) : null);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModuleTool.INFINITY_BACKPACK_BLOCK.type().get(), (object, context) ->
                object instanceof InfinityBackpackTile tile && !tile.getBackpack().isEmpty() ? ItemAccess.forStack(tile.getBackpack()).getCapability(Capabilities.Energy.ITEM) : null);
    }
}
