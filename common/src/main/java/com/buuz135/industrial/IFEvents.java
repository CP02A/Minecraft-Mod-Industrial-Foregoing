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

package com.buuz135.industrial;

import com.buuz135.industrial.block.generator.tile.MycelialReactorTile;
import com.buuz135.industrial.item.infinity.OneThreeFiveHandler;
import com.buuz135.industrial.item.infinity.item.ItemInfinityBackpack;
import com.buuz135.industrial.item.infinity.item.ItemInfinitySaw;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.module.ModuleMisc;
import com.buuz135.industrial.proxy.event.FakePlayerRideEntityHandler;
import com.buuz135.industrial.proxy.event.MobImprisonmentTamableEntitiesHandler;
import com.buuz135.industrial.utils.IFFakePlayer;
import com.buuz135.industrial.utils.explosion.ExplosionTickHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * All game event hooks of Industrial Foregoing. The loader modules call these from their own event listeners or
 * mixins; the logic lives here so it is shared between loaders.
 */
public final class IFEvents {

    private IFEvents() {
    }

    public static void onServerStarting() {
        IFFakePlayer.clear();
    }

    public static void onServerTickPre() {
        ExplosionTickHandler.serverTick();
    }

    public static void onLevelTickPost(Level level) {
        MycelialReactorTile.onLevelTickPost(level);
        ModuleCore.onLevelTickPost(level);
    }

    public static void onEntityTickPre(Entity entity) {
        ModuleMisc.onEntityTickPre(entity);
    }

    public static void onPlayerTickPost(Player player) {
        OneThreeFiveHandler.onPlayerTick(player);
    }

    public static void onLivingDeath(LivingEntity entity, DamageSource source) {
        OneThreeFiveHandler.onEntityKill(entity, source);
    }

    /**
     * @return true to cancel the pickup
     */
    public static boolean onItemPickup(Player player, ItemEntity itemEntity) {
        return ItemInfinityBackpack.onItemPickup(player, itemEntity);
    }

    /**
     * @return true to cancel the pickup
     */
    public static boolean onXpPickup(Player player, ExperienceOrb orb) {
        return ItemInfinityBackpack.onXpPickup(player, orb);
    }

    /**
     * @return true to cancel the block break
     */
    public static boolean onBreakBlock(Player player, Level level, BlockPos pos, BlockState state) {
        return ItemInfinitySaw.onBreakBlock(player, level, pos, state);
    }

    /**
     * @return true to cancel the mount
     */
    public static boolean onEntityMount(Entity mounting) {
        return FakePlayerRideEntityHandler.onEntityMount(mounting);
    }

    /**
     * Player right clicking an entity, before the entity handles the interaction.
     *
     * @return the result to cancel the interaction with, or null to let it continue
     */
    @Nullable
    public static InteractionResult onEntityInteract(Player player, ItemStack stack, Entity target) {
        return MobImprisonmentTamableEntitiesHandler.onEntityInteract(player, stack, target);
    }
}
