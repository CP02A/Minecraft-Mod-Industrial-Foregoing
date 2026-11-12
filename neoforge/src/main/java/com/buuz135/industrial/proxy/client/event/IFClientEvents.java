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

package com.buuz135.industrial.proxy.client.event;

import com.buuz135.industrial.proxy.client.InfinityDrillOutline;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import org.apache.commons.lang3.tuple.Pair;

import java.util.List;

public class IFClientEvents {

    @SubscribeEvent
    public void blockOverlayEvent(ExtractBlockOutlineRenderStateEvent event) {
        List<Pair<BlockPos, VoxelShape>> shapes = InfinityDrillOutline.collect(event.getHitResult());
        if (shapes == null) return;
        // Replaces the vanilla outline (the old code cancelled RenderHighlightEvent and drew every block of the area)
        event.addCustomRenderer((renderState, submitNodeCollector, poseStack, levelRenderState) -> {
            InfinityDrillOutline.submit(shapes, submitNodeCollector, poseStack, levelRenderState.cameraRenderState.pos, renderState.isTranslucent());
            return true;
        });
    }

    // TODO(26.1 port): the old RenderPlayerEvent.Pre handler (start using the infinity drill on other players) compared an Item to a
    //  RegistryEntry and therefore never ran; it was dropped instead of being ported to the render-state based RenderPlayerEvent.
}
