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

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.storage.TagValueOutput;

/**
 * Small replacements for vanilla/NeoForge helpers removed between 1.21.1 and 26.1.
 */
public final class IFCompat {

    private IFCompat() {
    }

    /** Replacement for {@code ItemStack#getCraftingRemainingItem()} (empty if none). */
    public static ItemStack craftingRemainder(ItemStack stack) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStackTemplate template = stack.getItem().getCraftingRemainder(stack);
        return template == null ? ItemStack.EMPTY : template.create();
    }

    /** Replacement for {@code ItemStack#hasCraftingRemainingItem()}. */
    public static boolean hasCraftingRemainder(ItemStack stack) {
        return !craftingRemainder(stack).isEmpty();
    }

    /** Entity NBT snapshot, replacing {@code entity.saveWithoutId(new CompoundTag())}. */
    public static CompoundTag saveEntity(Entity entity) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
        entity.saveWithoutId(output);
        return output.buildResult();
    }

    /** Replacement for the removed {@code IFCompat.dyeItem(DyeColor)}. */
    public static Item dyeItem(DyeColor color) {
        return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(color.getSerializedName() + "_dye"));
    }

    /**
     * Titanium 26.1 inventories are transfer-API handlers whose {@code getStackInSlot} returns a copy, so
     * in-place {@code getStackInSlot(i).shrink(n)} no longer changes the inventory. This writes the change back
     * (bypassing extraction filters, like the old in-place mutation did).
     */
    public static void shrinkSlot(com.hrznstudio.titanium.component.inventory.InventoryComponent<?> inventory, int slot, int amount) {
        ItemStack stack = inventory.getStackInSlot(slot);
        stack.shrink(amount);
        inventory.setStackInSlot(slot, stack);
    }

    /** Replacement for {@code FluidStack#saveOptional(Provider)}. */
    public static CompoundTag saveFluid(net.minecraft.core.HolderLookup.Provider provider, net.neoforged.neoforge.fluids.FluidStack stack) {
        return (CompoundTag) net.neoforged.neoforge.fluids.FluidStack.OPTIONAL_CODEC
                .encodeStart(provider.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), stack)
                .result().filter(tag -> tag instanceof CompoundTag).orElseGet(CompoundTag::new);
    }

    /** Replacement for {@code FluidStack.parseOptional(Provider, CompoundTag)}. */
    public static net.neoforged.neoforge.fluids.FluidStack loadFluid(net.minecraft.core.HolderLookup.Provider provider, CompoundTag tag) {
        return net.neoforged.neoforge.fluids.FluidStack.OPTIONAL_CODEC
                .parse(provider.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), tag)
                .result().orElse(net.neoforged.neoforge.fluids.FluidStack.EMPTY);
    }

    /** Replacement for {@code entity.load(CompoundTag)}. */
    public static void loadEntity(Entity entity, CompoundTag tag) {
        entity.load(net.minecraft.world.level.storage.TagValueInput.create(ProblemReporter.DISCARDING, entity.registryAccess(), tag));
    }
}
