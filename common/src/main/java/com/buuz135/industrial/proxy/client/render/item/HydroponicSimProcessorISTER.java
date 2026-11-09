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

package com.buuz135.industrial.proxy.client.render.item;

import com.buuz135.industrial.item.HydroponicSimulationProcessorItem;
import com.buuz135.industrial.utils.IFAttachments;
import com.buuz135.industrial.utils.Reference;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * 26.1 port of the old BlockEntityWithoutLevelRenderer: a custom {@link ItemModel} that renders the clean processor model and
 * overlays the simulated crop (half size in the corner, or full size while holding shift in a GUI).
 * <p>
 * Registered as item model type {@link #ID} (see ClientProxy). The item definition
 * {@code assets/industrialforegoing/items/hydroponic_simulation_processor.json} must be
 * {@code {"model": {"type": "industrialforegoing:hydroponic_simulation_processor"}}}.
 */
public class HydroponicSimProcessorISTER implements ItemModel {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "hydroponic_simulation_processor");
    public static final Identifier BASE_MODEL = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "item/clean_hydroponic_simulation_processor");

    private final ItemModel base;

    public HydroponicSimProcessorISTER(ItemModel base) {
        this.base = base;
    }

    @Override
    public void update(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext displayContext, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        boolean shift = Minecraft.getInstance().hasShiftDown();
        boolean gui = displayContext == ItemDisplayContext.GUI;
        state.appendModelIdentityElement(this);
        state.appendModelIdentityElement(shift);
        if (!shift || !gui) {
            base.update(state, stack, resolver, displayContext, level, owner, seed);
        }
        if (stack.has(IFAttachments.HYDROPONIC_SIMULATION_PROCESSOR.get())) {
            var simulation = new HydroponicSimulationProcessorItem.Simulation(stack.get(IFAttachments.HYDROPONIC_SIMULATION_PROCESSOR.get()));
            ItemStack crop = simulation.getCrop();
            if (!crop.isEmpty()) {
                ItemStackRenderState cropState = new ItemStackRenderState();
                resolver.updateForTopItem(cropState, crop, displayContext, level, owner, seed);
                state.appendModelIdentityElement(crop.getItem());
                if (cropState.isAnimated()) state.setAnimated();
                state.newLayer().setupSpecialModel(CropOverlayRenderer.INSTANCE, new CropOverlay(cropState, gui, shift));
            } else if (shift) {
                base.update(state, stack, resolver, displayContext, level, owner, seed);
            }
        }
    }

    public record CropOverlay(ItemStackRenderState crop, boolean gui, boolean shift) {
    }

    public static class CropOverlayRenderer implements SpecialModelRenderer<CropOverlay> {

        public static final CropOverlayRenderer INSTANCE = new CropOverlayRenderer();

        @Override
        public void submit(CropOverlay overlay, PoseStack matrix, SubmitNodeCollector collector, int light, int overlayLight, boolean foil, int outline) {
            if (overlay == null) return;
            matrix.pushPose();
            if (!overlay.shift()) {
                if (overlay.gui()) matrix.translate(0.25, -0.25, 0.01);
                else matrix.translate(0.1, -0.1, 0.001);
                matrix.scale(0.5f, 0.5f, 1);
            }
            overlay.crop().submit(matrix, collector, light, overlayLight, outline);
            matrix.popPose();
        }

        @Override
        public void getExtents(Consumer<Vector3fc> consumer) {
        }

        @Override
        public CropOverlay extractArgument(ItemStack stack) {
            return null;
        }
    }

    public record Unbaked() implements ItemModel.Unbaked {

        public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(new Unbaked());

        private static CuboidItemModelWrapper.Unbaked baseModel() {
            return new CuboidItemModelWrapper.Unbaked(BASE_MODEL, Optional.empty(), List.of());
        }

        @Override
        public MapCodec<? extends ItemModel.Unbaked> type() {
            return MAP_CODEC;
        }

        @Override
        public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transform) {
            return new HydroponicSimProcessorISTER(baseModel().bake(context, transform));
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            baseModel().resolveDependencies(resolver);
        }
    }
}
