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
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Every block state and item of IF has a model on Fabric. Catches models that only load on NeoForge (custom NeoForge
 * loaders such as {@code neoforge:fluid_container} or {@code neoforge:obj}), which would render as the missing model.
 * It checks the models the client loaded at startup, without rendering anything.
 */
public class ModelsClientGameTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientTestSupport.enabled("models")) return;
        // Item components (and with them the item model ids) are only bound once a world is loaded
        try (TestSingleplayerContext ignored = context.worldBuilder().create()) {
            checkModels(context);
        }
    }

    private static void checkModels(ClientGameTestContext context) {
        List<String> missing = context.computeOnClient(client -> {
            ModelManager models = client.getModelManager();
            BlockStateModelSet blockModels = models.getBlockStateModelSet();
            List<String> result = new ArrayList<>();
            for (Block block : ClientTestSupport.modBlocks()) {
                for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                    // Fluids and blocks drawn by a block entity renderer have no block model
                    if (state.getRenderShape() == RenderShape.MODEL && blockModels.get(state) == blockModels.missingModel()) {
                        result.add("block state " + state);
                    }
                }
            }
            for (Item item : ClientTestSupport.modItems()) {
                Identifier model = new ItemStack(item).get(DataComponents.ITEM_MODEL);
                if (model == null || models.getItemModel(model) instanceof MissingItemModel) {
                    result.add("item " + BuiltInRegistries.ITEM.getKey(item) + " (model " + model + ")");
                }
            }
            return result;
        });
        if (!missing.isEmpty()) {
            throw new AssertionError(missing.size() + " IF models are missing on Fabric:\n  " + String.join("\n  ", missing));
        }
    }
}
