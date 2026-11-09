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
package com.buuz135.industrial.neoforge.platform;

import com.buuz135.industrial.block.transportstorage.tile.ConveyorTile;
import com.buuz135.industrial.block.transportstorage.tile.TransporterTile;
import com.buuz135.industrial.neoforge.tile.NeoForgeConveyorTile;
import com.buuz135.industrial.neoforge.tile.NeoForgeTransporterTile;
import com.buuz135.industrial.platform.IFPlatformHelper;
import com.buuz135.industrial.recipe.RecipeCondition;
import com.buuz135.industrial.utils.CustomRarity;
import com.buuz135.industrial.utils.IFRarity;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.IShearable;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.SpecialPlantable;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.common.conditions.RegisteredCondition;
import net.neoforged.neoforge.common.conditions.TagEmptyCondition;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.neoforged.neoforgespi.language.IModInfo;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

public class NeoForgeIFPlatformHelper implements IFPlatformHelper {

    private static final List<Registry<?>> QUEUED_REGISTRIES = new ArrayList<>();

    /**
     * Registers the registries created through {@link #createRegistry(ResourceKey)}.
     */
    public static void registerQueuedRegistries(NewRegistryEvent event) {
        QUEUED_REGISTRIES.forEach(event::register);
    }

    @Override
    public @Nullable MinecraftServer getCurrentServer() {
        return ServerLifecycleHooks.getCurrentServer();
    }

    @Override
    public List<String> getModNamesByAuthor(String author) {
        return ModList.get().getMods().stream()
                .filter(info -> info.getConfig().getConfigElement("authors").orElse("").toString().contains(author))
                .map(IModInfo::getDisplayName).toList();
    }

    @Override
    public <T> Registry<T> createRegistry(ResourceKey<Registry<T>> key) {
        Registry<T> registry = new RegistryBuilder<>(key).create();
        QUEUED_REGISTRIES.add(registry);
        return registry;
    }

    @Override
    public ServerPlayer createFakePlayer(ServerLevel level, GameProfile profile) {
        return new FakePlayer(level, profile);
    }

    @Override
    public boolean isFakePlayer(Entity entity) {
        return entity instanceof FakePlayer;
    }

    @Override
    public boolean canBreakBlock(Level level, BlockPos pos, Player player) {
        BreakBlockEvent event = new BreakBlockEvent(level, pos, level.getBlockState(pos), player);
        NeoForge.EVENT_BUS.post(event);
        return !event.isCanceled();
    }

    @Override
    public InteractionResult placeItemIntoWorld(UseOnContext context) {
        return CommonHooks.onPlaceItemIntoWorld(context);
    }

    @Override
    public Rarity getRarity(IFRarity rarity) {
        return switch (rarity) {
            case PITY -> CustomRarity.PITY.getValue();
            case SIMPLE -> CustomRarity.SIMPLE.getValue();
            case ADVANCED -> CustomRarity.ADVANCED.getValue();
            case SUPREME -> CustomRarity.SUPREME.getValue();
        };
    }

    @Override
    public CompoundTag getPersistentData(Entity entity) {
        return entity.getPersistentData();
    }

    @Override
    public List<ItemEntity> captureDrops(LivingEntity entity, DamageSource source, Runnable dropAction) {
        Collection<ItemEntity> previous = entity.captureDrops(new ArrayList<>());
        List<ItemEntity> drops = new ArrayList<>();
        try {
            dropAction.run();
        } finally {
            Collection<ItemEntity> captured = entity.captureDrops(previous);
            if (captured != null) drops.addAll(captured);
        }
        if (CommonHooks.onLivingDrops(entity, source, drops, true)) {
            return new ArrayList<>();
        }
        return drops;
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return stack.supportsEnchantment(enchantment);
    }

    @Override
    public boolean isSpecialPlantable(ItemStack stack) {
        return stack.getItem() instanceof SpecialPlantable;
    }

    @Override
    public boolean trySpecialPlant(ItemStack stack, Level level, BlockPos pos, @Nullable Direction direction) {
        if (stack.getItem() instanceof SpecialPlantable plantable && plantable.canPlacePlantAtPosition(stack, level, pos, direction)) {
            plantable.spawnPlantAtPosition(stack, level, pos, direction);
            return true;
        }
        return false;
    }

    @Override
    public @Nullable List<ItemStack> tryShear(Entity entity, Player player, ItemStack shears) {
        if (entity instanceof IShearable shearable && shearable.isShearable(player, shears, entity.level(), entity.blockPosition())) {
            return shearable.onSheared(player, shears, entity.level(), entity.blockPosition());
        }
        return null;
    }

    @Override
    public BlockEntityType.BlockEntitySupplier<ConveyorTile> conveyorTileFactory() {
        return NeoForgeConveyorTile::new;
    }

    @Override
    public BlockEntityType.BlockEntitySupplier<TransporterTile> transporterTileFactory() {
        return NeoForgeTransporterTile::new;
    }

    @Override
    public void requestModelDataRefresh(BlockEntity blockEntity) {
        Level level = blockEntity.getLevel();
        if (level != null && level.getModelDataManager() != null) {
            level.getModelDataManager().requestRefresh(blockEntity);
        }
    }

    @Override
    public Ingredient componentIngredient(ItemStack stack) {
        return DataComponentIngredient.of(false, stack);
    }

    @Override
    public int getBlockExperience(ServerLevel level, BlockPos pos, BlockState state, ItemStack tool, @Nullable Entity breaker) {
        return EnchantmentHelper.processBlockExperience(level, tool, state.getExpDrop(level, pos, level.getBlockEntity(pos), breaker, tool));
    }

    @Override
    public Fluid getMilkFluid() {
        return NeoForgeMod.MILK.get();
    }

    @Override
    public RecipeOutput withConditions(RecipeOutput output, RecipeCondition... conditions) {
        if (conditions.length == 0) return output;
        return output.withConditions(Arrays.stream(conditions).map(NeoForgeIFPlatformHelper::toNeoForge).toArray(ICondition[]::new));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ICondition toNeoForge(RecipeCondition condition) {
        return switch (condition) {
            case RecipeCondition.ModLoaded modLoaded -> new ModLoadedCondition(modLoaded.modId());
            case RecipeCondition.Registered registered -> new RegisteredCondition(registered.key());
            case RecipeCondition.TagNotEmpty tagNotEmpty -> new NotCondition(new TagEmptyCondition(tagNotEmpty.tag()));
        };
    }
}
