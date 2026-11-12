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
package com.buuz135.industrial.fabric.platform;

import com.buuz135.industrial.block.transportstorage.tile.ConveyorTile;
import com.buuz135.industrial.block.transportstorage.tile.TransporterTile;
import com.buuz135.industrial.fabric.tile.FabricConveyorTile;
import com.buuz135.industrial.fabric.tile.FabricTransporterTile;
import com.buuz135.industrial.item.IFEnchantable;
import com.buuz135.industrial.platform.IFPlatformHelper;
import com.buuz135.industrial.recipe.RecipeCondition;
import com.buuz135.industrial.utils.IFRarity;
import com.buuz135.industrial.utils.Reference;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.Person;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.SculkCatalystBlock;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public class FabricIFPlatformHelper implements IFPlatformHelper {

    /**
     * Custom entity data, the Fabric replacement of NeoForge's {@code Entity#getPersistentData}.
     */
    public static final AttachmentType<CompoundTag> PERSISTENT_DATA = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(Reference.MOD_ID, "persistent_data"),
            builder -> builder.persistent(CompoundTag.CODEC).initializer(CompoundTag::new));

    /**
     * Entities whose dropped items are being captured, see {@link #capture(Entity, Runnable)}.
     */
    private static final Map<Entity, List<ItemEntity>> CAPTURING = new IdentityHashMap<>();

    @Nullable
    private static MinecraftServer server;

    public static void setServer(@Nullable MinecraftServer server) {
        FabricIFPlatformHelper.server = server;
    }

    /**
     * Called by the entity drop mixin.
     *
     * @return true if the item was captured and must not be added to the level
     */
    public static boolean captureDrop(Entity entity, ItemEntity item) {
        List<ItemEntity> captured = CAPTURING.get(entity);
        if (captured == null) return false;
        captured.add(item);
        return true;
    }

    /**
     * Runs the action and returns the items the entity dropped through {@code Entity#spawnAtLocation} meanwhile,
     * instead of adding them to the level.
     */
    public static List<ItemEntity> capture(Entity entity, Runnable action) {
        List<ItemEntity> previous = CAPTURING.put(entity, new ArrayList<>());
        try {
            action.run();
            return CAPTURING.get(entity);
        } finally {
            if (previous != null) {
                CAPTURING.put(entity, previous);
            } else {
                CAPTURING.remove(entity);
            }
        }
    }

    @Override
    public @Nullable MinecraftServer getCurrentServer() {
        return server;
    }

    @Override
    public List<String> getModNamesByAuthor(String author) {
        return FabricLoader.getInstance().getAllMods().stream()
                .filter(mod -> mod.getMetadata().getAuthors().stream().map(Person::getName).anyMatch(name -> name.contains(author)))
                .map(mod -> mod.getMetadata().getName())
                .toList();
    }

    @Override
    public <T> Registry<T> createRegistry(ResourceKey<Registry<T>> key) {
        return FabricRegistryBuilder.create(key).buildAndRegister();
    }

    @Override
    public ServerPlayer createFakePlayer(ServerLevel level, GameProfile profile) {
        return FakePlayer.get(level, profile);
    }

    @Override
    public boolean isFakePlayer(Entity entity) {
        return entity instanceof FakePlayer;
    }

    @Override
    public boolean canBreakBlock(Level level, BlockPos pos, Player player) {
        BlockState state = level.getBlockState(pos);
        return PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, level.getBlockEntity(pos));
    }

    @Override
    public InteractionResult placeItemIntoWorld(UseOnContext context) {
        return context.getItemInHand().useOn(context);
    }

    @Override
    public Rarity getRarity(IFRarity rarity) {
        // Fabric can't extend the Rarity enum, use the vanilla rarity with the closest color
        return switch (rarity) {
            case PITY -> Rarity.COMMON;
            case SIMPLE -> Rarity.RARE;
            case ADVANCED, SUPREME -> Rarity.EPIC;
        };
    }

    @Override
    public CompoundTag getPersistentData(Entity entity) {
        return entity.getAttachedOrCreate(PERSISTENT_DATA);
    }

    @Override
    public List<ItemEntity> captureDrops(LivingEntity entity, DamageSource source, Runnable dropAction) {
        return capture(entity, dropAction);
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        if (stack.getItem() instanceof IFEnchantable enchantable) return enchantable.supportsEnchantment(stack, enchantment);
        return enchantment.value().isSupportedItem(stack);
    }

    @Override
    public boolean isSpecialPlantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean trySpecialPlant(ItemStack stack, Level level, BlockPos pos, @Nullable Direction direction) {
        return false;
    }

    @Override
    public @Nullable List<ItemStack> tryShear(Entity entity, Player player, ItemStack shears) {
        if (entity instanceof Shearable shearable && entity.level() instanceof ServerLevel level && shearable.readyForShearing()) {
            List<ItemStack> drops = new ArrayList<>();
            for (ItemEntity item : capture(entity, () -> shearable.shear(level, SoundSource.PLAYERS, shears))) {
                drops.add(item.getItem());
            }
            return drops;
        }
        return null;
    }

    @Override
    public BlockEntityType.BlockEntitySupplier<ConveyorTile> conveyorTileFactory() {
        return FabricConveyorTile::new;
    }

    @Override
    public BlockEntityType.BlockEntitySupplier<TransporterTile> transporterTileFactory() {
        return FabricTransporterTile::new;
    }

    @Override
    public void requestModelDataRefresh(BlockEntity blockEntity) {
        // Fabric reads the render data when the chunk section is rebuilt, which the block update already triggers
    }

    @Override
    public Ingredient componentIngredient(ItemStack stack) {
        return DefaultCustomIngredients.components(stack);
    }

    @Override
    public int getBlockExperience(ServerLevel level, BlockPos pos, BlockState state, ItemStack tool, @Nullable Entity breaker) {
        // Vanilla drops block experience in Block#spawnAfterBreak, which the drill doesn't call
        Block block = state.getBlock();
        IntProvider range = null;
        if (block instanceof DropExperienceBlock experienceBlock) range = experienceBlock.xpRange;
        else if (block instanceof RedStoneOreBlock) range = net.minecraft.util.valueproviders.UniformInt.of(1, 5);
        else if (block instanceof SculkCatalystBlock || block instanceof SculkSensorBlock || block instanceof SculkShriekerBlock)
            range = net.minecraft.util.valueproviders.ConstantInt.of(5);
        if (range == null) return 0;
        return EnchantmentHelper.processBlockExperience(level, tool, range.sample(level.getRandom()));
    }

    @Override
    public Fluid getMilkFluid() {
        // Fabric has no milk fluid
        return Fluids.EMPTY;
    }

    @Override
    public RecipeOutput withConditions(RecipeOutput output, RecipeCondition... conditions) {
        // Data is only generated with NeoForge
        return output;
    }
}
