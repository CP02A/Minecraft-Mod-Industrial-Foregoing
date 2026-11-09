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

package com.buuz135.industrial.recipe.provider;

import com.buuz135.industrial.recipe.IFFluidIngredient;
import com.buuz135.industrial.utils.IFIngredients;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.module.ModuleGenerator;
import com.buuz135.industrial.module.ModuleResourceProduction;
import com.buuz135.industrial.recipe.*;
import com.buuz135.industrial.utils.IndustrialTags;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.Tags;
import com.hrznstudio.titanium.fluid.TitaniumFluidStack;

import java.util.List;
import java.util.Optional;

public class IndustrialSerializableProvider {

    public static void init(RecipeOutput output) {
        DissolutionChamberRecipe.createRecipe(output, "pink_slime_ball",
                new DissolutionChamberRecipe(List.of(IFIngredients.of(Items.GLASS_PANE)), new TitaniumFluidStack(ModuleCore.PINK_SLIME.getSourceFluid().get(), 300), 200, Optional.of(new net.minecraft.world.item.ItemStackTemplate(ModuleCore.PINK_SLIME_ITEM.get().asItem())), Optional.of(new TitaniumFluidStack(Fluids.WATER, 150))));
        DissolutionChamberRecipe.createRecipe(output, "pink_slime_ingot",
                new DissolutionChamberRecipe(
                        List.of(
                                IFIngredients.of(Tags.Items.INGOTS_IRON),
                                IFIngredients.of(Tags.Items.INGOTS_IRON),
                                IFIngredients.of(Tags.Items.INGOTS_GOLD),
                                IFIngredients.of(Tags.Items.INGOTS_GOLD)
                        ), new TitaniumFluidStack(ModuleCore.PINK_SLIME.getSourceFluid().get(), 1000), 300, Optional.of(new net.minecraft.world.item.ItemStackTemplate(ModuleCore.PINK_SLIME_INGOT.get().asItem())), Optional.empty()));
        DissolutionChamberRecipe.createRecipe(output, "mechanical_dirt",
                new DissolutionChamberRecipe(
                        List.of(
                                IFIngredients.of(Blocks.DIRT),
                                IFIngredients.of(Blocks.DIRT),
                                IFIngredients.of(Items.ROTTEN_FLESH),
                                IFIngredients.of(Items.ROTTEN_FLESH),
                                IFIngredients.of(IndustrialTags.Items.MACHINE_FRAME_PITY)
                        ), new TitaniumFluidStack(ModuleCore.MEAT.getSourceFluid().get(), 1000), 100, Optional.of(new net.minecraft.world.item.ItemStackTemplate(ModuleResourceProduction.MECHANICAL_DIRT.getBlock().asItem())), Optional.empty()));
        DissolutionChamberRecipe.createRecipe(output, "simple_machine_frame", new DissolutionChamberRecipe(
                List.of(
                        IFIngredients.of(IndustrialTags.Items.PLASTIC),
                        IFIngredients.of(IndustrialTags.Items.MACHINE_FRAME_PITY),
                        IFIngredients.of(IndustrialTags.Items.PLASTIC),
                        IFIngredients.of(Items.NETHER_BRICK),
                        IFIngredients.of(Items.NETHER_BRICK),
                        IFIngredients.of(Tags.Items.INGOTS_IRON),
                        IFIngredients.of(IndustrialTags.Items.GEAR_GOLD),
                        IFIngredients.of(Tags.Items.INGOTS_IRON)
                ),
                new TitaniumFluidStack(ModuleCore.LATEX.getSourceFluid().get(), 250), 300, Optional.of(new net.minecraft.world.item.ItemStackTemplate(ModuleCore.SIMPLE.get().asItem())), Optional.empty()));
        DissolutionChamberRecipe.createRecipe(output, "advanced_machine_frame", new DissolutionChamberRecipe(
                List.of(
                        IFIngredients.of(IndustrialTags.Items.PLASTIC),
                        IFIngredients.of(IndustrialTags.Items.MACHINE_FRAME_SIMPLE),
                        IFIngredients.of(IndustrialTags.Items.PLASTIC),
                        IFIngredients.of(Items.NETHERITE_SCRAP),
                        IFIngredients.of(Items.NETHERITE_SCRAP),
                        IFIngredients.of(Tags.Items.INGOTS_GOLD),
                        IFIngredients.of(IndustrialTags.Items.GEAR_DIAMOND),
                        IFIngredients.of(Tags.Items.INGOTS_GOLD)
                ),
                new TitaniumFluidStack(ModuleCore.PINK_SLIME.getSourceFluid().get(), 500), 300, Optional.of(new net.minecraft.world.item.ItemStackTemplate(ModuleCore.ADVANCED.get().asItem())), Optional.empty()));
        DissolutionChamberRecipe.createRecipe(output, "supreme_machine_frame", new DissolutionChamberRecipe(
                List.of(
                        IFIngredients.of(IndustrialTags.Items.PLASTIC),
                        IFIngredients.of(IndustrialTags.Items.MACHINE_FRAME_ADVANCED),
                        IFIngredients.of(IndustrialTags.Items.PLASTIC),
                        IFIngredients.of(Items.NETHERITE_INGOT),
                        IFIngredients.of(Items.NETHERITE_INGOT),
                        IFIngredients.of(Tags.Items.GEMS_DIAMOND),
                        IFIngredients.of(IndustrialTags.Items.GEAR_DIAMOND),
                        IFIngredients.of(Tags.Items.GEMS_DIAMOND)
                ),
                new TitaniumFluidStack(ModuleCore.ETHER.getSourceFluid().get(), 135), 300, Optional.of(new net.minecraft.world.item.ItemStackTemplate(ModuleCore.SUPREME.get().asItem())), Optional.empty()));
        DissolutionChamberRecipe.createRecipe(output, "mycelial_reactor", new DissolutionChamberRecipe(
                List.of(
                        IFIngredients.of(IndustrialTags.Items.PLASTIC),
                        IFIngredients.of(IndustrialTags.Items.MACHINE_FRAME_SUPREME),
                        IFIngredients.of(IndustrialTags.Items.PLASTIC),
                        IFIngredients.of(Items.NETHERITE_INGOT),
                        IFIngredients.of(Items.NETHERITE_INGOT),
                        IFIngredients.of(IndustrialTags.Items.GEAR_DIAMOND),
                        IFIngredients.of(Items.NETHER_STAR),
                        IFIngredients.of(IndustrialTags.Items.GEAR_DIAMOND)
                ),
                new TitaniumFluidStack(ModuleCore.ETHER.getSourceFluid().get(), 500), 600, Optional.of(new net.minecraft.world.item.ItemStackTemplate(ModuleGenerator.MYCELIAL_REACTOR.getBlock().asItem())), Optional.empty()));
        DissolutionChamberRecipe.createRecipe(output, "xp_bottles", new DissolutionChamberRecipe(
                List.of(),
                IFFluidIngredient.of(IndustrialTags.Fluids.EXPERIENCE, 250), 5, Optional.of(new net.minecraft.world.item.ItemStackTemplate(Items.EXPERIENCE_BOTTLE.asItem())), Optional.empty()));

        FluidExtractorRecipe.init(output);
        LaserDrillFluidRecipe.init(output);
        LaserDrillOreRecipe.init(output);
        StoneWorkGenerateRecipe.init(output);
        CrusherRecipe.init(output);

    }

    /*public void save(RecipeOutput consumerIn, Recipe recipe, Identifier id)
    {
        this.validate(id);

        var advancementBuilder = Advancement.Builder.advancement();
        advancementBuilder
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(id))
                .rewards(AdvancementRewards.Builder.recipe(id))
                .requirements(AdvancementRequirements.Strategy.OR);
        criteria.forEach(advancementBuilder::addCriterion);
        Identifier advancementId = id.withPrefix("recipes/" + category.getFolderName() + "/" );



        consumerIn.accept(
                id,
                recipe,
                advancementBuilder.build(advancementId));
    }*/
}
