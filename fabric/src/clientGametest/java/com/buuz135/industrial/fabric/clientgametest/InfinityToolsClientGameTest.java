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

import com.buuz135.industrial.container.BackpackContainer;
import com.buuz135.industrial.item.infinity.ItemInfinity;
import com.buuz135.industrial.module.ModuleTool;
import com.buuz135.industrial.proxy.client.IFClientHooks;
import com.buuz135.industrial.utils.IFAttachments;
import com.buuz135.industrial.worlddata.BackpackDataManager;
import com.hrznstudio.titanium.api.transfer.IItemStorage;
import com.hrznstudio.titanium.client.screen.container.BasicAddonScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Uses the infinity tools like a player:
 * <ul>
 *     <li>drill: the area outline shows, holding the attack key mines a 3x3 hole with a Common drill, the drops land
 *     in the inventory and power is used up; sneak + use opens the tool settings</li>
 *     <li>saw: breaking the bottom log of a tree fells the whole tree (on Fabric through
 *     {@code PlayerBlockBreakEvents.BEFORE})</li>
 *     <li>backpack: the backpack key opens the backpack from the inventory, and shift-clicking items moves them into it</li>
 * </ul>
 * Screenshots: {@code infinity_*}.
 */
public class InfinityToolsClientGameTest implements FabricClientGameTest {

