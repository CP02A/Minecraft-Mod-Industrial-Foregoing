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

import com.buuz135.industrial.block.generator.tile.MycelialReactorTile;
import com.buuz135.industrial.block.tile.IndustrialAreaWorkingTile;
import com.buuz135.industrial.block.transportstorage.tile.ConveyorTile;
import com.buuz135.industrial.block.transportstorage.tile.TransporterTile;
import com.buuz135.industrial.entity.InfinityLauncherProjectileEntity;
import com.buuz135.industrial.entity.InfinityNukeEntity;
import com.buuz135.industrial.entity.InfinityTridentEntity;
import com.buuz135.industrial.entity.client.InfinityLauncherProjectileArmorLayer;
import com.buuz135.industrial.entity.client.InfinityLauncherProjectileRenderer;
import com.buuz135.industrial.entity.client.InfinityNukeRenderer;
import com.buuz135.industrial.entity.client.InfinityTridentRenderer;
import com.buuz135.industrial.fabric.client.FabricBlockModels;
import com.buuz135.industrial.gui.conveyor.ContainerConveyor;
import com.buuz135.industrial.gui.conveyor.GuiConveyor;
import com.buuz135.industrial.gui.transporter.ContainerTransporter;
import com.buuz135.industrial.gui.transporter.GuiTransporter;
import com.buuz135.industrial.module.ModuleGenerator;
import com.buuz135.industrial.module.ModuleTool;
import com.buuz135.industrial.module.ModuleTransportStorage;
import com.buuz135.industrial.proxy.client.IFClientHooks;
import com.buuz135.industrial.proxy.client.IFClientRegistrations;
import com.buuz135.industrial.proxy.client.IFItemModelHooks;
import com.buuz135.industrial.proxy.client.InfinityDrillOutline;
import com.buuz135.industrial.proxy.client.particle.ParticleVex;
import com.buuz135.industrial.proxy.client.render.FluidConveyorTESR;
import com.buuz135.industrial.proxy.client.render.MycelialReactorTESR;
import com.buuz135.industrial.proxy.client.render.TransporterTESR;
import com.buuz135.industrial.proxy.client.render.WorkingAreaTESR;
import com.buuz135.industrial.utils.IFRecipes;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.particle.v1.ParticleGroupRegistry;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * Fabric client entry point.
 */
public class IndustrialForegoingFabricClient implements ClientModInitializer {

    @Override
    @SuppressWarnings("unchecked")
    public void onInitializeClient() {
        ClientRecipeSynchronizedEvent.EVENT.register((minecraft, recipes) -> IFRecipes.setClientRecipes(recipes.recipes()));
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> IFClientHooks.onClientTickPost());
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> IFClientHooks.onItemTooltip(stack, lines));

        MenuScreens.register((MenuType<ContainerTransporter>) ContainerTransporter.TYPE.get(), GuiTransporter::new);
        MenuScreens.register((MenuType<ContainerConveyor>) ContainerConveyor.TYPE.get(), GuiConveyor::new);

        try {
            KeyMapping.Category.register(IFClientHooks.KEY_CATEGORY.id());
        } catch (IllegalArgumentException alreadyRegistered) {
            // Registered by the key mapping helper
        }
        KeyMappingHelper.registerKeyMapping(IFClientHooks.OPEN_BACKPACK);

        // Data driven item model parts. Fabric has no registration API for these, the vanilla id mappers are widened.
        IFItemModelHooks.registerTints(ItemTintSources.ID_MAPPER::put);
        IFItemModelHooks.registerConditionalProperties(ConditionalItemModelProperties.ID_MAPPER::put);
        IFItemModelHooks.registerItemModels(ItemModels.ID_MAPPER::put);
        ParticleGroupRegistry.register(ParticleVex.RENDER, ParticleVex.Group::new);
        BlockColorRegistry.register(List.of(IFClientRegistrations.CONVEYOR_TINT), ModuleTransportStorage.CONVEYOR.getBlock());
        FabricBlockModels.register();

        IFClientRegistrations.registerLayerDefinitions((layer, definition) -> ModelLayerRegistry.registerModelLayer(layer, definition::get));
        EntityRendererRegistry.register((EntityType<? extends InfinityTridentEntity>) ModuleTool.TRIDENT_ENTITY_TYPE.value(), InfinityTridentRenderer::new);
        EntityRendererRegistry.register((EntityType<? extends InfinityNukeEntity>) ModuleTool.INFINITY_NUKE_ENTITY_TYPE.value(), InfinityNukeRenderer::new);
        EntityRendererRegistry.register((EntityType<? extends InfinityLauncherProjectileEntity>) ModuleTool.INFINITY_LAUNCHER_PROJECTILE_ENTITY_TYPE.value(), InfinityLauncherProjectileRenderer::new);
        for (var machine : IFClientRegistrations.workingAreaMachines()) {
            BlockEntityRendererRegistry.register((BlockEntityType<IndustrialAreaWorkingTile>) machine.type().get(), WorkingAreaTESR::new);
        }
        BlockEntityRendererRegistry.register((BlockEntityType<MycelialReactorTile>) ModuleGenerator.MYCELIAL_REACTOR.type().get(), MycelialReactorTESR::new);
        BlockEntityRendererRegistry.register((BlockEntityType<TransporterTile>) ModuleTransportStorage.TRANSPORTER.type().get(), TransporterTESR::new);
        BlockEntityRendererRegistry.register((BlockEntityType<ConveyorTile>) ModuleTransportStorage.CONVEYOR.type().get(), FluidConveyorTESR::new);
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
                helper.register(new InfinityLauncherProjectileArmorLayer<>(avatarRenderer, context.getModelSet()));
            }
        });

        LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outlineState) -> {
            if (!(Minecraft.getInstance().hitResult instanceof BlockHitResult hitResult)) return true;
            var shapes = InfinityDrillOutline.collect(hitResult);
            if (shapes == null) return true;
            InfinityDrillOutline.submit(shapes, context.submitNodeCollector(), context.poseStack(), context.levelState().cameraRenderState.pos, outlineState.isTranslucent());
            return false;
        });
    }
}
