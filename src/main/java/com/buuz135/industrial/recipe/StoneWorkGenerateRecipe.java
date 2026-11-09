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

import com.buuz135.industrial.utils.TransferCompat;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.utils.Reference;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.criterion.RecipeUnlockedTrigger;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public class StoneWorkGenerateRecipe implements Recipe<CraftingInput> {

    public static final MapCodec<StoneWorkGenerateRecipe> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            net.minecraft.world.item.ItemStackTemplate.CODEC.fieldOf("output").forGetter(o -> o.output),
            Codec.INT.fieldOf("waterNeed").forGetter(o -> o.waterNeed),
            Codec.INT.fieldOf("lavaNeed").forGetter(o -> o.lavaNeed),
            Codec.INT.fieldOf("waterConsume").forGetter(o -> o.waterConsume),
            Codec.INT.fieldOf("lavaConsume").forGetter(o -> o.lavaConsume)
    ).apply(in, StoneWorkGenerateRecipe::new));
    /** 26.1: stored as a template (ItemStacks can't be created during datagen); use {@link #getOutputStack()}. */
    public net.minecraft.world.item.ItemStackTemplate output;
    public int waterNeed;
    public int lavaNeed;
    public int waterConsume;
    public int lavaConsume;
    public StoneWorkGenerateRecipe(net.minecraft.world.item.ItemStackTemplate output, int waterNeed, int lavaNeed, int waterConsume, int lavaConsume) {
        this.output = output;
        this.waterNeed = waterNeed;
        this.lavaNeed = lavaNeed;
        this.waterConsume = waterConsume;
        this.lavaConsume = lavaConsume;
    }
    public ItemStack getOutputStack() {
        return output.create();
    }

    public StoneWorkGenerateRecipe() {
    }

    public static void init(RecipeOutput output) {
        createRecipe(output, "cobblestone", new StoneWorkGenerateRecipe(new net.minecraft.world.item.ItemStackTemplate(Blocks.COBBLESTONE.asItem()), 1000, 1000, 0, 0));
        createRecipe(output, "netherrack", new StoneWorkGenerateRecipe(new net.minecraft.world.item.ItemStackTemplate(Blocks.NETHERRACK.asItem()), 250, 400, 250, 200));
        createRecipe(output, "obsidian", new StoneWorkGenerateRecipe(new net.minecraft.world.item.ItemStackTemplate(Blocks.OBSIDIAN.asItem()), 1000, 1000, 0, 1000));
        createRecipe(output, "granite", new StoneWorkGenerateRecipe(new net.minecraft.world.item.ItemStackTemplate(Blocks.GRANITE.asItem()), 200, 200, 200, 200));
        createRecipe(output, "diorite", new StoneWorkGenerateRecipe(new net.minecraft.world.item.ItemStackTemplate(Blocks.DIORITE.asItem()), 200, 250, 200, 250));
        createRecipe(output, "andesite", new StoneWorkGenerateRecipe(new net.minecraft.world.item.ItemStackTemplate(Blocks.ANDESITE.asItem()), 300, 300, 300, 300));
    }

    public static void createRecipe(RecipeOutput recipeOutput, String name, StoneWorkGenerateRecipe recipe) {
        var rl = generateRL(name);
        var key = IFRecipeHelper.key(rl);
        var advancementHolder = recipeOutput.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(key))
                .rewards(AdvancementRewards.Builder.recipe(key))
                .requirements(AdvancementRequirements.Strategy.OR).build(rl);
        recipeOutput.accept(key, recipe, advancementHolder);
    }

    public static Identifier generateRL(String key) {
        return Identifier.fromNamespaceAndPath(Reference.MOD_ID, "stonework_generate/" + key);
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
        return (RecipeSerializer<? extends Recipe<CraftingInput>>) ModuleCore.STONEWORK_GENERATE_SERIALIZER.get();
    }

    @Override
    @SuppressWarnings("unchecked")
    public RecipeType<? extends Recipe<CraftingInput>> getType() {
        return (RecipeType<? extends Recipe<CraftingInput>>) ModuleCore.STONEWORK_GENERATE_TYPE.get();
    }

    public boolean canIncrease(FluidTankComponent<?> fluidTank, FluidTankComponent<?> fluidTank2) {
        return fluidTank.getFluidAmount() >= waterNeed && fluidTank2.getFluidAmount() >= lavaNeed;
    }

    public void consume(FluidTankComponent fluidTank, FluidTankComponent fluidTank2) {
        TransferCompat.drainForced(fluidTank, waterConsume, IFluidHandler.FluidAction.EXECUTE);
        TransferCompat.drainForced(fluidTank2, lavaConsume, IFluidHandler.FluidAction.EXECUTE);
    }

}
