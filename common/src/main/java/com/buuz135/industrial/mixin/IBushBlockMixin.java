package com.buuz135.industrial.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(VegetationBlock.class) // 26.1: mayPlaceOn moved up from BushBlock to VegetationBlock
public interface IBushBlockMixin {
    @Invoker("mayPlaceOn")
    boolean industrialforegoing$invokeMayPlaceOn(BlockState state, BlockGetter level, BlockPos pos);
}
