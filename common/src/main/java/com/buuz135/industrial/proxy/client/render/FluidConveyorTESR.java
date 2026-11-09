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

import com.buuz135.industrial.block.transportstorage.ConveyorBlock;
import com.buuz135.industrial.block.transportstorage.tile.ConveyorTile;
import com.buuz135.industrial.utils.FluidUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import com.hrznstudio.titanium.fluid.TitaniumFluidStack;
import org.joml.Matrix4f;

public class FluidConveyorTESR implements BlockEntityRenderer<ConveyorTile, FluidConveyorTESR.FluidConveyorRenderState> {

    // TODO(26.1 port): used to bind the raw fluid texture png in a custom no-cull POSITION_TEX_COLOR type and animate the UVs by hand;
    //  now the (atlas-animated) fluid sprites are drawn through the vanilla translucent entity type on the block atlas.
    public static final RenderType TYPE = RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);

    public FluidConveyorTESR(BlockEntityRendererProvider.Context p_173540_) {
    }

    @Override
    public FluidConveyorRenderState createRenderState() {
        return new FluidConveyorRenderState();
    }

    @Override
    public void extractRenderState(ConveyorTile te, FluidConveyorRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(te, state, breakProgress);
        state.fluid = te.getTank().getFluidAmount() > 0 ? te.getTank().getFluid().copy() : TitaniumFluidStack.EMPTY;
        if (state.fluid.isEmpty() || te.getLevel() == null) return;
        Direction facing = te.getFacing();
        state.facing = facing;
        BlockEntity prev = te.getLevel().getBlockEntity(te.getBlockPos().relative(facing.getOpposite()));
        state.renderPrev = !(prev instanceof ConveyorTile) || ((ConveyorTile) prev).getTank().getFluidAmount() <= 0;
        BlockEntity next = te.getLevel().getBlockEntity(te.getBlockPos().relative(facing));
        state.renderNext = !(next instanceof ConveyorTile) || ((ConveyorTile) next).getTank().getFluidAmount() <= 0;
    }

    @Override
    public void submit(FluidConveyorRenderState state, PoseStack matrixStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.fluid.isEmpty()) return;
        matrixStack.pushPose();
        Direction facing = state.facing;
        if (facing == Direction.NORTH) {
            matrixStack.translate(1, 0, 1);
            matrixStack.rotate(Axis.YP.rotationDegrees(180));
        }
        if (facing == Direction.EAST) {
            matrixStack.translate(0, 0, 1);
            matrixStack.rotate(Axis.YP.rotationDegrees(90));
        }
        if (facing == Direction.WEST) {
            matrixStack.translate(1, 0, 0);
            matrixStack.rotate(Axis.YN.rotationDegrees(90));
        }
        TitaniumFluidStack fluid = state.fluid;
        TextureAtlasSprite flow = FluidUtils.getFlowingSprite(fluid.getFluid());
        TextureAtlasSprite still = FluidUtils.getStillSprite(fluid.getFluid());
        int color = FluidUtils.getTint(fluid);
        int light = state.lightCoords;
        boolean renderPrev = state.renderPrev;
        boolean renderNext = state.renderNext;
        collector.submitCustomGeometry(matrixStack, TYPE, (pose, buffer) -> {
            float posY = 2 / 16f - 1 / 32f;
            float right = 1 / 16f;
            float left = 15 / 16f;
            ConveyorBlock.EnumSides sides = ConveyorBlock.EnumSides.NONE;
            if (sides == ConveyorBlock.EnumSides.BOTH || sides == ConveyorBlock.EnumSides.RIGHT) right = 0;
            if (sides == ConveyorBlock.EnumSides.BOTH || sides == ConveyorBlock.EnumSides.LEFT) left = 1;
            Matrix4f matrix = pose.pose();

            float fu0 = flow.getU0();
            float fu1 = flow.getU(0.5f);
            float fv0 = flow.getV0();
            float fv1 = flow.getV(0.5f);
            vertex(buffer, matrix, left, posY, 0, fu0, fv0, color, light);
            vertex(buffer, matrix, right, posY, 0, fu1, fv0, color, light);
            vertex(buffer, matrix, right, posY, 1, fu1, fv1, color, light);
            vertex(buffer, matrix, left, posY, 1, fu0, fv1, color, light);

            float su0 = still.getU0();
            float su1 = still.getU1();
            float sv0 = still.getV(15 / 16f);
            float sv1 = still.getV1();
            if (renderPrev) {
                vertex(buffer, matrix, right, posY, 0, su0, sv0, color, light);
                vertex(buffer, matrix, left, posY, 0, su1, sv0, color, light);
                vertex(buffer, matrix, left, 1 / 16f, 0, su1, sv1, color, light);
                vertex(buffer, matrix, right, 1 / 16f, 0, su0, sv1, color, light);
            }
            if (renderNext) {
                vertex(buffer, matrix, left, posY, 1, su1, sv0, color, light);
                vertex(buffer, matrix, right, posY, 1, su0, sv0, color, light);
                vertex(buffer, matrix, right, 1 / 16f, 1, su0, sv1, color, light);
                vertex(buffer, matrix, left, 1 / 16f, 1, su1, sv1, color, light);
            }
        });
        matrixStack.popPose();
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, float x, float y, float z, float u, float v, int color, int light) {
        buffer.addVertex(matrix, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 1, 0);
    }

    public static class FluidConveyorRenderState extends BlockEntityRenderState {
        public TitaniumFluidStack fluid = TitaniumFluidStack.EMPTY;
        public Direction facing = Direction.NORTH;
        public boolean renderPrev;
        public boolean renderNext;
    }
}
