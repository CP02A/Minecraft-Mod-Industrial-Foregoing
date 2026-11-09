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

import com.buuz135.industrial.block.IndustrialBlock;
import com.buuz135.industrial.module.ModuleAgricultureHusbandry;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.module.ModuleTool;
import com.buuz135.industrial.module.ModuleTransportStorage;
import com.hrznstudio.titanium.block.RotatableBlock;
import com.mojang.math.Quadrant;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Blockstate generation for Industrial Foregoing.
 * <p>
 * 26.1: NeoForge's BlockStateProvider / ModelFile builders are gone; blockstates are now emitted through the vanilla
 * {@link BlockModelGenerators} from {@link IndustrialModelProvider}. The block models referenced here are the existing
 * hand-written ones in src/main/resources (they are not generated).
 */
public final class IndustrialBlockstateProvider {

    private IndustrialBlockstateProvider() {
    }

    public static Identifier getModel(Block block) {
        return Identifier.fromNamespaceAndPath(BuiltInRegistries.BLOCK.getKey(block).getNamespace(), "block/" + BuiltInRegistries.BLOCK.getKey(block).getPath());
    }

    /**
     * Registers the blockstates and returns the blocks a blockstate was generated for.
     */
    public static Set<Block> registerStates(BlockModelGenerators generators, List<Block> blocks) {
        Set<Block> generated = new LinkedHashSet<>();
        blocks.stream().filter(blockBase -> blockBase instanceof IndustrialBlock)
                .map(blockBase -> (IndustrialBlock<?>) blockBase)
                .filter(industrialBlock -> !(industrialBlock.equals(ModuleAgricultureHusbandry.PLANT_SOWER)))
                .forEach(block -> generateForBlock(generators, block, generated));
        simpleBlock(generators, ModuleTransportStorage.TRANSPORTER.getBlock(), generated);

        simpleBlock(generators, ModuleCore.PITY.get(), generated);
        simpleBlock(generators, ModuleCore.SIMPLE.get(), generated);
        simpleBlock(generators, ModuleCore.ADVANCED.get(), generated);
        simpleBlock(generators, ModuleCore.SUPREME.get(), generated);

        generateForBlock(generators, (RotatableBlock<?>) ModuleTool.INFINITY_BACKPACK_BLOCK.getBlock(), generated);
        //VariantBlockStateBuilder conveyor = getVariantBuilder(ModuleTransport.CONVEYOR);
        //for (ConveyorBlock.EnumType type : ConveyorBlock.TYPE.getAllowedValues()) {
        //    for (Direction direction : ConveyorBlock.FACING.getAllowedValues()) {
        //        conveyor.partialState().with(ConveyorBlock.TYPE, type).with(ConveyorBlock.FACING, direction)
        //                .addModels(new ConfiguredModel(new BlockModelBuilder(Identifier.fromNamespaceAndPath(Reference.MOD_ID, "block/conveyor_" + type.getName().toLowerCase(Locale.ROOT) + "_" + direction.getName().toLowerCase(Locale.ROOT)), helper).parent(new ModelFile.UncheckedModelFile(type.getModel())).texture("2", type.getTexture()), 0, (int) direction.getOpposite().getHorizontalAngle(), false));
        //    }
        //}
        return generated;
    }

    private static void simpleBlock(BlockModelGenerators generators, Block block, Set<Block> generated) {
        if (!generated.add(block)) return;
        generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(getModel(block))));
    }

    public static void generateForBlock(BlockModelGenerators generators, RotatableBlock<?> rotatableBlock, Set<Block> generated) {
        if (!generated.add(rotatableBlock)) return;
        Identifier model = getModel(rotatableBlock);
        EnumProperty<Direction>[] properties = rotatableBlock.getRotationType().getProperties();
        if (properties.length > 0) {
            // TODO(26.1 port): the 1.21 builder added one partial state per rotation property; IF only uses the
            //  single-property FOUR_WAY / SIX_WAY rotation types, so only the first property is dispatched here.
            EnumProperty<Direction> property = properties[0];
            var dispatch = PropertyDispatch.initial(property);
            for (Direction allowedValue : property.getPossibleValues()) {
                int x = allowedValue.get2DDataValue() == -1 ? allowedValue.getOpposite().getAxisDirection().getStep() * 90 : 0;
                int y = (int) allowedValue.getOpposite().toYRot();
                Variant variant = BlockModelGenerators.plainModel(model)
                        .withXRot(quadrant(x))
                        .withYRot(quadrant(y));
                dispatch.select(allowedValue, BlockModelGenerators.variant(variant));
            }
            generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(rotatableBlock).with(dispatch));
        } else {
            generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(rotatableBlock, BlockModelGenerators.plainVariant(model)));
        }
    }

    private static Quadrant quadrant(int degrees) {
        return Quadrant.parseJson(Math.floorMod(degrees, 360));
    }
}
