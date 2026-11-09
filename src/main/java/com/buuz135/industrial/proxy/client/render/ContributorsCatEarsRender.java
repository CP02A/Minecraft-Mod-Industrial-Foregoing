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

import com.buuz135.industrial.proxy.client.ClientProxy;
import com.buuz135.industrial.utils.Reference;
import com.hrznstudio.titanium.reward.storage.ClientRewardStorage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.UUID;

public class ContributorsCatEarsRender extends RenderLayer<AvatarRenderState, PlayerModel> {

    private static final Identifier CAT_EARS = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "cat_ears");

    public ContributorsCatEarsRender(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack stack, SubmitNodeCollector collector, int light, AvatarRenderState state, float netHeadYaw, float headPitch) {
        if (Minecraft.getInstance().level == null) return;
        Entity entity = Minecraft.getInstance().level.getEntity(state.id);
        if (entity == null) return;
        UUID uuid = entity.getUUID();
        if (!ClientRewardStorage.REWARD_STORAGE.getRewards().containsKey(uuid)) return;
        if (!ClientRewardStorage.REWARD_STORAGE.getRewards().get(uuid).getEnabled().containsKey(CAT_EARS))
            return;
        stack.pushPose();
        stack.translate(0, -0.015f, 0);
        if (!state.headEquipment.isEmpty()) stack.translate(0, -0.02f, 0);
        if (state.isCrouching) stack.translate(0, 0.27f, 0);
        String type = ClientRewardStorage.REWARD_STORAGE.getRewards().get(uuid).getEnabled().get(CAT_EARS);
        stack.rotate(Axis.YP.rotationDegrees(90));
        stack.rotate(Axis.XP.rotationDegrees(180));
        stack.rotate(Axis.YN.rotationDegrees(netHeadYaw));
        stack.rotate(Axis.ZN.rotationDegrees(headPitch));
        Calendar calendar = Calendar.getInstance();
        if ((calendar.get(Calendar.MONTH) == Calendar.OCTOBER && type.equalsIgnoreCase("normal")) || type.equalsIgnoreCase("spooky")) {
            spookyScarySkeletons(stack, collector, light);
        } else if ((calendar.get(Calendar.MONTH) == Calendar.DECEMBER && type.equalsIgnoreCase("normal")) || type.equalsIgnoreCase("snowy")) {
            itsSnowyHere(stack, collector, light);
        } else {
            BlockStateModelPart ears = ClientProxy.getEarsModel();
            if (ears != null) {
                collector.submitBlockModel(stack, Sheets.cutoutBlockItemSheet(), List.of(ears), new int[0], light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            }
        }
        stack.popPose();
    }

    private static List<BlockStateModelPart> parts(BlockState state) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(42), parts);
        return parts;
    }

    public void spookyScarySkeletons(PoseStack stack, SubmitNodeCollector collector, int light) {
        List<BlockStateModelPart> pumpkin = parts(Minecraft.getInstance().level.getGameTime() % 200 < 100 ? Blocks.CARVED_PUMPKIN.defaultBlockState() : Blocks.JACK_O_LANTERN.defaultBlockState());
        renderPair(stack, collector, light, pumpkin);
    }

    public void itsSnowyHere(PoseStack stack, SubmitNodeCollector collector, int light) {
        renderPair(stack, collector, light, parts(Blocks.CAKE.defaultBlockState()));
    }

    private void renderPair(PoseStack stack, SubmitNodeCollector collector, int light, List<BlockStateModelPart> model) {
        stack.rotate(Axis.YN.rotationDegrees(90f));
        stack.translate(0.08f, 0.485f, -0.1f);
        stack.scale(2 / 16f, 2 / 16f, 2 / 16f);
        collector.submitBlockModel(stack, Sheets.cutoutBlockItemSheet(), model, new int[0], light, OverlayTexture.NO_OVERLAY, 0);
        stack.translate(-0.08f * 28f, 0f, 0f);
        collector.submitBlockModel(stack, Sheets.cutoutBlockItemSheet(), model, new int[0], light, OverlayTexture.NO_OVERLAY, 0);
    }

}
