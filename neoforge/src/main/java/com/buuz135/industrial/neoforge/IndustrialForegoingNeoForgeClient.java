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
package com.buuz135.industrial.neoforge;

import com.buuz135.industrial.gui.conveyor.ContainerConveyor;
import com.buuz135.industrial.gui.conveyor.GuiConveyor;
import com.buuz135.industrial.gui.transporter.ContainerTransporter;
import com.buuz135.industrial.gui.transporter.GuiTransporter;
import com.buuz135.industrial.proxy.client.ClientProxy;
import com.buuz135.industrial.proxy.client.IFClientHooks;
import com.buuz135.industrial.utils.IFRecipes;
import com.buuz135.industrial.utils.Reference;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * NeoForge client entry point.
 */
@Mod(value = Reference.MOD_ID, dist = Dist.CLIENT)
public class IndustrialForegoingNeoForgeClient {

    @SuppressWarnings("unchecked")
    public IndustrialForegoingNeoForgeClient(IEventBus modBus) {
        modBus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(() -> new ClientProxy().run()));
        modBus.addListener(RegisterMenuScreensEvent.class, event -> {
            event.register((MenuType<ContainerTransporter>) ContainerTransporter.TYPE.get(), GuiTransporter::new);
            event.register((MenuType<ContainerConveyor>) ContainerConveyor.TYPE.get(), GuiConveyor::new);
        });
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            event.registerCategory(IFClientHooks.KEY_CATEGORY);
            event.register(IFClientHooks.OPEN_BACKPACK);
        });
        // Renderers, models, tints and other client registrations.
        ClientProxy.registerModBusEvents();

        var bus = NeoForge.EVENT_BUS;
        bus.addListener(RecipesReceivedEvent.class, event -> IFRecipes.setClientRecipes(event.getRecipeMap()));
        bus.addListener(ClientTickEvent.Post.class, event -> IFClientHooks.onClientTickPost());
        bus.addListener(ItemTooltipEvent.class, event -> IFClientHooks.onItemTooltip(event.getItemStack(), event.getToolTip()));
    }
}
