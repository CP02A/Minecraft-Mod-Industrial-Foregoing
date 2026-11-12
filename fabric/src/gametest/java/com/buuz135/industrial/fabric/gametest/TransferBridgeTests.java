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
package com.buuz135.industrial.fabric.gametest;

import com.buuz135.industrial.block.core.tile.LatexProcessingUnitTile;
import com.buuz135.industrial.item.infinity.InfinityItemCapabilities;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.module.ModuleTool;
import com.buuz135.industrial.utils.TransferCompat;
import com.hrznstudio.titanium.api.transfer.IFluidStorage;
import com.hrznstudio.titanium.api.transfer.IItemStorage;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import com.hrznstudio.titanium.component.inventory.InventoryComponent;
import com.hrznstudio.titanium.fluid.TitaniumFluidStack;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;

/**
 * Tests of the bridges between IF and the Fabric Transfer API in both directions (docs/Isolation-rules.md, rule 6):
 * other mods using the Fabric API on IF's blocks and items, and IF using the Fabric API on vanilla blocks and items,
 * whose storages Fabric API provides.
 * <p>
 * Energy is not tested yet: it needs Titanium's Team Reborn Energy bridge.
 */
public class TransferBridgeTests {

    private static final BlockPos POS = new BlockPos(1, 1, 1);

    // ------------------------------------------------------------------ Fabric API -> IF

    @GameTest
    public void fabricFillsMachineTank(GameTestHelper helper) {
        helper.setBlock(POS, ModuleCore.LATEX_PROCESSING.getBlock());
        Storage<FluidVariant> storage = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(POS), Direction.UP);
        helper.assertTrue(storage != null, "The machine exposes no FluidStorage");

