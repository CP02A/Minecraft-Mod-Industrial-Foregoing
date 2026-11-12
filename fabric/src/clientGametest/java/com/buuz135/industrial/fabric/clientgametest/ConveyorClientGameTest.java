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

import com.buuz135.industrial.block.transportstorage.ConveyorBlock;
import com.buuz135.industrial.block.transportstorage.tile.ConveyorTile;
import com.buuz135.industrial.module.ModuleTransportStorage;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * A line of conveyors carries a dropped item from one end to the other, in the rendered world. Screenshots:
 * {@code conveyor_*}.
 */
public class ConveyorClientGameTest implements FabricClientGameTest {

    private static final int Z = 3;
    private static final int START_X = -2;
    private static final int END_X = 2;
    private static final AABB AREA = new AABB(START_X - 3, 195, Z - 3, END_X + 4, 205, Z + 4);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientTestSupport.enabled("conveyor")) return;
        try (TestSingleplayerContext world = ClientTestSupport.createWorld(context, 6)) {
            world.getServer().runOnServer(server -> {
                ServerLevel level = server.overworld();
                for (int x = START_X; x <= END_X; x++) {
                    BlockPos pos = new BlockPos(x, 200, Z);
                    level.setBlockAndUpdate(pos, ModuleTransportStorage.CONVEYOR.getBlock().defaultBlockState().setValue(ConveyorBlock.FACING, Direction.EAST));
                    // The direction lives in the block entity; a player placing it sets it from where they look
                    if (level.getBlockEntity(pos) instanceof ConveyorTile tile) tile.setFacing(Direction.EAST);
                }
            });
            context.waitTicks(5);
            context.getInput().lookAt(new BlockPos(0, 200, Z));
            world.getConnection().waitForChunksRender();
            context.takeScreenshot("conveyor_line");

            world.getServer().runOnServer(server -> {
                ItemEntity item = new ItemEntity(server.overworld(), START_X + 0.5, 200.3, Z + 0.5, new ItemStack(Items.IRON_INGOT, 3));
                item.setDeltaMovement(0, 0, 0);
                item.setPickUpDelay(32767);
                server.overworld().addFreshEntity(item);
            });
            context.waitTicks(10);
            context.takeScreenshot("conveyor_item_start");

            // The item reaches the last conveyor without falling off the side
            world.getServer().waitFor(server -> {
                ItemEntity item = item(server);
                return item != null && item.getX() >= END_X;
            }, 400);
            // Item positions reach the client with a delay; the screenshot should show what the server sees
            context.waitFor(client -> client.level != null && client.level.getEntitiesOfClass(ItemEntity.class, AREA,
                    entity -> entity.getItem().is(Items.IRON_INGOT) && entity.getX() >= END_X).size() == 1);
            context.takeScreenshot("conveyor_item_end");
            world.getServer().runOnServer(server -> {
                ItemEntity item = item(server);
                if (item == null) throw new AssertionError("The item is gone");
                if (Math.abs(item.getZ() - (Z + 0.5)) > 0.5) throw new AssertionError("The item left the conveyor sideways: z = " + item.getZ());
            });
        }
    }

    private static ItemEntity item(MinecraftServer server) {
        List<ItemEntity> items = server.overworld().getEntitiesOfClass(ItemEntity.class, AREA, entity -> entity.getItem().is(Items.IRON_INGOT));
        return items.isEmpty() ? null : items.getFirst();
    }
}
