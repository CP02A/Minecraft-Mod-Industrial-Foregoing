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

import com.buuz135.industrial.item.MobImprisonmentToolItem;
import com.buuz135.industrial.item.infinity.InfinityTier;
import com.buuz135.industrial.item.infinity.ItemInfinity;
import com.buuz135.industrial.module.ModuleTool;
import com.buuz135.industrial.proxy.client.render.item.HydroponicSimProcessorISTER;
import com.buuz135.industrial.utils.FluidUtils;
import com.buuz135.industrial.utils.IFAttachments;
import com.buuz135.industrial.utils.Reference;
import com.buuz135.industrial.utils.TransferCompat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import com.hrznstudio.titanium.api.transfer.IFluidStorage;

import javax.annotation.Nullable;
import java.util.function.BiConsumer;

/**
 * 26.1 port: item colors, item properties and custom item renderers are data driven now. This class registers the IF specific
 * tint sources / conditional properties / item model types (the loader modules pass their registration callbacks); the item definitions in assets/industrialforegoing/items/*.json
 * must reference them:
 * - tint industrialforegoing:mob_imprisonment_tool (field "index": 1, 2 or 3) for the mob imprisonment tool layers
 * - tint industrialforegoing:infinity_tier for layer 0 of the infinity tools/backpack
 * - tint industrialforegoing:fluid_bucket for layer 1 of the raw/fermented ore meat buckets
 * - condition industrialforegoing:launcher_ready replaces the "cooldown" item property (true = not on cooldown)
 * - condition industrialforegoing:settings_stored replaces the "stored" item property
 * - model type industrialforegoing:hydroponic_simulation_processor
 */
public class IFItemModelHooks {

    public static final Identifier MOB_IMPRISONMENT_TINT = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "mob_imprisonment_tool");
    public static final Identifier INFINITY_TIER_TINT = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "infinity_tier");
    public static final Identifier FLUID_BUCKET_TINT = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "fluid_bucket");
    public static final Identifier LAUNCHER_READY = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "launcher_ready");
    public static final Identifier SETTINGS_STORED = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "settings_stored");

    public static void registerTints(BiConsumer<Identifier, MapCodec<? extends ItemTintSource>> register) {
        register.accept(MOB_IMPRISONMENT_TINT, MobImprisonmentTint.MAP_CODEC);
        register.accept(INFINITY_TIER_TINT, InfinityTierTint.MAP_CODEC);
        register.accept(FLUID_BUCKET_TINT, FluidBucketTint.MAP_CODEC);
    }

    public static void registerConditionalProperties(BiConsumer<Identifier, MapCodec<? extends ConditionalItemModelProperty>> register) {
        register.accept(LAUNCHER_READY, LauncherReady.MAP_CODEC);
        register.accept(SETTINGS_STORED, SettingsStored.MAP_CODEC);
    }

    public static void registerItemModels(BiConsumer<Identifier, MapCodec<? extends ItemModel.Unbaked>> register) {
        register.accept(HydroponicSimProcessorISTER.ID, HydroponicSimProcessorISTER.Unbaked.MAP_CODEC);
    }

    public record MobImprisonmentTint(int index) implements ItemTintSource {

        public static final MapCodec<MobImprisonmentTint> MAP_CODEC = Codec.INT.fieldOf("index").xmap(MobImprisonmentTint::new, MobImprisonmentTint::index);

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity) {
            EntityType<?> type = null;
            boolean blacklisted = false;
            if (stack.has(IFAttachments.MOB_IMPRISONMENT_TOOL.get())) {
                var tag = stack.get(IFAttachments.MOB_IMPRISONMENT_TOOL.get());
                Identifier id = Identifier.tryParse(tag.getStringOr("entity", ""));
                if (id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
                    type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
                    blacklisted = ((MobImprisonmentToolItem) ModuleTool.MOB_IMPRISONMENT_TOOL.get()).isBlacklisted(type);
                }
            }
            if (type == null) return 0xFF636363;
            if (index == 3) return blacklisted ? 0xFFDB201A : 0xFF636363;
            // TODO(26.1 port): spawn egg colors no longer exist (spawn eggs use per-entity textures); two stable colors are derived
            //  from the entity id instead of the old SpawnEggItem#getColor(tintIndex - 1).
            int hash = BuiltInRegistries.ENTITY_TYPE.getKey(type).hashCode();
            return ARGB.opaque(index == 1 ? hash : Integer.rotateLeft(hash, 12) ^ 0x5A5A5A);
        }

        @Override
        public MapCodec<? extends ItemTintSource> type() {
            return MAP_CODEC;
        }
    }

    public record InfinityTierTint() implements ItemTintSource {

        public static final MapCodec<InfinityTierTint> MAP_CODEC = MapCodec.unit(new InfinityTierTint());

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity) {
            return ARGB.opaque(InfinityTier.getTierBraquet(ItemInfinity.getPowerFromStack(stack)).getLeft().getTextureColor());
        }

        @Override
        public MapCodec<? extends ItemTintSource> type() {
            return MAP_CODEC;
        }
    }

    public record FluidBucketTint() implements ItemTintSource {

        public static final MapCodec<FluidBucketTint> MAP_CODEC = MapCodec.unit(new FluidBucketTint());

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity) {
            IFluidStorage fluidHandlerItem = TransferCompat.fluidItem(stack);
            if (fluidHandlerItem != null && fluidHandlerItem.getFluidInTank(0).getAmount() > 0) {
                int color = FluidUtils.getFluidColor(fluidHandlerItem.getFluidInTank(0));
                if (color != -1) return ARGB.opaque(color);
            }
            return 0xFFFFFFFF;
        }

        @Override
        public MapCodec<? extends ItemTintSource> type() {
            return MAP_CODEC;
        }
    }

    public record LauncherReady() implements ConditionalItemModelProperty {

        public static final MapCodec<LauncherReady> MAP_CODEC = MapCodec.unit(new LauncherReady());

        @Override
        public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed, ItemDisplayContext displayContext) {
            // old "cooldown" property: 1 while on cooldown, 2 otherwise (also 2 without a player)
            return !(entity instanceof Player player) || !player.getCooldowns().isOnCooldown(stack);
        }

        @Override
        public MapCodec<? extends ConditionalItemModelProperty> type() {
            return MAP_CODEC;
        }
    }

    public record SettingsStored() implements ConditionalItemModelProperty {

        public static final MapCodec<SettingsStored> MAP_CODEC = MapCodec.unit(new SettingsStored());

        @Override
        public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed, ItemDisplayContext displayContext) {
            return stack.has(IFAttachments.SETTINGS_COPIER.get());
        }

        @Override
        public MapCodec<? extends ConditionalItemModelProperty> type() {
            return MAP_CODEC;
        }
    }
}
