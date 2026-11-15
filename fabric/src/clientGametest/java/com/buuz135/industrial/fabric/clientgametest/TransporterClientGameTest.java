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

import com.buuz135.industrial.api.transporter.TransporterType;
import com.buuz135.industrial.api.transporter.TransporterTypeFactory;
import com.buuz135.industrial.block.transportstorage.tile.TransporterTile;
import com.buuz135.industrial.module.ModuleTransportStorage;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Builds an item transporter between two barrels like a player (sneaking and clicking the barrel faces with item
 * transporter types) and checks that it moves the items from one barrel to the other. On Fabric both barrels are
 * reached through the Fabric Transfer API. Screenshots: {@code transporter_*}.
 */
public class TransporterClientGameTest implements FabricClientGameTest {

    private static final BlockPos SOURCE = new BlockPos(-1, 200, 3);
    private static final BlockPos TRANSPORTER = new BlockPos(0, 200, 3);
    private static final BlockPos DESTINATION = new BlockPos(1, 200, 3);
    private static final int ITEMS = 16;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientTestSupport.enabled("transporter")) return;
        try (TestSingleplayerContext world = ClientTestSupport.createWorld(context, 6)) {
            world.getServer().runOnServer(server -> {
                server.overworld().setBlockAndUpdate(SOURCE, Blocks.BARREL.defaultBlockState());
                server.overworld().setBlockAndUpdate(DESTINATION, Blocks.BARREL.defaultBlockState());
                container(server, SOURCE).setItem(0, new ItemStack(Items.DIAMOND, ITEMS));
            });
            ClientTestSupport.holdInMainHand(context, world, new ItemStack(ModuleTransportStorage.ITEM_TRANSPORTER.getUpgradeItem(), 2));
            context.waitTicks(5);

            // Sneak, so clicking a barrel places the transporter instead of opening the barrel
            context.getInput().holdKey(options -> options.keyShift);
            context.waitTicks(2);
            try {
                // The east face of the source barrel: a transporter block appears next to it, extracting from it
                ClientTestSupport.lookAtPoint(context, new Vec3(SOURCE.getX() + 1.0, SOURCE.getY() + 0.5, SOURCE.getZ() + 0.5));
                context.getInput().pressKey(options -> options.keyUse);
                world.getServer().waitFor(server -> hasUpgrade(server, Direction.WEST));

                // The west face of the destination barrel: a second transporter type on the same transporter block
                ClientTestSupport.lookAtPoint(context, new Vec3(DESTINATION.getX(), DESTINATION.getY() + 0.5, DESTINATION.getZ() + 0.5));
                context.getInput().pressKey(options -> options.keyUse);
                world.getServer().waitFor(server -> hasUpgrade(server, Direction.EAST));
            } finally {
                context.getInput().releaseKey(options -> options.keyShift);
            }
            world.getServer().runOnServer(server -> {
                int left = ClientTestSupport.count(ClientTestSupport.player(server), ModuleTransportStorage.ITEM_TRANSPORTER.getUpgradeItem());
                if (left != 0) throw new AssertionError("Placing the transporter types didn't use them up, " + left + " left");
            });
            context.getInput().lookAt(TRANSPORTER);
            world.getConnection().waitForChunksRender();
            context.takeScreenshot("transporter_placed");

            // New transporter types extract. A player switches the destination side to insert by clicking the small
            // middle part of it, a target too thin to hit reliably from a test, so the action is switched directly.
            world.getServer().runOnServer(server -> {
                TransporterType toDestination = transporter(server).getTransporterTypeMap().get(Direction.EAST);
                toDestination.toggleAction();
                if (toDestination.getAction() != TransporterTypeFactory.TransporterAction.INSERT) {
                    throw new AssertionError("The destination side didn't switch to insert");
                }
            });
            // The change is only made on the server here: the client has to get it through the block update (the
            // renderer only draws the items in transit towards an insert side)
            context.waitFor(client -> client.level.getBlockEntity(TRANSPORTER) instanceof TransporterTile tile
                    && tile.getTransporterTypeMap().get(Direction.EAST) != null
                    && tile.getTransporterTypeMap().get(Direction.EAST).getAction() == TransporterTypeFactory.TransporterAction.INSERT, 40);

            world.getServer().waitFor(server -> count(container(server, DESTINATION)) >= 4, 200);
            context.takeScreenshot("transporter_moving");
            // Close up of the items in transit
            ClientTestSupport.teleport(world, 0.5, 200, 1.6, 0, 30);
            context.waitTicks(10);
            ClientTestSupport.lookAtPoint(context, new Vec3(0.5, 200.5, 3.5));
            context.takeScreenshot("transporter_closeup");
            world.getServer().waitFor(server -> count(container(server, DESTINATION)) == ITEMS, 600);
            world.getServer().runOnServer(server -> {
                int left = count(container(server, SOURCE));
                if (left != 0) throw new AssertionError(left + " diamonds stayed in the source barrel");
            });
            context.takeScreenshot("transporter_done");
        }
    }

    private static boolean hasUpgrade(MinecraftServer server, Direction side) {
        return server.overworld().getBlockEntity(TRANSPORTER) instanceof TransporterTile tile && tile.hasUpgrade(side);
    }

    private static TransporterTile transporter(MinecraftServer server) {
        if (!(server.overworld().getBlockEntity(TRANSPORTER) instanceof TransporterTile tile)) {
            throw new AssertionError("No transporter at " + TRANSPORTER);
        }
        return tile;
    }

    private static Container container(MinecraftServer server, BlockPos pos) {
        if (!(server.overworld().getBlockEntity(pos) instanceof Container container)) {
            throw new AssertionError("No container at " + pos);
        }
        return container;
    }

    private static int count(Container container) {
        int count = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (container.getItem(i).is(Items.DIAMOND)) count += container.getItem(i).getCount();
        }
        return count;
    }
}
