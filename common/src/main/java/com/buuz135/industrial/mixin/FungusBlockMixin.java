package com.buuz135.industrial.mixin;

import com.buuz135.industrial.module.ModuleAgricultureHusbandry;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.NetherFungusBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NetherFungusBlock.class)
public class FungusBlockMixin {
    @WrapOperation(method = "isValidBonemealTarget", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Ljava/lang/Object;)Z"))
    private boolean allowBonemealOnHydroponicBed(BlockState instance, Object block, Operation<Boolean> original) {
        // 26.1: the checked state is the receiver itself (the block below the fungus).
        return original.call(instance, block) || instance.is(ModuleAgricultureHusbandry.HYDROPONIC_BED.getBlock());
    }
}
