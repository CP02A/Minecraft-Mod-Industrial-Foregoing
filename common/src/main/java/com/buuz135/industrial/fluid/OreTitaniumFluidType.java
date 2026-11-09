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
package com.buuz135.industrial.fluid;

import com.buuz135.industrial.utils.IFAttachments;
import com.buuz135.industrial.utils.ItemStackUtils;
import com.hrznstudio.titanium.fluid.ClientFluidTypeExtensions;
import com.hrznstudio.titanium.fluid.TitaniumFluidStack;
import com.hrznstudio.titanium.util.TagUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;

/**
 * Helpers for the ore meat fluids, which store the tag of their ore ({@code c:raw_materials/...}) in the
 * {@code ore_fluid_nbt} component of the fluid stack.
 */
public final class OreTitaniumFluidType {

    public static HashMap<String, TagKey<Item>> TAG_CACHE = new HashMap<>();

    private OreTitaniumFluidType() {
    }

    public static TitaniumFluidStack getFluidWithTag(OreFluidInstance fluidInstance, int amount, Identifier itemITag) {
        return new TitaniumFluidStack(fluidInstance.getSourceFluid().holder(), amount,
                DataComponentPatch.builder().set(IFAttachments.ORE_FLUID_TAG.get(), itemITag.toString()).build());
    }

    public static String getFluidTag(TitaniumFluidStack stack) {
        String tag = stack.get(IFAttachments.ORE_FLUID_TAG.get());
        return tag == null ? "" : tag;
    }

    public static boolean isValid(Identifier resourceLocation) {
        TagKey<Item> key = TagUtil.getItemTag(Identifier.fromNamespaceAndPath("c", "dusts/" + resourceLocation.toString().replace("c:raw_materials/", "")));
        return BuiltInRegistries.ITEM.get(key).isPresent() && !TagUtil.getAllEntries(BuiltInRegistries.ITEM, key).isEmpty();
    }

    public static ItemStack getOutputDust(TitaniumFluidStack stack) {
        String tag = getFluidTag(stack);
        if (TAG_CACHE.containsKey(tag)) {
            return TagUtil.getItemWithPreference(TAG_CACHE.get(tag));
        }
        var itemTag = TagUtil.getItemTag(Identifier.parse(tag.replace("c:raw_materials/", "c:dusts/")));
        TAG_CACHE.put(tag, itemTag);
        return TagUtil.getItemWithPreference(itemTag);
    }

    /**
     * @return the first dust of the ore of the stack, or null if the stack has no ore
     */
    private static Item getDust(TitaniumFluidStack stack) {
        String tag = getFluidTag(stack);
        if (tag.isEmpty()) return null;
        List<Item> items = TagUtil.getAllEntries(BuiltInRegistries.ITEM, TagUtil.getItemTag(Identifier.parse(tag.replace("c:raw_materials/", "c:dusts/")))).stream().toList();
        return items.isEmpty() ? null : items.get(0);
    }

    /**
     * @return the suffix added to the fluid name, naming the ore of the stack, or an empty component
     */
    public static Component getNameSuffix(TitaniumFluidStack stack) {
        Item dust = getDust(stack);
        return dust == null ? Component.empty() : Component.literal(" (").append(Component.translatable(dust.getDescriptionId())).append(")");
    }

    public static class Client extends ClientFluidTypeExtensions {

        public Client(Identifier still, Identifier flow) {
            super(still, flow);
        }

        @Override
        public int getTintColor(TitaniumFluidStack stack) {
            if (Minecraft.getInstance().level != null) {
                Item dust = getDust(stack);
                if (dust != null) {
                    return ItemStackUtils.getColor(new ItemStack(dust));
                }
            }
            return 0xFFFFFFFF;
        }
    }
}
