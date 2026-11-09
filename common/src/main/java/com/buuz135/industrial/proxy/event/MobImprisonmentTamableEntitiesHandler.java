package com.buuz135.industrial.proxy.event;

import com.buuz135.industrial.item.MobImprisonmentToolItem;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

public class MobImprisonmentTamableEntitiesHandler {
    /**
     * Intercepts entities that normally perform special vanilla interactions on right-click (such as villagers opening
     * a trade GUI, animals sitting, or horses being mounted). When the MobImprisonmentTool is used, the vanilla
     * interaction is cancelled and replaced by the capture logic.
     *
     * @return the result to cancel the interaction with, or null to let it continue
     */
    @Nullable
    public static InteractionResult onEntityInteract(Player player, ItemStack stack, Entity target) {
        if (player.level().isClientSide()) return null;

        if (!stack.isEmpty() && stack.getItem() instanceof MobImprisonmentToolItem item) {
            if (target instanceof Villager
                    || target instanceof TamableAnimal
                    || target instanceof AbstractHorse) {
                item.capture(stack, (LivingEntity) target, player);
                return InteractionResult.SUCCESS;
            }
        }
        return null;
    }
}