        // An aborted transaction must leave the tank untouched
        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(storage.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx), FluidConstants.BUCKET, "droplets inserted (aborted)");
        }
        helper.assertValueEqual(tank(helper, "water").getFluidAmount(), 0, "mB of water after the aborted insert");

        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(storage.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx), FluidConstants.BUCKET, "droplets inserted");
            tx.commit();
        }
        helper.assertValueEqual(tank(helper, "water").getFluidAmount(), 1000, "mB of water after the insert");

        // Neither tank takes lava
        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(storage.insert(FluidVariant.of(Fluids.LAVA), FluidConstants.BUCKET, tx), 0L, "droplets of lava inserted");
        }
        helper.succeed();
    }

    @GameTest
    public void fabricExtractsMachineItems(GameTestHelper helper) {
        helper.setBlock(POS, ModuleCore.LATEX_PROCESSING.getBlock());
        InventoryComponent<?> output = inventory(helper, "output");
        output.insertItem(new ItemStack(ModuleCore.DRY_RUBBER.get(), 5), false);
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(POS), Direction.DOWN);
        helper.assertTrue(storage != null, "The machine exposes no ItemStorage");

        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(storage.extract(ItemVariant.of(ModuleCore.DRY_RUBBER.get()), 64, tx), 5L, "items extracted (aborted)");
        }
        helper.assertValueEqual(count(output), 5, "items in the machine after the aborted extract");

        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(storage.extract(ItemVariant.of(ModuleCore.DRY_RUBBER.get()), 3, tx), 3L, "items extracted");
            tx.commit();
        }
        helper.assertValueEqual(count(output), 2, "items in the machine after the extract");
        helper.succeed();
    }

    @GameTest
    public void fabricFillsItemTank(GameTestHelper helper) {
        // The feeder sits in a slot, as in another mod's machine
        ContainerItemContext context = ContainerItemContext.ofSingleSlot(new Slot(new ItemStack(ModuleTool.MEAT_FEEDER.get())));
        Storage<FluidVariant> storage = context.find(FluidStorage.ITEM);
        helper.assertTrue(storage != null, "The meat feeder exposes no FluidStorage");

        FluidVariant meat = FluidVariant.of(ModuleCore.MEAT.getSourceFluid().get());
        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(storage.insert(meat, FluidConstants.BUCKET, tx), FluidConstants.BUCKET, "droplets inserted");
            tx.commit();
        }
        helper.assertValueEqual(meatIn(context), 1000, "mB of meat in the feeder");

        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(storage.extract(meat, FluidConstants.BUCKET / 2, tx), FluidConstants.BUCKET / 2, "droplets extracted");
            tx.commit();
        }
        helper.assertValueEqual(meatIn(context), 500, "mB of meat left in the feeder");
        helper.succeed();
    }

    // ------------------------------------------------------------------ IF -> Fabric API

    @GameTest
    public void insertsIntoChest(GameTestHelper helper) {
        helper.setBlock(POS, Blocks.CHEST);
        IItemStorage storage = TransferCompat.itemBlock(helper.getLevel(), helper.absolutePos(POS), Direction.UP);
        helper.assertTrue(storage != null, "No item storage found for the chest");

        helper.assertTrue(storage.insertItem(new ItemStack(Items.DIAMOND, 10), true).isEmpty(), "The simulated insert left a remainder");
        helper.assertValueEqual(count(chest(helper)), 0, "diamonds in the chest after the simulated insert");

        helper.assertTrue(storage.insertItem(new ItemStack(Items.DIAMOND, 10), false).isEmpty(), "The insert left a remainder");
        helper.assertValueEqual(count(chest(helper)), 10, "diamonds in the chest");

        ItemStack extracted = storage.extractItem(0, 4, false);
        helper.assertTrue(extracted.is(Items.DIAMOND), "Extracted " + extracted + " instead of diamonds");
        helper.assertValueEqual(extracted.getCount(), 4, "diamonds extracted");
        helper.assertValueEqual(count(chest(helper)), 6, "diamonds left in the chest");
        helper.succeed();
    }

    @GameTest
    public void fillsCauldron(GameTestHelper helper) {
        helper.setBlock(POS, Blocks.CAULDRON);
        IFluidStorage storage = TransferCompat.fluidBlock(helper.getLevel(), helper.absolutePos(POS), Direction.UP);
        helper.assertTrue(storage != null, "No fluid storage found for the cauldron");

        helper.assertValueEqual(storage.fill(new TitaniumFluidStack(Fluids.WATER, 1000), true), 1000, "mB filled (simulated)");
        helper.assertBlockPresent(Blocks.CAULDRON, POS);

        helper.assertValueEqual(storage.fill(new TitaniumFluidStack(Fluids.WATER, 1000), false), 1000, "mB filled");
        helper.assertBlockState(POS,
                state -> state.is(Blocks.WATER_CAULDRON) && state.getValue(LayeredCauldronBlock.LEVEL) == LayeredCauldronBlock.MAX_FILL_LEVEL,
                state -> Component.literal("Expected a full water cauldron, got " + state));
        helper.succeed();
    }

    @GameTest
    public void readsBucketFluid(GameTestHelper helper) {
        TitaniumFluidStack fluid = TransferCompat.fluidContained(new ItemStack(Items.WATER_BUCKET));
        helper.assertTrue(fluid.is(Fluids.WATER), "Expected water in the bucket, got " + fluid.getFluid());
        helper.assertValueEqual(fluid.getAmount(), 1000, "mB in the bucket");
        helper.assertTrue(TransferCompat.fluidContained(new ItemStack(Items.BUCKET)).isEmpty(), "An empty bucket reports fluid");
        helper.succeed();
    }

    // ------------------------------------------------------------------ helpers

    private static FluidTankComponent<?> tank(GameTestHelper helper, String name) {
        return helper.getBlockEntity(POS, LatexProcessingUnitTile.class).getMultiTankComponent().getTanks().stream()
                .filter(tank -> tank.getName().equals(name)).findFirst().orElseThrow();
    }

    private static InventoryComponent<?> inventory(GameTestHelper helper, String name) {
        return helper.getBlockEntity(POS, LatexProcessingUnitTile.class).getMultiInventoryComponent().getInventoryHandlers().stream()
                .filter(inventory -> inventory.getName().equals(name)).findFirst().orElseThrow();
    }

    private static Container chest(GameTestHelper helper) {
        return helper.getBlockEntity(POS, ChestBlockEntity.class);
    }

    private static int meatIn(ContainerItemContext context) {
        IFluidStorage tank = InfinityItemCapabilities.fluid(context.getItemVariant().toStack());
        return tank == null ? -1 : tank.getFluidInTank(0).getAmount();
    }

    private static int count(IItemStorage storage) {
        int count = 0;
        for (int i = 0; i < storage.getSlots(); i++) count += storage.getStackInSlot(i).getCount();
        return count;
    }

    private static int count(Container container) {
        int count = 0;
        for (int i = 0; i < container.getContainerSize(); i++) count += container.getItem(i).getCount();
        return count;
    }

    private static class Slot extends SingleStackStorage {

        private ItemStack stack;

        private Slot(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        protected ItemStack getStack() {
            return stack;
        }

        @Override
        protected void setStack(ItemStack stack) {
            this.stack = stack;
        }
    }
}
