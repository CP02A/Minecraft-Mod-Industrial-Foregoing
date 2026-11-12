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
package com.buuz135.industrial.fabric.clientgametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;

import java.util.List;

/**
 * Places every IF block in the world and shows every IF item in the inventory, and takes screenshots of both
 * ({@code showcase_*} in runs/clientGametest/screenshots). Rendering them all must not crash; the screenshots are for
 * a visual check of models, textures, tints and block entity renderers.
 */
public class ShowcaseClientGameTest implements FabricClientGameTest {

    private static final int PER_ROW = 10;
    private static final int SPACING = 2;
    private static final int INVENTORY_SIZE = 36;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientTestSupport.enabled("showcase")) return;
        try (TestSingleplayerContext world = ClientTestSupport.createWorld(context, 24)) {
            blocks(context, world);
            items(context, world);
        }
    }

    private static void blocks(ClientGameTestContext context, TestSingleplayerContext world) {
        List<Block> blocks = ClientTestSupport.modBlocks().stream().filter(block -> !(block instanceof LiquidBlock)).toList();
        world.getServer().runOnServer(server -> {
            for (int i = 0; i < blocks.size(); i++) {
                BlockPos pos = new BlockPos(-9 + (i % PER_ROW) * SPACING, 200, 3 + (i / PER_ROW) * SPACING);
                // No neighbour updates: blocks that need support or a placer stay as placed
                server.overworld().setBlock(pos, blocks.get(i).defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        });
        int lastRowZ = 3 + (blocks.size() - 1) / PER_ROW * SPACING;

        ClientTestSupport.teleport(world, 0.5, 207, -5, 0, 35);
        context.waitTicks(10);
        world.getConnection().waitForChunksRender();
        context.takeScreenshot("showcase_blocks_overview");

        ClientTestSupport.teleport(world, 0.5, 201, 0, 0, 15);
        context.waitTicks(10);
        world.getConnection().waitForChunksRender();
        context.takeScreenshot("showcase_blocks_front");

        ClientTestSupport.teleport(world, 0.5, 201, lastRowZ + 4, 180, 15);
        context.waitTicks(10);
        world.getConnection().waitForChunksRender();
        context.takeScreenshot("showcase_blocks_back");

        ClientTestSupport.teleport(world, 0.5, 200, 0.5, 0, 0);
        context.waitTicks(5);
    }

    private static void items(ClientGameTestContext context, TestSingleplayerContext world) {
        List<Item> items = ClientTestSupport.modItems();
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitForScreen(InventoryScreen.class);
        for (int page = 0; page * INVENTORY_SIZE < items.size(); page++) {
            int first = page * INVENTORY_SIZE;
            world.getServer().runOnServer(server -> {
                Inventory inventory = ClientTestSupport.player(server).getInventory();
                for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
                    int index = first + slot;
                    inventory.setItem(slot, index < items.size() ? new ItemStack(items.get(index)) : ItemStack.EMPTY);
                }
            });
            context.waitTicks(5);
            context.takeScreenshot("showcase_items_" + (page + 1));
        }
        context.setScreen(() -> null);
    }
}
