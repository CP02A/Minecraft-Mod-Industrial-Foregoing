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

package com.buuz135.industrial.proxy.client.render;

import com.buuz135.industrial.block.tile.IndustrialAreaWorkingTile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class WorkingAreaTESR implements BlockEntityRenderer<IndustrialAreaWorkingTile, WorkingAreaTESR.WorkingAreaRenderState> {

    // TODO(26.1 port): was a custom POSITION_COLOR translucent type without depth writes; vanilla debug quads is the closest.
    private static final RenderType AREA_TYPE = RenderTypes.debugQuads();

    public WorkingAreaTESR(BlockEntityRendererProvider.Context p_173540_) {

    }

    @Override
    public WorkingAreaRenderState createRenderState() {
        return new WorkingAreaRenderState();
    }

    @Override
    public void extractRenderState(IndustrialAreaWorkingTile tileEntityIn, WorkingAreaRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(tileEntityIn, state, breakProgress);
        state.showing = tileEntityIn.isShowingArea();
        if (state.showing) {
            BlockPos blockpos = tileEntityIn.getBlockPos();
            state.area = tileEntityIn.getWorkingArea().bounds().inflate(0.001).move(-blockpos.getX(), -blockpos.getY(), -blockpos.getZ());
            state.red = Math.abs(blockpos.getX() % 255);
            state.green = Math.abs(blockpos.getY() % 255);
            state.blue = Math.abs(blockpos.getZ() % 255);
        }
    }

    @Override
    public void submit(WorkingAreaRenderState state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.showing || state.area == null) return;
        AABB area = state.area;
        float lineWidth = Math.max(2.5F, (float) Minecraft.getInstance().getWindow().getWidth() / 1920.0F * 2.5F);
        int lineColor = ARGB.color(127, state.red, state.green, state.blue);
        VoxelShape shape = Shapes.create(area);
        collector.submitCustomGeometry(stack, RenderTypes.lines(), (pose, consumer) -> shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
            Vector3f normal = new Vector3f((float) (x2 - x1), (float) (y2 - y1), (float) (z2 - z1)).normalize();
            consumer.addVertex(pose, (float) x1, (float) y1, (float) z1).setColor(lineColor).setNormal(pose, normal).setLineWidth(lineWidth);
            consumer.addVertex(pose, (float) x2, (float) y2, (float) z2).setColor(lineColor).setNormal(pose, normal).setLineWidth(lineWidth);
        }));
        int faceColor = ARGB.color((int) (0.3F * 255), state.red, state.green, state.blue);
        collector.submitCustomGeometry(stack, AREA_TYPE, (pose, consumer) -> renderFaces(pose.pose(), consumer, area, faceColor));
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    private static void renderFaces(Matrix4f matrix, VertexConsumer buffer, AABB pos, int color) {

        float x1 = (float) pos.minX;
        float x2 = (float) pos.maxX;
        float y1 = (float) pos.minY;
        float y2 = (float) pos.maxY;
        float z1 = (float) pos.minZ;
        float z2 = (float) pos.maxZ;

        buffer.addVertex(matrix, x1, y1, z1).setColor(color);
        buffer.addVertex(matrix, x1, y2, z1).setColor(color);
        buffer.addVertex(matrix, x2, y2, z1).setColor(color);
        buffer.addVertex(matrix, x2, y1, z1).setColor(color);

        buffer.addVertex(matrix, x1, y1, z2).setColor(color);
        buffer.addVertex(matrix, x2, y1, z2).setColor(color);
        buffer.addVertex(matrix, x2, y2, z2).setColor(color);
        buffer.addVertex(matrix, x1, y2, z2).setColor(color);

        buffer.addVertex(matrix, x1, y1, z1).setColor(color);
        buffer.addVertex(matrix, x2, y1, z1).setColor(color);
        buffer.addVertex(matrix, x2, y1, z2).setColor(color);
        buffer.addVertex(matrix, x1, y1, z2).setColor(color);

        buffer.addVertex(matrix, x1, y2, z1).setColor(color);
        buffer.addVertex(matrix, x1, y2, z2).setColor(color);
        buffer.addVertex(matrix, x2, y2, z2).setColor(color);
        buffer.addVertex(matrix, x2, y2, z1).setColor(color);

        buffer.addVertex(matrix, x1, y1, z1).setColor(color);
        buffer.addVertex(matrix, x1, y1, z2).setColor(color);
        buffer.addVertex(matrix, x1, y2, z2).setColor(color);
        buffer.addVertex(matrix, x1, y2, z1).setColor(color);

        buffer.addVertex(matrix, x2, y1, z1).setColor(color);
        buffer.addVertex(matrix, x2, y2, z1).setColor(color);
        buffer.addVertex(matrix, x2, y2, z2).setColor(color);
        buffer.addVertex(matrix, x2, y1, z2).setColor(color);

    }

    // NeoForge extension method
    public AABB getRenderBoundingBox(IndustrialAreaWorkingTile blockEntity) {
        return blockEntity.getWorkingArea().bounds();
    }

    public static class WorkingAreaRenderState extends BlockEntityRenderState {
        public boolean showing;
        public AABB area;
        public int red;
        public int green;
        public int blue;
    }
}
