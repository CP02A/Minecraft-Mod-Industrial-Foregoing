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

import com.buuz135.industrial.api.transporter.TransporterType;
import com.buuz135.industrial.api.transporter.TransporterTypeFactory;
import com.buuz135.industrial.block.transportstorage.tile.TransporterTile;
import com.buuz135.industrial.block.transportstorage.transporter.TransporterItemType;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;

public class TransporterTESR implements BlockEntityRenderer<TransporterTile, TransporterTESR.TransporterRenderState> {

    public static Identifier TEXTURE = Identifier.fromNamespaceAndPath("industrialforegoing", "textures/block/transporters/particle.png");

    // TODO(26.1 port): was a custom POSITION_TEX_COLOR type with ONE/ONE additive blending; vanilla "eyes" (additive, full bright,
    //  no depth write) is the closest built-in equivalent. Vertices written to it go through DeferredBufferSource, which fills the
    //  missing entity vertex elements.
    public static RenderType TYPE = RenderTypes.eyes(TEXTURE);

    private static Quaternionf currentCameraOrientation = new Quaternionf();

    public TransporterTESR(BlockEntityRendererProvider.Context context) {
    }

    /**
     * Replacement for EntityRenderDispatcher#cameraOrientation() (removed) for use inside TransporterType#renderTransfer.
     */
    public static Quaternionf cameraOrientation() {
        return currentCameraOrientation;
    }

    /**
     * Replacement for ItemRenderer#renderStatic (removed) for use inside TransporterType#renderTransfer: the buffer passed to
     * renderTransfer is a {@link DeferredBufferSource}, which gives access to the frame's SubmitNodeCollector.
     */
    public static void renderItem(ItemStack stack, ItemDisplayContext displayContext, int light, int overlay, PoseStack poseStack, MultiBufferSource buffer, Level level) {
        if (!(buffer instanceof DeferredBufferSource deferred)) return;
        ItemStackRenderState state = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(state, stack, displayContext, level, null, 0);
        state.submit(poseStack, deferred.getCollector(), light, overlay, 0);
    }

    public static Vector3f getPath(Direction from, Direction to, double step, float partialTicks) {
        float totalSteps = 5f;
        if (from.getOpposite() == to) {
            totalSteps = 7f;
            Vec3 vector3d = new Vec3(to.step().x() / totalSteps * step, to.step().y() / totalSteps * step, to.step().z() / totalSteps * step);
            if (from.getAxis() == Direction.Axis.X) {
                vector3d = vector3d.add(0, 0.5, 0.5);
                if (from.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
                    vector3d = vector3d.add(1, 0, 0);
                }
            }
            if (from.getAxis() == Direction.Axis.Z) {
                vector3d = vector3d.add(0.5, 0.5, 0);
                if (from.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
                    vector3d = vector3d.add(0, 0, 1);
                }
            }
            if (from.getAxis() == Direction.Axis.Y) {
                vector3d = vector3d.add(0.5, 0, 0.5);
                if (from.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
                    vector3d = vector3d.add(0, 1, 0);
                }
            }
            float divideSecond = -0.22f;
            vector3d = vector3d.add(from.step().x() * divideSecond, from.step().y() * divideSecond, from.step().z() * divideSecond);
            return new Vector3f((float) vector3d.x, (float) vector3d.y, (float) vector3d.z);
        }
        Vector3f vsrc = from.step();
        Vector3f vdst = to.step();
        Vector3f a = new Vector3f(vsrc);
        a.mul(5 / 16f);
        Vector3f b = new Vector3f(vdst);
        b.mul(6 / 16f);
        Vector3f c = new Vector3f(vsrc);
        c.mul(3 / 16f);
        float sind = -Mth.sin((float) ((step / totalSteps) * Math.PI / 2f));
        float cosd = -Mth.cos((float) ((step / totalSteps) * Math.PI / 2f));
        a.mul(sind);
        b.mul(cosd);
        a.add(b);
        a.add(c);
        float divide = 2.5f;
        a.add(vdst.x() / divide, vdst.y() / divide, vdst.z() / divide);
        a.add(0.5f, 0.5f, 0.5f);
        float divideSecond = 0.15f;
        a.add(vsrc.x() * divideSecond, vsrc.y() * divideSecond, vsrc.z() * divideSecond);
        return a;
    }

    @Override
    public TransporterRenderState createRenderState() {
        return new TransporterRenderState();
    }

    @Override
    public void extractRenderState(TransporterTile tile, TransporterRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(tile, state, breakProgress);
        // TODO(26.1 port): the transfer animation reads the live transporter queues at submit time instead of copying them into the
        //  render state (TransporterType#renderTransfer still takes the tile data directly).
        state.tile = tile;
        state.partialTicks = partialTicks;
    }

    @Override
    public void submit(TransporterRenderState state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        TransporterTile tile = state.tile;
        if (tile == null || tile.getLevel() == null) return;
        if (camera.orientation != null) currentCameraOrientation = camera.orientation;
        float partialTicks = state.partialTicks;
        int combinedOverlayIn = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
        DeferredBufferSource buffer = new DeferredBufferSource(collector);
        Map<Direction, TransporterType> transporters = tile.getTransporterTypeMap();
        for (Direction direction : transporters.keySet()) {
            if (transporters.get(direction).getAction() == TransporterTypeFactory.TransporterAction.EXTRACT) {
                for (Direction other : transporters.keySet()) {
                    if (direction == other || !transporters.get(direction).getFactory().getName().equals(transporters.get(other).getFactory().getName()) || transporters.get(other).getAction() == TransporterTypeFactory.TransporterAction.EXTRACT)
                        continue;
                    for (int i = -1; i < TransporterItemType.QUEUE_SIZE; ++i) {
                        stack.pushPose();
                        Vector3f pos = getPath(direction, other, i + partialTicks, partialTicks);
                        stack.translate(pos.x(), pos.y(), pos.z());
                        transporters.get(other).renderTransfer(pos, direction, i + 1, stack, combinedOverlayIn, buffer, partialTicks, tile.getLevel());
                        stack.popPose();
                    }
                }
            }
        }
        buffer.flush();
    }

    public static class TransporterRenderState extends BlockEntityRenderState {
        public TransporterTile tile;
        public float partialTicks;
    }
}
