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

import com.buuz135.industrial.utils.Reference;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;

/**
 * Shared setup and real-input helpers of the client game tests.
 */
final class ClientTestSupport {

    /** Where the player stands: on a stone platform high in the air, so the terrain of the test world doesn't matter. */
    static final BlockPos PLAYER = new BlockPos(0, 200, 0);

    private ClientTestSupport() {
    }

    /**
     * @return whether the test should run: {@code -PclientTests=a,b} runs only the named tests, no value runs all
     */
    static boolean enabled(String name) {
        String filter = System.getProperty("industrialforegoing.clientTests", "").trim();
        return filter.isEmpty() || Arrays.stream(filter.split(",")).map(String::trim).anyMatch(name::equalsIgnoreCase);
    }

    /**
     * Creates a world with a stone platform around the player (from -radius to +radius), in survival so the inventory
     * key opens the survival inventory, at noon and with clear weather for comparable screenshots.
     */
    static TestSingleplayerContext createWorld(ClientGameTestContext context, int radius) {
        TestSingleplayerContext world = context.worldBuilder().create();
        world.getServer().runCommand("gamemode survival @a");
        world.getServer().runCommand("time set noon");
        world.getServer().runCommand("weather clear");
        world.getServer().runCommand("fill -" + radius + " 199 -" + radius + " " + radius + " 199 " + radius + " minecraft:stone");
        world.getServer().runCommand("fill -" + radius + " 200 -" + radius + " " + radius + " 210 " + radius + " minecraft:air");
        teleport(world, PLAYER.getX() + 0.5, PLAYER.getY(), PLAYER.getZ() + 0.5, 0, 0);
        context.waitTicks(20);
        return world;
    }

    static void teleport(TestSingleplayerContext world, double x, double y, double z, float yaw, float pitch) {
        world.getServer().runCommand("tp @a " + x + " " + y + " " + z + " " + yaw + " " + pitch);
    }

    static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    static List<Block> modBlocks() {
        return BuiltInRegistries.BLOCK.stream().filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Reference.MOD_ID)).toList();
    }

    static List<Item> modItems() {
        return BuiltInRegistries.ITEM.stream().filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Reference.MOD_ID)).toList();
    }

    static int count(ServerPlayer player, Item item) {
        Inventory inventory = player.getInventory();
        int count = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(item)) count += inventory.getItem(i).getCount();
        }
        return count;
    }

    /**
     * Puts the stack into the first hotbar slot and selects that slot with the hotbar key, like a player.
     */
    static void holdInMainHand(ClientGameTestContext context, TestSingleplayerContext world, ItemStack stack) {
        world.getServer().runOnServer(server -> player(server).getInventory().setItem(0, stack));
        context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
        context.waitFor(client -> client.player != null && client.player.getInventory().getSelectedSlot() == 0
                && client.player.getMainHandItem().is(stack.getItem()));
    }

    /**
     * Turns the camera so the crosshair points at the given point, for aiming at a specific face of a block.
     */
    static void lookAtPoint(ClientGameTestContext context, Vec3 target) {
        Vec3 eye = context.computeOnClient(client -> client.player.getEyePosition());
        double dx = target.x - eye.x;
        double dy = target.y - eye.y;
        double dz = target.z - eye.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        context.getInput().lookAt(yaw, pitch);
        context.waitTick();
    }

    // ------------------------------------------------------------------ real mouse input in container screens

    /**
     * Moves the cursor to the centre of the slot and clicks it with the button, like a player.
     */
    static void clickSlot(ClientGameTestContext context, int slotIndex, int button) {
        int[] guiPos = context.computeOnClient(client -> {
            if (!(client.gui.screen() instanceof AbstractContainerScreen<?> screen)) {
                throw new AssertionError("Expected a container screen to be open, found " + client.gui.screen());
            }
            Slot slot = screen.getMenu().getSlot(slotIndex);
            return new int[]{intField(screen, "leftPos") + slot.x + 8, intField(screen, "topPos") + slot.y + 8};
        });
        double scale = context.computeOnClient(client -> (double) client.getWindow().getScreenWidth() / client.getWindow().getGuiScaledWidth());
        context.getInput().setCursorPos(guiPos[0] * scale, guiPos[1] * scale);
        context.getInput().pressMouse(button);
        context.waitTick();
    }

    /**
     * Shift-clicks the slot through the screen's own click handling. The test input always sends mouse clicks without
     * modifiers, and container screens take shift from the click event, so a held shift key doesn't make a quick move.
     */
    static void shiftClickSlot(ClientGameTestContext context, int slotIndex) {
        context.runOnClient(client -> {
            if (!(client.gui.screen() instanceof AbstractContainerScreen<?> screen)) {
                throw new AssertionError("Expected a container screen to be open, found " + client.gui.screen());
            }
            Slot slot = screen.getMenu().getSlot(slotIndex);
            MouseButtonEvent event = new MouseButtonEvent(intField(screen, "leftPos") + slot.x + 8, intField(screen, "topPos") + slot.y + 8,
                    new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, InputConstants.MOD_SHIFT));
            screen.mouseClicked(event, false);
            screen.mouseReleased(event);
        });
        context.waitTick();
    }

    // The screen position fields are protected and not widened for IF, the tests read them directly
    private static int intField(AbstractContainerScreen<?> screen, String name) {
        try {
            Field field = AbstractContainerScreen.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.getInt(screen);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Can't read AbstractContainerScreen#" + name, e);
        }
    }
}
