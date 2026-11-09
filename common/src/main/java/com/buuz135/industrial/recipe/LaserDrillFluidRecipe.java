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

package com.buuz135.industrial.recipe;

import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.recipe.data.EntityData;
import com.buuz135.industrial.recipe.data.EntityIngredient;
import com.buuz135.industrial.utils.Reference;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.triggers.RecipeUnlockedTrigger;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LaserDrillFluidRecipe extends DrillRecipe<IFFluidIngredient> {

    public static final MapCodec<LaserDrillFluidRecipe> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            IFFluidIngredient.CODEC.fieldOf("output").forGetter(o -> o.output),
            Ingredient.CODEC.fieldOf("catalyst").forGetter(o -> o.catalyst),
            EntityData.CODEC.optionalFieldOf("entity_data").forGetter(o -> o.entityData),
            LaserDrillRarity.CODEC.listOf().fieldOf("rarity").forGetter(o -> o.rarity)
    ).apply(in, LaserDrillFluidRecipe::new));
    
    public LaserDrillFluidRecipe(IFFluidIngredient output, Ingredient catalyst, Optional<EntityData> entityData, List<LaserDrillRarity> rarity) {
        super(output, catalyst, entityData, rarity);
    }

    public LaserDrillFluidRecipe(IFFluidIngredient output, int color, Optional<EntityData> entityData, LaserDrillRarity... rarity) {
        super(output, color, entityData, rarity);
    }
    
    public LaserDrillFluidRecipe(IFFluidIngredient output, int color, LaserDrillRarity... rarity) {
        super(output, color, Optional.empty(), rarity);
    }


    public static void init(RecipeOutput output) {
        createRecipe(output, "lava", "minecraft", new LaserDrillFluidRecipe(IFFluidIngredient.of(Fluids.LAVA, 100), 1,
                new LaserDrillRarity(
                        new LaserDrillRarity.BiomeRarity(new ArrayList<>(), new ArrayList<>()),
                        new LaserDrillRarity.DimensionRarity(List.of(BuiltinDimensionTypes.NETHER), new ArrayList<>()),
                        5, 20, 8)));
        createRecipe(output, "ether", "minecraft", new LaserDrillFluidRecipe(IFFluidIngredient.of(ModuleCore.ETHER.getSourceFluid().get(), 10), 10,
                Optional.of(EntityData.of(net.minecraft.world.entity.EntityTypes.WITHER)),
                new LaserDrillRarity(
                        new LaserDrillRarity.BiomeRarity(new ArrayList<>(), new ArrayList<>()),
                        new LaserDrillRarity.DimensionRarity(new ArrayList<>(), new ArrayList<>()),
                        -64, 256, 8)));
        if (com.hrznstudio.titanium.platform.Services.PLATFORM.isModLoaded("pneumaticcraft")) {
            createRecipe(output, "oil", "pneumaticcraft",
                    new LaserDrillFluidRecipe(IFFluidIngredient.of(net.minecraft.core.registries.BuiltInRegistries.FLUID.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("pneumaticcraft", "oil")), 50), 15,
                            new LaserDrillRarity(
                                    new LaserDrillRarity.BiomeRarity(LaserDrillRarity.BiomeRarity.OIL, new ArrayList<>()),
                                    new LaserDrillRarity.DimensionRarity(new ArrayList<>(), new ArrayList<>()),
                                    20, 60, 8)));
        }
    }

    public static void createRecipe(RecipeOutput recipeOutput, String name, String modIdCondition, LaserDrillFluidRecipe recipe) {
        var rl = generateRL(name);
        var key = IFRecipeHelper.key(rl);
        var advancementHolder = recipeOutput.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(recipeOutput.lookup(net.minecraft.core.registries.Registries.RECIPE).getOrThrow(key)))
                .rewards(AdvancementRewards.Builder.recipe(key))
                .requirements(AdvancementRequirements.Strategy.OR).build(rl);
        com.buuz135.industrial.platform.IFServices.PLATFORM.withConditions(recipeOutput, RecipeCondition.modLoaded(modIdCondition)).accept(key, recipe, advancementHolder);
    }

    public static Identifier generateRL(String key) {
        return Identifier.fromNamespaceAndPath(Reference.MOD_ID, "laser_drill_fluid/" + key);
    }

    @Override
    public boolean matches(CraftingInput craftingInput, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(CraftingInput craftingInput) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public boolean isSpecial() {
        // Machine recipe, never placed in the recipe book. Without this, 26.1's RecipeManager drops recipes whose
        // placementInfo() is NOT_PLACEABLE ("can't be placed due to empty ingredients").
        return true;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }

    @Override
    @SuppressWarnings("unchecked")
    public RecipeSerializer<? extends Recipe<CraftingInput>> getSerializer() {
        return (RecipeSerializer<? extends Recipe<CraftingInput>>) ModuleCore.LASER_DRILL_FLUID_SERIALIZER.get();
    }

    @Override
    @SuppressWarnings("unchecked")
    public RecipeType<? extends Recipe<CraftingInput>> getType() {
        return (RecipeType<? extends Recipe<CraftingInput>>) ModuleCore.LASER_DRILL_FLUID_TYPE.get();
    }


    public static CompoundTag createNBT(String name, int amount) {
        CompoundTag nbt = new CompoundTag();
        nbt.putString("FluidName", name);
        nbt.putInt("Amount", amount);
        return nbt;
    }
}
