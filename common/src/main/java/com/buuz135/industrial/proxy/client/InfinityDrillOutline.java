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

import com.buuz135.industrial.item.infinity.InfinityTier;
import com.buuz135.industrial.item.infinity.item.ItemInfinityDrill;
import com.buuz135.industrial.module.ModuleTool;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Block outline of the infinity drill: the outline of every block the drill would break, instead of the vanilla
 * outline of the targeted block. The loader modules call it from their outline events.
 */
public final class InfinityDrillOutline {

    private InfinityDrillOutline() {
    }

    /**
     * @return the shapes of the blocks the drill would break, or null if the player doesn't hold the drill
     */
    @Nullable
    public static List<Pair<BlockPos, VoxelShape>> collect(BlockHitResult hitResult) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !minecraft.player.getMainHandItem().getItem().equals(ModuleTool.INFINITY_DRILL.get())) return null;
        ItemStack hand = minecraft.player.getMainHandItem();
        ItemInfinityDrill drill = (ItemInfinityDrill) ModuleTool.INFINITY_DRILL.get();
        InfinityTier tier = drill.getSelectedTier(hand);
        Level world = minecraft.player.level();
        Pair<BlockPos, BlockPos> area = drill.getArea(hitResult.getBlockPos(), hitResult.getDirection(), tier, false);
        List<Pair<BlockPos, VoxelShape>> shapes = new ArrayList<>();
        BlockPos.betweenClosed(area.getLeft(), area.getRight()).forEach(blockPos -> {
            VoxelShape shape = world.getBlockState(blockPos).getShape(world, blockPos);
            if (shape != null && !shape.isEmpty() && !world.isEmptyBlock(blockPos) && world.getBlockState(blockPos).getDestroySpeed(world, blockPos) >= 0 && !(world.getBlockState(blockPos).getBlock() instanceof LiquidBlock)) {
                shapes.add(Pair.of(blockPos.immutable(), shape));
            }
        });
        return shapes;
    }

    public static void submit(List<Pair<BlockPos, VoxelShape>> shapes, SubmitNodeCollector collector, PoseStack poseStack, Vec3 cameraPos, boolean translucent) {
        float lineWidth = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
        for (Pair<BlockPos, VoxelShape> pair : shapes) {
            BlockPos blockPos = pair.getLeft();
            poseStack.pushPose();
            poseStack.translate(blockPos.getX() - cameraPos.x, blockPos.getY() - cameraPos.y, blockPos.getZ() - cameraPos.z);
            collector.submitShapeOutline(poseStack, pair.getRight(), RenderTypes.linesTranslucent(), 0x59000000, lineWidth, translucent);
            poseStack.popPose();
        }
    }
}
