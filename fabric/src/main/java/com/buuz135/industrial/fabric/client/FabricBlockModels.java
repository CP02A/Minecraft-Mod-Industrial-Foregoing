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
package com.buuz135.industrial.fabric.client;

import com.buuz135.industrial.api.conveyor.ConveyorUpgrade;
import com.buuz135.industrial.api.conveyor.ConveyorUpgradeFactory;
import com.buuz135.industrial.api.transporter.TransporterType;
import com.buuz135.industrial.api.transporter.TransporterTypeFactory;
import com.buuz135.industrial.block.transportstorage.ConveyorBlock;
import com.buuz135.industrial.block.transportstorage.TransporterBlock;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Predicate;

/**
 * Conveyor and transporter block models: the block model plus the models of the upgrades of each side, read from the
 * render data of the tile (see FabricConveyorTile and FabricTransporterTile). The NeoForge module does the same with
 * model data.
 */
public final class FabricBlockModels {

    private static final Map<Identifier, ExtraModelKey<BlockStateModel>> UPGRADE_MODELS = new ConcurrentHashMap<>();

    private FabricBlockModels() {
    }

    public static void register() {
        ModelLoadingPlugin.register(context -> {
            // Several upgrade sides share a model, each one is added once per model loading
            java.util.Set<Identifier> added = new java.util.HashSet<>();
            for (ConveyorUpgradeFactory factory : ConveyorUpgradeFactory.FACTORIES) {
                for (Direction upgradeFacing : factory.getValidFacings()) {
                    for (Direction conveyorFacing : ConveyorBlock.FACING.getPossibleValues()) {
                        addModel(context, added, factory.getModel(upgradeFacing, conveyorFacing));
                    }
                }
            }
            for (TransporterTypeFactory factory : TransporterTypeFactory.FACTORIES) {
                for (Direction upgradeFacing : factory.getValidFacings()) {
                    for (TransporterTypeFactory.TransporterAction action : TransporterTypeFactory.TransporterAction.values()) {
                        addModel(context, added, factory.getModel(upgradeFacing, action));
                    }
                }
            }
            context.modifyBlockModelAfterBake().register((model, modelContext) -> {
                if (modelContext.state().getBlock() instanceof ConveyorBlock) return new UpgradePartsModel(model, FabricBlockModels::conveyorParts);
                if (modelContext.state().getBlock() instanceof TransporterBlock) return new UpgradePartsModel(model, FabricBlockModels::transporterParts);
                return model;
            });
        });
    }

    private static void addModel(ModelLoadingPlugin.Context context, java.util.Set<Identifier> added, Identifier model) {
        if (!added.add(model)) return;
        ExtraModelKey<BlockStateModel> key = UPGRADE_MODELS.computeIfAbsent(model, id -> ExtraModelKey.create(id::toString));
        context.addModel(key, SimpleUnbakedExtraModel.blockStateModel(model));
    }

    @Nullable
    private static BlockStateModel getModel(Identifier model) {
        ExtraModelKey<BlockStateModel> key = UPGRADE_MODELS.get(model);
        return key == null ? null : Minecraft.getInstance().getModelManager().getModel(key);
    }

    private static List<BlockStateModel> conveyorParts(Object renderData, BlockState state) {
        List<BlockStateModel> parts = new ArrayList<>();
        if (renderData instanceof Map<?, ?> upgrades) {
            for (Object value : upgrades.values()) {
                if (value instanceof ConveyorUpgrade upgrade) {
                    BlockStateModel part = getModel(upgrade.getFactory().getModel(upgrade.getSide(), state.getValue(ConveyorBlock.FACING)));
                    if (part != null) parts.add(part);
                }
            }
        }
        return parts;
    }

    private static List<BlockStateModel> transporterParts(Object renderData, BlockState state) {
        List<BlockStateModel> parts = new ArrayList<>();
        if (renderData instanceof Map<?, ?> types) {
            for (Object value : types.values()) {
                if (value instanceof TransporterType type) {
                    BlockStateModel part = getModel(type.getFactory().getModel(type.getSide(), type.getAction()));
                    if (part != null) parts.add(part);
                }
            }
        }
        return parts;
    }

    private static class UpgradePartsModel extends WrapperBlockStateModel {

        private final BiFunction<Object, BlockState, List<BlockStateModel>> parts;

        private UpgradePartsModel(BlockStateModel wrapped, BiFunction<Object, BlockState, List<BlockStateModel>> parts) {
            super(wrapped);
            this.parts = parts;
        }

        @Override
        public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<Direction> cullTest) {
            super.emitQuads(emitter, level, pos, state, random, cullTest);
            for (BlockStateModel part : parts.apply(level.getBlockEntityRenderData(pos), state)) {
                part.emitQuads(emitter, level, pos, state, random, cullTest);
            }
        }

        @Override
        public @Nullable Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
            // The geometry depends on the upgrades of the tile
            return null;
        }
    }
}
