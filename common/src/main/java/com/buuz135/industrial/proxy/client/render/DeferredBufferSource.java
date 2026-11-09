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

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 26.1 port helper: a {@link MultiBufferSource} that records the (already pose transformed) vertices written by legacy
 * immediate-mode style render code and, on {@link #flush()}, submits them to a {@link SubmitNodeCollector} as custom geometry.
 * Elements the legacy code didn't write (overlay, light, normal) are filled with sane defaults (no overlay, full bright, up),
 * so it can be used with render types that use the full entity vertex format.
 */
public class DeferredBufferSource {

    private final SubmitNodeCollector collector;
    private final Map<RenderType, Recorder> recorders = new LinkedHashMap<>();

    public DeferredBufferSource(SubmitNodeCollector collector) {
        this.collector = collector;
    }

    public SubmitNodeCollector getCollector() {
        return collector;
    }

    public VertexConsumer getBuffer(RenderType renderType) {
        return recorders.computeIfAbsent(renderType, rt -> new Recorder());
    }

    /**
     * Submits every recorded vertex. Positions were already transformed by the caller, so they are replayed with an identity pose.
     */
    public void flush() {
        PoseStack identity = new PoseStack();
        recorders.forEach((renderType, recorder) -> {
            if (recorder.vertices.isEmpty()) return;
            List<Vertex> vertices = new ArrayList<>(recorder.vertices);
            collector.submitCustomGeometry(identity, renderType, (pose, consumer) -> {
                for (Vertex v : vertices) {
                    consumer.addVertex(v.x, v.y, v.z)
                            .setColor(v.color)
                            .setUv(v.u, v.v)
                            .setUv1(v.overlay & 0xFFFF, v.overlay >> 16 & 0xFFFF)
                            .setUv2(v.light & 0xFFFF, v.light >> 16 & 0xFFFF)
                            .setNormal(v.nx, v.ny, v.nz)
                            .setLineWidth(v.lineWidth);
                }
            });
        });
        recorders.clear();
    }

    private static class Vertex {
        float x, y, z;
        int color = -1;
        float u, v;
        int overlay = OverlayTexture.NO_OVERLAY;
        int light = LightCoordsUtil.FULL_BRIGHT;
        float nx = 0, ny = 1, nz = 0;
        float lineWidth = 1;
    }

    private static class Recorder implements VertexConsumer {

        private final List<Vertex> vertices = new ArrayList<>();
        private Vertex current;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            current = new Vertex();
            current.x = x;
            current.y = y;
            current.z = z;
            vertices.add(current);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            if (current != null) current.color = (a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF);
            return this;
        }

        @Override
        public VertexConsumer setColor(int argb) {
            if (current != null) current.color = argb;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            if (current != null) {
                current.u = u;
                current.v = v;
            }
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            if (current != null) current.overlay = (u & 0xFFFF) | (v & 0xFFFF) << 16;
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            if (current != null) current.light = (u & 0xFFFF) | (v & 0xFFFF) << 16;
            return this;
        }

        @Override
        public VertexConsumer setUv3(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            if (current != null) {
                current.nx = x;
                current.ny = y;
                current.nz = z;
            }
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            if (current != null) current.lineWidth = width;
            return this;
        }
    }
}
