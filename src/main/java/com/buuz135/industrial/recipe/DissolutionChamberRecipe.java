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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.RegisteredCondition;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class DissolutionChamberRecipe implements Recipe<CraftingInput> {

    public static final MapCodec<DissolutionChamberRecipe> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Ingredient.CODEC.listOf(0, 8).fieldOf("input").forGetter(o -> o.input),
            SizedFluidIngredient.CODEC.fieldOf("inputFluid").forGetter(o -> o.inputFluid),
            Codec.INT.fieldOf("processingTime").forGetter(o -> o.processingTime),
            net.minecraft.world.item.ItemStackTemplate.CODEC.optionalFieldOf("output").forGetter(o -> o.output),
            net.neoforged.neoforge.fluids.FluidStackTemplate.CODEC.optionalFieldOf("outputFluid").forGetter(o -> o.outputFluidTemplate)
    ).apply(in, DissolutionChamberRecipe::new));

    public List<Ingredient> input;
    public SizedFluidIngredient inputFluid;
    public int processingTime;
    /** 26.1: stored as a template (ItemStacks can't be created during datagen); use {@link #getOutputStack()}. */
    public Optional<net.minecraft.world.item.ItemStackTemplate> output;
    /** 26.1: fluid stacks can't be built while recipes load (components unbound); stored as a template. */
    private Optional<net.neoforged.neoforge.fluids.FluidStackTemplate> outputFluidTemplate;

    public DissolutionChamberRecipe(List<Ingredient> input, SizedFluidIngredient inputFluid, int processingTime, Optional<net.minecraft.world.item.ItemStackTemplate> output, Optional<net.neoforged.neoforge.fluids.FluidStackTemplate> outputFluid) {
        this.input = input;
        this.inputFluid = inputFluid;
        this.processingTime = processingTime;
        this.output = output;
        this.outputFluidTemplate = outputFluid;
    }

    public DissolutionChamberRecipe(List<Ingredient> input, FluidStack inputFluid, int processingTime, Optional<net.minecraft.world.item.ItemStackTemplate> output, Optional<FluidStack> outputFluid) {
        this.input = input;
        this.inputFluid = IFRecipeHelper.sizedFluid(inputFluid);
        this.processingTime = processingTime;
        this.output = output;
        this.outputFluidTemplate = outputFluid.filter(stack -> !stack.isEmpty()).map(net.neoforged.neoforge.fluids.FluidStackTemplate::fromNonEmptyStack);
    }

    public Optional<FluidStack> getOutputFluid() {
        return outputFluidTemplate.map(net.neoforged.neoforge.fluids.FluidStackTemplate::create);
    }

    public ItemStack getOutputStack() {
        return output.map(net.minecraft.world.item.ItemStackTemplate::create).orElse(ItemStack.EMPTY);
    }

    public DissolutionChamberRecipe() {

    }

    public static void createRecipe(RecipeOutput recipeOutput, String name, DissolutionChamberRecipe recipe) {
        var rl = generateRL(name);
        var key = IFRecipeHelper.key(rl);
        var advancementHolder = recipeOutput.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(key))
                .rewards(AdvancementRewards.Builder.recipe(key))
                .requirements(AdvancementRequirements.Strategy.OR).build(rl);
        List<ICondition> conditions = new ArrayList<>();
        if (recipe.output.isPresent())
            conditions.add(new RegisteredCondition<>(ResourceKey.create(Registries.ITEM, BuiltInRegistries.ITEM.getKey(recipe.output.get().item().value()))));
        recipeOutput.accept(key, recipe, advancementHolder, conditions.toArray(new ICondition[conditions.size()]));
    }

    public static Identifier generateRL(String key) {
        return Identifier.fromNamespaceAndPath(Reference.MOD_ID, "dissolution_chamber/" + key);
    }

    public boolean matches(ResourceHandler<ItemResource> handler, FluidTankComponent<?> tank) {
        return matches(IItemHandler.of(handler), tank);
    }

    public boolean matches(IItemHandler handler, FluidTankComponent tank) {
        if (input == null || tank == null || inputFluid == null) return false;
        List<ItemStack> handlerItems = new ArrayList<>();
        for (int i = 0; i < handler.getSlots(); i++) {
            if (!handler.getStackInSlot(i).isEmpty()) handlerItems.add(handler.getStackInSlot(i).copy());
        }
        for (Ingredient ingredient : input) {
            boolean found = false;
            for (Holder<Item> stack : ingredient.items().toList()) {
                int i = 0;
                for (; i < handlerItems.size(); i++) {
                    if (handlerItems.get(i).is(stack)) {
                        found = true;
                        break;
                    }
                }
                if (found) {
                    handlerItems.remove(i);
                    break;
                }
            }
            if (!found) return false;
        }
        // check the tank fluid is in ingredient
        boolean flag = inputFluid.test(tank.getFluid());

        return handlerItems.isEmpty() && flag && TransferCompat.drainForced(tank, tank.getFluid().copyWithAmount(inputFluid.amount()), IFluidHandler.FluidAction.SIMULATE).getAmount() == inputFluid.amount();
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
        return (RecipeSerializer<? extends Recipe<CraftingInput>>) ModuleCore.DISSOLUTION_SERIALIZER.get();
    }

    @Override
    @SuppressWarnings("unchecked")
    public RecipeType<? extends Recipe<CraftingInput>> getType() {
        return (RecipeType<? extends Recipe<CraftingInput>>) ModuleCore.DISSOLUTION_TYPE.get();
    }
}
