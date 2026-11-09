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
package com.buuz135.industrial.platform;

import com.buuz135.industrial.block.transportstorage.tile.ConveyorTile;
import com.buuz135.industrial.block.transportstorage.tile.TransporterTile;
import com.buuz135.industrial.recipe.RecipeCondition;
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
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Loader specific helpers that don't belong to Titanium's platform services.
 */
public interface IFPlatformHelper {

    /**
     * @return the running server (integrated or dedicated), or null on a client that isn't hosting one
     */
    @Nullable
    MinecraftServer getCurrentServer();

    /**
     * @return the display names of the loaded mods whose authors contain the given name
     */
    List<String> getModNamesByAuthor(String author);

    /**
     * Creates and registers a new simple registry. Called during mod construction, before content is registered.
     */
    <T> Registry<T> createRegistry(ResourceKey<Registry<T>> key);

    /**
     * Creates a fake player of the platform, used by machines to act in the world.
     */
    ServerPlayer createFakePlayer(ServerLevel level, GameProfile profile);

    boolean isFakePlayer(Entity entity);

    /**
     * Asks the platform (and the protection mods hooked into it) if the player may break the block.
     */
    boolean canBreakBlock(Level level, BlockPos pos, Player player);

    /**
     * Uses the item of the context on a block, firing the platform placement hooks.
     */
    InteractionResult placeItemIntoWorld(UseOnContext context);

    Rarity getRarity(IFRarity rarity);

    /**
     * @return persistent custom data of the entity that is saved with it, modifications are kept
     */
    CompoundTag getPersistentData(Entity entity);

    /**
     * Runs the action (which makes the entity drop items) and returns the dropped item entities instead of adding them
     * to the world, after running the platform drop hooks.
     */
    List<ItemEntity> captureDrops(LivingEntity entity, DamageSource source, Runnable dropAction);

    /**
     * @return true if the enchantment can be applied to the stack, including the overrides of modded items
     */
    boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment);

    /**
     * @return true if the item plants itself in a special way (for example nether wart like plants of other mods)
     */
    boolean isSpecialPlantable(ItemStack stack);

    /**
     * Plants a special plantable item at the position.
     *
     * @return true if it was planted
     */
    boolean trySpecialPlant(ItemStack stack, Level level, BlockPos pos, @Nullable Direction direction);

    /**
     * Shears the entity with the given shears.
     *
     * @return the sheared items, or null if the entity can't be sheared right now
     */
    @Nullable
    List<ItemStack> tryShear(Entity entity, Player player, ItemStack shears);

    BlockEntityType.BlockEntitySupplier<ConveyorTile> conveyorTileFactory();

    BlockEntityType.BlockEntitySupplier<TransporterTile> transporterTileFactory();

    /**
     * Notifies the client renderer that the model data of the block entity changed.
     */
    void requestModelDataRefresh(BlockEntity blockEntity);

    /**
     * @return an ingredient matching the item of the stack only if it also has the components of the stack
     */
    net.minecraft.world.item.crafting.Ingredient componentIngredient(ItemStack stack);

    /**
     * @return the experience the block drops when broken with the tool, after the enchantments of the tool are applied.
     * Must be called before the block is removed.
     */
    int getBlockExperience(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state, ItemStack tool, @Nullable Entity breaker);

    /**
     * @return the milk fluid of the platform, or {@link net.minecraft.world.level.material.Fluids#EMPTY} if it has none
     */
    net.minecraft.world.level.material.Fluid getMilkFluid();

    /**
     * Data generation only: wraps the output so the recipes and advancements saved through it carry the conditions.
     */
    RecipeOutput withConditions(RecipeOutput output, RecipeCondition... conditions);
}
