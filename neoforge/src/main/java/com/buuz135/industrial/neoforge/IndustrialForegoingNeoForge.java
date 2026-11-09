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

import com.buuz135.industrial.IFEvents;
import com.buuz135.industrial.IndustrialForegoing;
import com.buuz135.industrial.item.IFDefaultComponents;
import com.buuz135.industrial.neoforge.platform.NeoForgeIFPlatformHelper;
import com.buuz135.industrial.recipe.provider.IndustrialRecipeProvider;
import com.buuz135.industrial.recipe.provider.IndustrialTagsProvider;
import com.buuz135.industrial.utils.IFRecipes;
import com.buuz135.industrial.utils.Reference;
import com.buuz135.industrial.utils.data.IndustrialModelProvider;
import com.hrznstudio.titanium.datagenerator.loot.TitaniumLootTableProvider;
import com.hrznstudio.titanium.datagenerator.model.BlockItemModelGeneratorProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.util.TriState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.util.Lazy;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.NewRegistryEvent;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * NeoForge entry point: creates the common mod and forwards NeoForge events to {@link IFEvents}.
 */
@Mod(Reference.MOD_ID)
public class IndustrialForegoingNeoForge {

    private static final Lazy<List<Block>> DATAGEN_BLOCKS = Lazy.of(() ->
            BuiltInRegistries.BLOCK
                    .stream()
                    .filter(block -> !block.getClass().equals(LiquidBlock.class))
                    .filter(basicBlock -> Optional.ofNullable(BuiltInRegistries.BLOCK.getKey(basicBlock))
                            .map(Identifier::getNamespace)
                            .filter(Reference.MOD_ID::equalsIgnoreCase)
                            .isPresent())
                    .collect(Collectors.toList())
    );

    public IndustrialForegoingNeoForge(IEventBus modBus) {
        NeoForgeMod.enableMilkFluid();
        new IndustrialForegoing();

        modBus.addListener(NeoForgeCapabilities::register);
        modBus.addListener(NewRegistryEvent.class, NeoForgeIFPlatformHelper::registerQueuedRegistries);
        // Item#verifyComponentsAfterLoad is gone; default components are declared up front instead.
        modBus.addListener(ModifyDefaultComponentsEvent.class, event -> BuiltInRegistries.ITEM.stream()
                .filter(item -> item instanceof IFDefaultComponents)
                .forEach(item -> event.modify(item, (builder, context, modified) -> ((IFDefaultComponents) item).addDefaultComponents(builder))));
        modBus.addListener(GatherDataRegistryEntriesEvent.class, IndustrialForegoingNeoForge::gatherRegistryEntries);
        modBus.addListener(GatherDataEvent.Client.class, IndustrialForegoingNeoForge::gatherData);

        var bus = NeoForge.EVENT_BUS;
        // Recipes are not synced to clients by default; send IF's types so GUIs and JEI can see them.
        bus.addListener(OnDatapackSyncEvent.class, event -> event.sendRecipes(IFRecipes.syncedTypes()));
        bus.addListener(ServerStartingEvent.class, event -> IFEvents.onServerStarting());
        bus.addListener(ServerTickEvent.Pre.class, event -> IFEvents.onServerTickPre());
        bus.addListener(LevelTickEvent.Post.class, event -> IFEvents.onLevelTickPost(event.getLevel()));
        bus.addListener(EntityTickEvent.Pre.class, event -> IFEvents.onEntityTickPre(event.getEntity()));
        bus.addListener(PlayerTickEvent.Post.class, event -> IFEvents.onPlayerTickPost(event.getEntity()));
        bus.addListener(LivingDeathEvent.class, event -> IFEvents.onLivingDeath(event.getEntity(), event.getSource()));
        bus.addListener(ItemEntityPickupEvent.Pre.class, event -> {
            if (!event.getItemEntity().getItem().isEmpty() && IFEvents.onItemPickup(event.getPlayer(), event.getItemEntity())) {
                event.setCanPickup(TriState.FALSE);
            }
        });
        bus.addListener(PlayerXpEvent.PickupXp.class, event -> {
            if (event.getOrb().isAlive() && IFEvents.onXpPickup(event.getEntity(), event.getOrb())) {
                event.setCanceled(true);
            }
        });
        bus.addListener(NeoForgeEvents::onBreakBlock);
        bus.addListener(EntityMountEvent.class, event -> {
            if (event.isMounting() && IFEvents.onEntityMount(event.getEntityMounting())) event.setCanceled(true);
        });
        bus.addListener(PlayerInteractEvent.EntityInteract.class, event -> {
            InteractionResult result = IFEvents.onEntityInteract(event.getEntity(), event.getItemStack(), event.getTarget());
            if (result != null) {
                event.setCanceled(true);
                event.setCancellationResult(result);
            }
        });
    }

    private static void gatherRegistryEntries(GatherDataRegistryEntriesEvent event) {
        // Recipes and loot tables are datapack registries since 26.3.
        event.recipe((recipes, advancements) -> new IndustrialRecipeProvider(recipes, advancements, DATAGEN_BLOCKS))
                .lootTable(TitaniumLootTableProvider.blockEntry(DATAGEN_BLOCKS));
    }

    private static void gatherData(GatherDataEvent.Client event) {
        var blockProvider = new IndustrialTagsProvider.Blocks(event.getGenerator(), event.getWorldLookupProvider(), Reference.MOD_ID);
        event.getGenerator().addProvider(true, blockProvider);
        event.getGenerator().addProvider(true, new IndustrialTagsProvider.Items(event.getGenerator(), event.getWorldLookupProvider(), blockProvider.contentsGetter(), Reference.MOD_ID));
        event.getGenerator().addProvider(true, new BlockItemModelGeneratorProvider(event.getGenerator(), Reference.MOD_ID, DATAGEN_BLOCKS));
        // Blockstates and client item definitions (assets/<ns>/items/*.json) through the vanilla ModelProvider.
        event.getGenerator().addProvider(true, new IndustrialModelProvider(event.getGenerator().getPackOutput(), DATAGEN_BLOCKS));
    }
}
