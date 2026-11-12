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
package com.buuz135.industrial.fabric;

import com.buuz135.industrial.IFEvents;
import com.buuz135.industrial.IndustrialForegoing;
import com.buuz135.industrial.fabric.platform.FabricIFPlatformHelper;
import com.buuz135.industrial.item.IFDefaultComponents;
import com.buuz135.industrial.item.IFEnchantable;
import com.buuz135.industrial.utils.Reference;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.item.v1.EnchantmentEvents;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;

/**
 * Fabric entry point: creates the common mod and forwards Fabric events to {@link IFEvents}. The hooks without a
 * Fabric event are called from the mixins in {@code com.buuz135.industrial.fabric.mixin}.
 */
public class IndustrialForegoingFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        new IndustrialForegoing();

        FabricStorageRegistration.register();
        // Item#verifyComponentsAfterLoad is gone; default components are declared up front instead.
        DefaultItemComponentEvents.MODIFY.register(context -> BuiltInRegistries.ITEM.stream()
                .filter(item -> item instanceof IFDefaultComponents)
                .forEach(item -> context.modify(item, builder -> ((IFDefaultComponents) item).addDefaultComponents(builder))));
        EnchantmentEvents.ALLOW_ENCHANTING.register((enchantment, stack, context) ->
                stack.getItem() instanceof IFEnchantable enchantable ? TriState.of(enchantable.supportsEnchantment(stack, enchantment)) : TriState.DEFAULT);
        // Recipes are not synced to clients by default; send IF's recipes so GUIs and JEI can see them.
        BuiltInRegistries.RECIPE_SERIALIZER.entrySet().stream()
                .filter(entry -> entry.getKey().identifier().getNamespace().equals(Reference.MOD_ID))
                .forEach(entry -> RecipeSynchronization.synchronizeRecipeSerializer(entry.getValue()));

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            FabricIFPlatformHelper.setServer(server);
            IFEvents.onServerStarting();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> FabricIFPlatformHelper.setServer(null));
        ServerTickEvents.START_SERVER_TICK.register(server -> IFEvents.onServerTickPre());
        ServerTickEvents.END_LEVEL_TICK.register(IFEvents::onLevelTickPost);
        ServerLivingEntityEvents.AFTER_DEATH.register(IFEvents::onLivingDeath);
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> !IFEvents.onBreakBlock(player, level, pos, state));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            InteractionResult result = IFEvents.onEntityInteract(player, player.getItemInHand(hand), entity);
            return result == null ? InteractionResult.PASS : result;
        });
    }
}