    /** The block the player looks at; walls and trees are built two blocks in front of the player (north is -z). */
    private static final int Z = 3;
    private static final long COMMON_POWER = 10_000_000L;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientTestSupport.enabled("infinity")) return;
        try (TestSingleplayerContext world = ClientTestSupport.createWorld(context, 6)) {
            drill(context, world);
            clearArea(context, world);
            saw(context, world);
            clearArea(context, world);
            backpack(context, world);
        }
    }

    private static void drill(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("fill -2 200 " + Z + " 2 204 " + Z + " minecraft:stone");
        ItemInfinity drill = (ItemInfinity) ModuleTool.INFINITY_DRILL.get();
        // A Common drill mines 3x3
        ClientTestSupport.holdInMainHand(context, world, drill.createStack(COMMON_POWER, 0, false));
        BlockPos center = new BlockPos(0, 201, Z);
        context.getInput().lookAt(center);
        world.getConnection().waitForChunksRender();
        context.takeScreenshot("infinity_drill_area_outline");

        context.getInput().holdKey(options -> options.keyAttack);
        world.getServer().waitFor(server -> server.overworld().isEmptyBlock(center), 100);
        context.getInput().releaseKey(options -> options.keyAttack);
        context.waitTicks(5);

        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            List<String> wrong = new ArrayList<>();
            for (int x = -2; x <= 2; x++) {
                for (int y = 200; y <= 204; y++) {
                    BlockPos pos = new BlockPos(x, y, Z);
                    boolean inArea = Math.abs(x) <= 1 && y >= 200 && y <= 202;
                    if (inArea != level.isEmptyBlock(pos)) wrong.add(pos + (inArea ? " was not mined" : " was mined"));
                }
            }
            if (!wrong.isEmpty()) throw new AssertionError("The drill didn't mine exactly the 3x3 area: " + wrong);
            long power = ItemInfinity.getPowerFromStack(ClientTestSupport.player(server).getInventory().getItem(0));
            if (power >= COMMON_POWER) throw new AssertionError("The drill used no power: " + power);
        });
        // The vanilla break of the targeted block drops on the ground; the drill gives the other 8 to the player
        world.getServer().waitFor(server -> ClientTestSupport.count(ClientTestSupport.player(server), Items.COBBLESTONE) >= 8, 100);
        context.takeScreenshot("infinity_drill_mined");

        // Sneak + use while looking at the sky opens the settings of the tool
        context.getInput().lookAt(0, -60);
        context.getInput().holdKey(options -> options.keyShift);
        context.waitTicks(2);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitForScreen(BasicAddonScreen.class);
        context.getInput().releaseKey(options -> options.keyShift);
        context.waitTicks(5);
        context.takeScreenshot("infinity_drill_settings");
        context.setScreen(() -> null);
    }

    private static void saw(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            for (int y = 200; y <= 204; y++) level.setBlockAndUpdate(new BlockPos(0, y, Z), Blocks.OAK_LOG.defaultBlockState());
            var leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            for (BlockPos pos : List.of(new BlockPos(-1, 204, Z), new BlockPos(1, 204, Z), new BlockPos(0, 204, Z - 1), new BlockPos(0, 204, Z + 1), new BlockPos(0, 205, Z))) {
                level.setBlockAndUpdate(pos, leaves);
            }
        });
        ItemInfinity saw = (ItemInfinity) ModuleTool.INFINITY_SAW.get();
        ClientTestSupport.holdInMainHand(context, world, saw.createStack(COMMON_POWER, 0, false));
        context.getInput().lookAt(new BlockPos(0, 200, Z));
        world.getConnection().waitForChunksRender();
        context.takeScreenshot("infinity_saw_tree");

        // Keep hitting the bottom log until the tree is gone (a Common saw chops 9 blocks per hit)
        context.getInput().holdKey(options -> options.keyAttack);
        world.getServer().waitFor(server -> logsLeft(server) == 0, 400);
        context.getInput().releaseKey(options -> options.keyAttack);
        world.getServer().waitFor(server -> ClientTestSupport.count(ClientTestSupport.player(server), Items.OAK_LOG) >= 5, 100);
        context.takeScreenshot("infinity_saw_felled");
    }

    private static void backpack(ClientGameTestContext context, TestSingleplayerContext world) {
        String id = UUID.randomUUID().toString();
        ItemInfinity backpack = (ItemInfinity) ModuleTool.INFINITY_BACKPACK.get();
        world.getServer().runOnServer(server -> {
            BackpackDataManager data = BackpackDataManager.getData(server.overworld());
            data.createBackPack(UUID.fromString(id));
            // Shift-click only moves items into backpack slots that already hold the same item
            data.getBackpack(id).insertItem(0, new ItemStack(Items.DIAMOND), false);
            ItemStack stack = backpack.createStack(0, 0, false);
            stack.set(IFAttachments.INFINITY_BACKPACK_ID.get(), id);
            Inventory inventory = ClientTestSupport.player(server).getInventory();
            inventory.clearContent();
            // In the main inventory, not in a hand: the key finds the backpack anywhere in the inventory
            inventory.setItem(9, stack);
            inventory.setItem(10, new ItemStack(Items.DIAMOND, 16));
        });
        context.waitTicks(5);

        // The backpack key is unbound by default, bind it like a player would in the controls screen
        context.runOnClient(client -> {
            IFClientHooks.OPEN_BACKPACK.setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_B));
            KeyMapping.resetMapping();
        });
        try {
            context.getInput().pressKey(IFClientHooks.OPEN_BACKPACK);
            // Titanium opens addon menus through its generic menu type: only the server side is a BackpackContainer
            context.waitForScreen(BasicAddonScreen.class);
            world.getServer().waitFor(server -> ClientTestSupport.player(server).containerMenu instanceof BackpackContainer);
            context.waitTicks(5);
            context.takeScreenshot("infinity_backpack_open");

            int diamondSlot = context.computeOnClient(client -> ((AbstractContainerScreen<?>) client.gui.screen()).getMenu().slots.stream()
                    .filter(slot -> slot.container instanceof Inventory && slot.getItem().is(Items.DIAMOND))
                    .findFirst().orElseThrow(() -> new AssertionError("No diamonds in the player inventory")).index);
            ClientTestSupport.shiftClickSlot(context, diamondSlot);
            world.getServer().waitFor(server -> backpackCount(server, id) == 17);
            world.getServer().runOnServer(server -> {
                int left = ClientTestSupport.count(ClientTestSupport.player(server), Items.DIAMOND);
                if (left != 0) throw new AssertionError(left + " diamonds stayed in the player inventory");
            });
            context.takeScreenshot("infinity_backpack_filled");
            context.setScreen(() -> null);
        } finally {
            context.runOnClient(client -> {
                IFClientHooks.OPEN_BACKPACK.setKey(InputConstants.UNKNOWN);
                KeyMapping.resetMapping();
            });
        }
    }

    private static void clearArea(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("fill -6 200 -6 6 210 6 minecraft:air");
        world.getServer().runCommand("kill @e[type=minecraft:item]");
        world.getServer().runOnServer(server -> ClientTestSupport.player(server).getInventory().clearContent());
        context.waitTicks(5);
    }

    private static int logsLeft(MinecraftServer server) {
        int logs = 0;
        for (int y = 200; y <= 204; y++) {
            if (server.overworld().getBlockState(new BlockPos(0, y, Z)).is(Blocks.OAK_LOG)) logs++;
        }
        return logs;
    }

    private static int backpackCount(MinecraftServer server, String id) {
        IItemStorage storage = BackpackDataManager.getData(server.overworld()).getBackpack(id);
        int count = 0;
        for (int i = 0; i < storage.getSlots(); i++) {
            if (storage.getStackInSlot(i).is(Items.DIAMOND)) count += storage.getStackInSlot(i).getCount();
        }
        return count;
    }
}
