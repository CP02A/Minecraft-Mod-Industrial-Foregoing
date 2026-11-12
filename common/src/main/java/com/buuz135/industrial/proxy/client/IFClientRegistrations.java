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
package com.buuz135.industrial.proxy.client;

import com.buuz135.industrial.block.transportstorage.tile.ConveyorTile;
import com.buuz135.industrial.entity.client.InfinityLauncherProjectileModel;
import com.buuz135.industrial.entity.client.InfinityLauncherProjectileRenderer;
import com.buuz135.industrial.entity.client.InfinityNukeModel;
import com.buuz135.industrial.entity.client.InfinityNukeModelArmed;
import com.buuz135.industrial.entity.client.InfinityNukeRenderer;
import com.buuz135.industrial.entity.client.InfinityTridentModel;
import com.buuz135.industrial.entity.client.InfinityTridentRenderer;
import com.buuz135.industrial.module.ModuleAgricultureHusbandry;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.module.ModuleMisc;
import com.buuz135.industrial.module.ModuleResourceProduction;
import com.hrznstudio.titanium.module.BlockWithTile;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Client registrations shared by the loader modules, which register them with their own APIs.
 */
public final class IFClientRegistrations {

    /**
     * Tints the conveyor with the color of its tile.
     */
    public static final BlockTintSource CONVEYOR_TINT = new BlockTintSource() {
        @Override
        public int color(BlockState state) {
            return 0xFFFFFFFF;
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof ConveyorTile conveyorTile) {
                return conveyorTile.getColor();
            }
            return 0xFFFFFFFF;
        }
    };

    private IFClientRegistrations() {
    }

    /**
     * @return the machines whose working area is rendered by {@link com.buuz135.industrial.proxy.client.render.WorkingAreaTESR}
     */
    public static List<BlockWithTile> workingAreaMachines() {
        return List.of(ModuleCore.FLUID_EXTRACTOR, ModuleAgricultureHusbandry.PLANT_GATHERER, ModuleAgricultureHusbandry.PLANT_SOWER,
                ModuleAgricultureHusbandry.SEWER, ModuleAgricultureHusbandry.PLANT_FERTILIZER, ModuleAgricultureHusbandry.SLAUGHTER_FACTORY,
                ModuleAgricultureHusbandry.ANIMAL_RANCHER, ModuleAgricultureHusbandry.ANIMAL_FEEDER, ModuleAgricultureHusbandry.ANIMAL_BABY_SEPARATOR,
                ModuleAgricultureHusbandry.MOB_CRUSHER, ModuleAgricultureHusbandry.WITHER_BUILDER, ModuleMisc.STASIS_CHAMBER,
                ModuleResourceProduction.LASER_DRILL, ModuleAgricultureHusbandry.MOB_DUPLICATOR, ModuleMisc.MOB_DETECTOR);
    }

    public static void registerLayerDefinitions(BiConsumer<ModelLayerLocation, Supplier<LayerDefinition>> register) {
        register.accept(InfinityTridentRenderer.TRIDENT_LAYER, InfinityTridentModel::createBodyLayer);
        register.accept(InfinityNukeRenderer.NUKE_LAYER, InfinityNukeModel::createBodyLayer);
        register.accept(InfinityNukeRenderer.NUKE_ARMED_LAYER, () -> InfinityNukeModelArmed.createBodyLayer(new CubeDeformation(0f)));
        register.accept(InfinityNukeRenderer.NUKE_ARMED_BIG_LAYER, () -> InfinityNukeModelArmed.createBodyLayer(new CubeDeformation(0.2f)));
        register.accept(InfinityLauncherProjectileRenderer.PROJECTILE_LAYER, InfinityLauncherProjectileModel::createBodyLayer);
    }
}
