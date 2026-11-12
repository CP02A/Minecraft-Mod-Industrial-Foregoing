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

import com.buuz135.industrial.block.core.tile.LatexProcessingUnitTile;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.utils.TransferCompat;
import com.hrznstudio.titanium.client.screen.container.BasicAddonScreen;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import com.hrznstudio.titanium.component.inventory.InventoryComponent;
import com.hrznstudio.titanium.fluid.TitaniumFluidStack;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.material.Fluids;

/**
 * Plays the Latex Processing Unit like a player: opens its GUI with the use key, watches it turn latex and water into
 * dry rubber, and takes the rubber out with the mouse. Screenshots: {@code machine_*}.
 */
public class MachineClientGameTest implements FabricClientGameTest {

    private static final BlockPos MACHINE = new BlockPos(0, 200, 2);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientTestSupport.enabled("machine")) return;
        try (TestSingleplayerContext world = ClientTestSupport.createWorld(context, 4)) {
            world.getServer().runOnServer(server -> server.overworld().setBlockAndUpdate(MACHINE, ModuleCore.LATEX_PROCESSING.getBlock().defaultBlockState()));
            context.waitTicks(5);
            world.getConnection().waitForChunksRender();
            context.getInput().lookAt(MACHINE);
            context.waitTick();
            context.takeScreenshot("machine_in_world");

            // Open the GUI with the use key, like a player
            context.getInput().pressKey(options -> options.keyUse);
            context.waitForScreen(BasicAddonScreen.class);
            context.waitTicks(5);
            context.takeScreenshot("machine_gui_empty");

            // Feed the machine (as pipes and cables would) and wait for it to work
            world.getServer().runOnServer(server -> {
                LatexProcessingUnitTile tile = tile(server);
                TransferCompat.fillForced(tank(tile, "latex"), new TitaniumFluidStack(ModuleCore.LATEX.getSourceFluid().get(), 1500), false);
                TransferCompat.fillForced(tank(tile, "water"), new TitaniumFluidStack(Fluids.WATER, 1000), false);
                tile.getEnergyStorage().setEnergyStored(tile.getEnergyStorage().getMaxEnergyStored());
            });
            context.waitTicks(10);
            context.takeScreenshot("machine_gui_working");
            world.getServer().waitFor(server -> rubberInMachine(server) >= 1, 1200);

            // The GUI shows the rubber once the menu synced it
            context.waitFor(client -> rubberSlot(client.gui.screen()) >= 0);
            int slot = context.computeOnClient(client -> rubberSlot(client.gui.screen()));
            context.takeScreenshot("machine_gui_done");

            // Pick the rubber up with the mouse and put it into the first free player slot
            ClientTestSupport.clickSlot(context, slot, InputConstants.MOUSE_BUTTON_LEFT);
            context.waitFor(client -> client.gui.screen() instanceof BasicAddonScreen screen && screen.getMenu().getCarried().is(ModuleCore.DRY_RUBBER.get()));
            int freeSlot = context.computeOnClient(client -> {
                BasicAddonScreen screen = (BasicAddonScreen) client.gui.screen();
                return screen.getMenu().slots.stream()
                        .filter(candidate -> candidate.container instanceof Inventory && candidate.getItem().isEmpty())
                        .findFirst().orElseThrow(() -> new AssertionError("No free player slot")).index;
            });
            ClientTestSupport.clickSlot(context, freeSlot, InputConstants.MOUSE_BUTTON_LEFT);
            world.getServer().waitFor(server -> ClientTestSupport.count(ClientTestSupport.player(server), ModuleCore.DRY_RUBBER.get()) >= 1);
            context.takeScreenshot("machine_gui_rubber_taken");
            context.setScreen(() -> null);
        }
    }

    /**
     * @return the menu index of the machine slot holding dry rubber, or -1
     */
    private static int rubberSlot(Object screen) {
        if (!(screen instanceof BasicAddonScreen addonScreen)) return -1;
        for (Slot slot : addonScreen.getMenu().slots) {
            if (!(slot.container instanceof Inventory) && slot.getItem().is(ModuleCore.DRY_RUBBER.get())) return slot.index;
        }
        return -1;
    }

    private static LatexProcessingUnitTile tile(MinecraftServer server) {
        if (!(server.overworld().getBlockEntity(MACHINE) instanceof LatexProcessingUnitTile tile)) {
            throw new AssertionError("No Latex Processing Unit at " + MACHINE);
        }
        return tile;
    }

    private static int rubberInMachine(MinecraftServer server) {
        InventoryComponent<?> output = tile(server).getMultiInventoryComponent().getInventoryHandlers().stream()
                .filter(inventory -> inventory.getName().equals("output")).findFirst().orElseThrow();
        int count = 0;
        for (int i = 0; i < output.getSlots(); i++) {
            if (output.getStackInSlot(i).is(ModuleCore.DRY_RUBBER.get())) count += output.getStackInSlot(i).getCount();
        }
        return count;
    }

    private static FluidTankComponent<?> tank(LatexProcessingUnitTile tile, String name) {
        return tile.getMultiTankComponent().getTanks().stream().filter(tank -> tank.getName().equals(name)).findFirst().orElseThrow();
    }
}
