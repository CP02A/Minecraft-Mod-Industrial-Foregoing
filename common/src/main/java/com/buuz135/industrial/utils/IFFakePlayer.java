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
package com.buuz135.industrial.utils;

import com.buuz135.industrial.platform.IFServices;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Fake players used by the machines, one per machine owner. The player itself is created by the platform.
 */
public final class IFFakePlayer {

    public static final String NAME = "[IF]";
    private static final Map<String, ServerPlayer> PLAYERS = new HashMap<>();

    private IFFakePlayer() {
    }

    public static void clear() {
        PLAYERS.clear();
    }

    @Nullable
    public static ServerPlayer get(Level level, String uuid) {
        ServerPlayer player = PLAYERS.get(uuid);
        if (player != null && player.level() == level) return player;
        if (level instanceof ServerLevel serverLevel) {
            player = IFServices.PLATFORM.createFakePlayer(serverLevel, new GameProfile(UUID.fromString(uuid), NAME));
            PLAYERS.put(uuid, player);
            return player;
        }
        return null;
    }

    public static boolean isIFFakePlayer(Entity entity) {
        return entity instanceof ServerPlayer player && IFServices.PLATFORM.isFakePlayer(player) && NAME.equals(player.getGameProfile().name());
    }

    public static boolean placeBlock(ServerPlayer player, Level world, BlockPos pos, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return IFServices.PLATFORM.placeItemIntoWorld(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(0, 0, 0), Direction.DOWN, pos, false))) == InteractionResult.SUCCESS;
    }
}
