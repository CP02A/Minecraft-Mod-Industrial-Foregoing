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

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.Fluid;

/**
 * The convention ({@code c:}) tags used by Industrial Foregoing. Both loaders populate these tags.
 */
public final class Tags {

    private Tags() {
    }

    private static Identifier c(String path) {
        return Identifier.fromNamespaceAndPath("c", path);
    }

    public static final class Items {
        public static final TagKey<Item> CHESTS_WOODEN = tag("chests/wooden");
        public static final TagKey<Item> COBBLESTONES = tag("cobblestones");
        public static final TagKey<Item> CROPS = tag("crops");
        public static final TagKey<Item> DUSTS_REDSTONE = tag("dusts/redstone");
        public static final TagKey<Item> DYES = tag("dyes");
        public static final TagKey<Item> DYES_BLUE = tag("dyes/blue");
        public static final TagKey<Item> DYES_GREEN = tag("dyes/green");
        public static final TagKey<Item> DYES_PINK = tag("dyes/pink");
        public static final TagKey<Item> DYES_PURPLE = tag("dyes/purple");
        public static final TagKey<Item> DYES_RED = tag("dyes/red");
        public static final TagKey<Item> GEMS_DIAMOND = tag("gems/diamond");
        public static final TagKey<Item> GEMS_LAPIS = tag("gems/lapis");
        public static final TagKey<Item> GLASS_PANES = tag("glass_panes");
        public static final TagKey<Item> INGOTS = tag("ingots");
        public static final TagKey<Item> INGOTS_GOLD = tag("ingots/gold");
        public static final TagKey<Item> INGOTS_IRON = tag("ingots/iron");
        public static final TagKey<Item> MUSHROOMS = tag("mushrooms");
        public static final TagKey<Item> ORES_IRON = tag("ores/iron");
        public static final TagKey<Item> RAW_MATERIALS = tag("raw_materials");
        public static final TagKey<Item> SEEDS = tag("seeds");
        public static final TagKey<Item> SLIME_BALLS = tag("slime_balls");
        public static final TagKey<Item> STORAGE_BLOCKS_COAL = tag("storage_blocks/coal");
        public static final TagKey<Item> STORAGE_BLOCKS_REDSTONE = tag("storage_blocks/redstone");

        /**
         * @return the {@code c:dyes/<color>} tag of the dye color
         */
        public static TagKey<Item> dye(net.minecraft.world.item.DyeColor color) {
            return tag("dyes/" + color.getSerializedName());
        }

        private static TagKey<Item> tag(String path) {
            return TagKey.create(Registries.ITEM, c(path));
        }
    }

    public static final class Fluids {
        public static final TagKey<Fluid> GASEOUS = TagKey.create(Registries.FLUID, c("gaseous"));
    }

    public static final class EntityTypes {
        public static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, c("bosses"));
    }

    public static final class Biomes {
        public static final TagKey<Biome> IS_DESERT = TagKey.create(Registries.BIOME, c("is_desert"));
    }
}
