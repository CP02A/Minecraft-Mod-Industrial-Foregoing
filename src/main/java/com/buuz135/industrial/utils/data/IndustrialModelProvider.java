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

        // TODO(26.1 port): items that used ItemColor handlers / ItemProperties / a BEWLR in 1.21 (mob imprisonment tool,
        //  infinity tools tinted by tier, raw/fermented ore meat buckets tinted by fluid, infinity launcher "cooldown"
        //  property, hydroponic simulation processor ISTER) need tint sources / select properties / special models in
        //  their item definitions once the client side registers the matching ItemTintSource / property /
        //  SpecialModelRenderer types. They get a plain definition here for now.
        knownItems().forEach(holder -> {
            Identifier id = holder.key().identifier();
            itemModels.itemModelOutput.accept(holder.value(), ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(id.getNamespace(), "item/" + id.getPath())));
        });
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
