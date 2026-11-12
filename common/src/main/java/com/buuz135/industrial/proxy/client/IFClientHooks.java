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

package com.buuz135.industrial.proxy.client;

import com.buuz135.industrial.IndustrialForegoing;
import com.buuz135.industrial.item.infinity.OneThreeFiveHandler;
import com.buuz135.industrial.proxy.client.particle.ParticleVex;
import com.buuz135.industrial.proxy.network.BackpackOpenMessage;
import com.buuz135.industrial.utils.Reference;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Calendar;
import java.util.List;

/**
 * Client game event hooks, called by the loader modules.
 */
public final class IFClientHooks {

    public static final KeyMapping.Category KEY_CATEGORY = new KeyMapping.Category(Identifier.fromNamespaceAndPath(Reference.MOD_ID, "category"));
    // Unbound by default. 26.x uses InputConstants.UNKNOWN (key 0) for unbound keys; -1 crashes KeyMapping#setAll.
    public static final KeyMapping OPEN_BACKPACK = new KeyMapping("key.industrialforegoing.backpack.desc", com.mojang.blaze3d.platform.InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);

    private IFClientHooks() {
    }

    public static void onClientTickPost() {
        tickSpecialParticles();
        if (OPEN_BACKPACK.consumeClick()) {
            IndustrialForegoing.NETWORK.sendToServer(new BackpackOpenMessage(Minecraft.getInstance().hasControlDown()));
        }
    }

    /**
     * Shows the vex particles around the special entities and the players with a special infinity tool.
     */
    private static void tickSpecialParticles() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.level() != null && !minecraft.isPaused() && minecraft.player.level().getGameTime() % 5 == 0) {
            BlockPos pos = minecraft.player.blockPosition();
            AABB area = new AABB(Vec3.atCenterOf(pos.offset(32, 32, 32)), Vec3.atCenterOf(pos.offset(-32, -32, -32)));
            minecraft.player.level().getEntitiesOfClass(LivingEntity.class, area, OneThreeFiveHandler::isSpecial)
                    .forEach(living -> minecraft.particleEngine.add(new ParticleVex(living)));
            minecraft.player.level().getEntitiesOfClass(Player.class, area, player -> OneThreeFiveHandler.SPECIAL_ENTITIES.containsKey(player.getUUID()))
                    .forEach(living -> minecraft.particleEngine.add(new ParticleVex(living)));
        }
        OneThreeFiveHandler.removeExpired();
    }

    public static void onItemTooltip(ItemStack stack, List<Component> tooltip) {
        if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(Reference.MOD_ID)) return;
        if (Calendar.getInstance().get(Calendar.DAY_OF_MONTH) == 1 && Calendar.getInstance().get(Calendar.MONTH) == Calendar.APRIL) {
            tooltip.add(Component.literal(Component.translatable("text.industrialforegoing.proxy.client.alt_f4").getString()).withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
