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

package com.buuz135.industrial.utils.data;

import com.buuz135.industrial.utils.Reference;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * 26.1 model provider (client data). Emits:
 * <ul>
 *     <li>blockstates for the rotatable machines / machine frames / transporter / backpack block
 *     (see {@link IndustrialBlockstateProvider});</li>
 *     <li>a client item definition ({@code assets/industrialforegoing/items/<id>.json}) for every Industrial Foregoing
 *     item, pointing at the existing {@code industrialforegoing:item/<id>} model (hand-written in src/main/resources,
 *     or the block-item models produced by Titanium's BlockItemModelGeneratorProvider).</li>
 * </ul>
 * Block and item models themselves stay hand-written; this provider does not generate them.
 * Must be registered on {@code GatherDataEvent.Client} (ModelProvider lives in the client data package).
 */
public class IndustrialModelProvider extends ModelProvider {

    private final Supplier<List<Block>> blocks;
    private final Set<Block> generatedBlocks = new LinkedHashSet<>();

    public IndustrialModelProvider(PackOutput output, Supplier<List<Block>> blocks) {
        super(output, Reference.MOD_ID);
        this.blocks = blocks;
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        generatedBlocks.clear();
        generatedBlocks.addAll(IndustrialBlockstateProvider.registerStates(blockModels, blocks.get()));
        //for (ConveyorBlock.EnumType type : ConveyorBlock.TYPE.getAllowedValues()) {
        //    for (Direction direction : ConveyorBlock.FACING.getAllowedValues()) {
        //        getBuilder(Reference.MOD_ID + ":conveyor_" + type.getName().toLowerCase(Locale.ROOT) + "_" + direction.getName().toLowerCase(Locale.ROOT)).parent(new ModelFile.UncheckedModelFile(type.getModel())).texture("2", type.getTexture());
        //    }
        //}

        // Items whose 1.21 ItemColor handlers / ItemProperties overrides / BEWLR became data-driven in 26.1
        // (tint sources, conditional properties and the item model type are registered in IFItemModelHooks).
        java.util.Map<Item, net.minecraft.client.renderer.item.ItemModel.Unbaked> special = new java.util.HashMap<>();
        var white = ItemModelUtils.constantTint(-1);
        special.put(com.buuz135.industrial.module.ModuleTool.MOB_IMPRISONMENT_TOOL.get(), ItemModelUtils.tintedModel(itemModel("mob_imprisonment_tool"),
                white,
                new com.buuz135.industrial.proxy.client.IFItemModelHooks.MobImprisonmentTint(1),
                new com.buuz135.industrial.proxy.client.IFItemModelHooks.MobImprisonmentTint(2),
                new com.buuz135.industrial.proxy.client.IFItemModelHooks.MobImprisonmentTint(3)));
        for (var infinity : List.of(com.buuz135.industrial.module.ModuleTool.INFINITY_BACKPACK, com.buuz135.industrial.module.ModuleTool.INFINITY_NUKE,
                com.buuz135.industrial.module.ModuleTool.INFINITY_TRIDENT, com.buuz135.industrial.module.ModuleTool.INFINITY_HAMMER,
                com.buuz135.industrial.module.ModuleTool.INFINITY_SAW, com.buuz135.industrial.module.ModuleTool.INFINITY_DRILL)) {
            Identifier id = BuiltInRegistries.ITEM.getKey(infinity.get());
            special.put(infinity.get(), ItemModelUtils.tintedModel(itemModel(id.getPath()), new com.buuz135.industrial.proxy.client.IFItemModelHooks.InfinityTierTint()));
        }
        // Launcher: old "cooldown" override (1 = on cooldown -> empty, 2 = ready -> full), tier tinted.
        var tier = new com.buuz135.industrial.proxy.client.IFItemModelHooks.InfinityTierTint();
        special.put(com.buuz135.industrial.module.ModuleTool.INFINITY_LAUNCHER.get(), ItemModelUtils.conditional(
                new com.buuz135.industrial.proxy.client.IFItemModelHooks.LauncherReady(),
                ItemModelUtils.tintedModel(itemModel("infinity_launcher_full"), tier),
                ItemModelUtils.tintedModel(itemModel("infinity_launcher_empty"), tier)));
        // Settings copier: old "stored" override.
        special.put(com.buuz135.industrial.module.ModuleCore.MACHINE_SETTINGS_COPIER.get(), ItemModelUtils.conditional(
                new com.buuz135.industrial.proxy.client.IFItemModelHooks.SettingsStored(),
                ItemModelUtils.plainModel(itemModel("machine_settings_copier_stored")),
                ItemModelUtils.plainModel(itemModel("machine_settings_copier_empty"))));
        // Buckets: NeoForge's fluid_container item model (replaces the removed neoforge:fluid_container block-model loader).
        // TODO(26.1 port): ore meat buckets were tinted per stack (ore type); the dynamic model only uses the fluid's tint.
        java.util.Map<Item, net.minecraft.world.level.material.Fluid> buckets = new java.util.LinkedHashMap<>();
        for (var instance : com.hrznstudio.titanium.fluid.TitaniumFluidInstance.getInstances()) {
            if (BuiltInRegistries.ITEM.getKey(instance.getBucketFluid().get()).getNamespace().equals(Reference.MOD_ID)) {
                buckets.put(instance.getBucketFluid().get(), instance.getSourceFluid().get());
            }
        }
        for (var ore : List.of(com.buuz135.industrial.module.ModuleCore.RAW_ORE_MEAT, com.buuz135.industrial.module.ModuleCore.FERMENTED_ORE_MEAT)) {
            buckets.put(ore.getBucketFluid().get(), ore.getSourceFluid().get());
        }
        buckets.forEach((bucket, fluid) -> special.put(bucket, new net.neoforged.neoforge.client.model.item.DynamicFluidContainerModel.Unbaked(
                new net.neoforged.neoforge.client.model.item.DynamicFluidContainerModel.Textures(
                        java.util.Optional.empty(),
                        java.util.Optional.of(new net.minecraft.client.resources.model.sprite.Material(Identifier.withDefaultNamespace("item/bucket"))),
                        java.util.Optional.of(new net.minecraft.client.resources.model.sprite.Material(Identifier.fromNamespaceAndPath("neoforge", "item/mask/bucket_fluid"))),
                        java.util.Optional.empty()),
                fluid, false, true, true)));
        // Hydroponic simulation processor: custom item model type (replaces the 1.21 BEWLR).
        special.put(com.buuz135.industrial.module.ModuleAgricultureHusbandry.HYDROPONIC_SIMULATION_PROCESSOR.get(),
                new com.buuz135.industrial.proxy.client.render.item.HydroponicSimProcessorISTER.Unbaked());

        knownItems().forEach(holder -> {
            Identifier id = holder.key().identifier();
            var model = special.get(holder.value());
            itemModels.itemModelOutput.accept(holder.value(), model != null ? model : ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(id.getNamespace(), "item/" + id.getPath())));
        });
    }

    private static Identifier itemModel(String path) {
        return Identifier.fromNamespaceAndPath(Reference.MOD_ID, "item/" + path);
    }

    private static Stream<Holder.Reference<Item>> knownItems() {
        return BuiltInRegistries.ITEM.listElements().filter(holder -> holder.key().identifier().getNamespace().equals(Reference.MOD_ID));
    }

    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        // Only validate the blocks we generate blockstates for; the rest (conveyor, pink slime block, dark glass,
        // fluids, ...) keep their hand-written blockstates in src/main/resources.
        return generatedBlocks.stream().map(BuiltInRegistries.BLOCK::wrapAsHolder);
    }

    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {
        return knownItems();
    }

    @Override
    public String getName() {
        return "Industrial Foregoing Model Provider";
    }
}
