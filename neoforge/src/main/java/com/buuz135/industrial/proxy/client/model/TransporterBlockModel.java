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
 * FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE,
 * ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package com.buuz135.industrial.proxy.client.model;

import com.buuz135.industrial.api.transporter.TransporterType;
import com.buuz135.industrial.api.transporter.TransporterTypeFactory;
import com.buuz135.industrial.block.transportstorage.TransporterBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.model.data.ModelData;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 26.1 port: the transporter block model is now a {@link DelegateBlockStateModel} that appends the upgrade model parts
 * (baked as NeoForge standalone models) based on the tile's {@link ModelData}.
 */
public class TransporterBlockModel extends DelegateBlockStateModel {

    public static final Map<Identifier, StandaloneModelKey<BlockStateModelPart>> UPGRADE_MODELS = new HashMap<>();

    public TransporterBlockModel(BlockStateModel previousConveyor) {
        super(previousConveyor);
    }

    /**
     * Registers every transporter type model as a standalone model (replaces the old BakingCompleted manual baking).
     */
    public static void registerStandalone(ModelEvent.RegisterStandalone event) {
        for (TransporterTypeFactory transporterTypeFactory : TransporterTypeFactory.FACTORIES) {
            for (Direction upgradeFacing : transporterTypeFactory.getValidFacings()) {
                for (TransporterTypeFactory.TransporterAction action : TransporterTypeFactory.TransporterAction.values()) {
                    Identifier model = transporterTypeFactory.getModel(upgradeFacing, action);
                    if (UPGRADE_MODELS.containsKey(model)) continue;
                    StandaloneModelKey<BlockStateModelPart> key = new StandaloneModelKey<>(model::toString);
                    UPGRADE_MODELS.put(model, key);
                    event.register(key, SimpleUnbakedStandaloneModel.simpleModelWrapper(model));
                }
            }
        }
    }

    /**
     * Wraps every transporter block state model (replaces the old ModifyBakingResult model swap).
     */
    public static void modifyBakingResult(ModelEvent.ModifyBakingResult event) {
        event.getBakingResult().blockStateModels().replaceAll((state, model) -> state.getBlock() instanceof TransporterBlock ? new TransporterBlockModel(model) : model);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        super.collectParts(level, pos, state, random, parts);
        ModelData extraData = level.getModelData(pos);
        if (extraData != null && extraData.has(TransporterModelData.UPGRADE_PROPERTY)) {
            for (TransporterType upgrade : extraData.get(TransporterModelData.UPGRADE_PROPERTY).getUpgrades().values()) {
                if (upgrade == null)
                    continue;
                try {
                    StandaloneModelKey<BlockStateModelPart> key = UPGRADE_MODELS.get(upgrade.getFactory().getModel(upgrade.getSide(), upgrade.getAction()));
                    if (key == null) continue;
                    BlockStateModelPart part = Minecraft.getInstance().getModelManager().getStandaloneModel(key);
                    if (part != null) parts.add(part);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

}
