package com.buuz135.industrial.item.infinity;

import com.buuz135.industrial.gui.component.ItemStackTankScreenAddon;
import com.buuz135.industrial.utils.IFAttachments;
import com.hrznstudio.titanium.api.IFactory;
import com.hrznstudio.titanium.api.client.IScreenAddon;
import com.hrznstudio.titanium.api.client.IScreenAddonProvider;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import com.hrznstudio.titanium.fluid.TitaniumFluidStack;
import com.hrznstudio.titanium.api.transfer.IFluidStorage;
import com.buuz135.industrial.utils.FluidTank;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.Predicate;

public class InfinityTankStorage implements IFluidStorage, IScreenAddonProvider {


    private final ItemStack stack;
    private List<TankDefinition> tanks;
    private HashMap<String, FluidTank> tankMap;

    public InfinityTankStorage(ItemStack stack, TankDefinition... tanks) {
        this.stack = stack;
        this.tanks = List.of(tanks);
        this.tankMap = new HashMap<>();
        var component = stack.getOrDefault(IFAttachments.INFINITY_TANKS, new CompoundTag());
        for (TankDefinition tankDefinition : this.tanks) {
            var tank = new FluidTank(tankDefinition.capacity(), tankDefinition.filter());
            if (component.contains(tankDefinition.name())) {
                tank.setFluid(com.buuz135.industrial.utils.IFCompat.loadFluid(IFAttachments.registryAccess(), component.getCompoundOrEmpty(tankDefinition.name())));
            }
            tankMap.put(tankDefinition.name(), tank);
        }
    }

    public ItemStack getContainer() {
        return stack;
    }

    @Override
    public com.hrznstudio.titanium.api.transfer.IFluidTank getTank(int i) {
        var tank = this.tankMap.get(this.tanks.get(i).name());
        var definition = this.tanks.get(i);
        return new com.hrznstudio.titanium.api.transfer.IFluidTank() {
            @Override
            public TitaniumFluidStack getFluid() {
                return tank.getFluid();
            }

            @Override
            public void setFluid(TitaniumFluidStack fluid) {
                tank.setFluid(fluid);
            }

            @Override
            public int getCapacity() {
                return tank.getCapacity();
            }

            @Override
            public boolean canFill(TitaniumFluidStack fluid) {
                return definition.insert() && tank.isFluidValid(fluid);
            }

            @Override
            public boolean canDrain(TitaniumFluidStack fluid) {
                return definition.extract();
            }

            @Override
            public void onContentsChanged() {
                save();
            }
        };
    }

    @Override
    public int getTanks() {
        return this.tanks.size();
    }

    @Override
    public TitaniumFluidStack getFluidInTank(int i) {
        return this.tankMap.get(this.tanks.get(i).name()).getFluid();
    }

    @Override
    public int getTankCapacity(int i) {
        return tanks.get(i).capacity();
    }

    @Override
    public boolean isFluidValid(int i, TitaniumFluidStack fluidStack) {
        return this.tankMap.get(this.tanks.get(i).name()).isFluidValid(fluidStack);
    }

    @Override
    public int fill(TitaniumFluidStack fluidStack, boolean simulate) {
        for (TankDefinition tankDefinition : this.tanks) {
            if (!tankDefinition.insert()) continue;
            var tank = tankMap.get(tankDefinition.name());
            var filled = tank.fill(fluidStack, simulate);
            if (filled > 0) {
                if (!simulate) {
                    save();
                }
                return filled;
            }
        }
        return 0;
    }

    @Override
    public TitaniumFluidStack drain(TitaniumFluidStack fluidStack, boolean simulate) {
        for (TankDefinition tankDefinition : this.tanks) {
            if (!tankDefinition.extract()) continue;
            var tank = tankMap.get(tankDefinition.name());
            var drained = tank.drain(fluidStack, simulate);
            if (!drained.isEmpty()) {
                if (!simulate) {
                    save();
                }
                return drained;
            }
        }
        return TitaniumFluidStack.EMPTY;
    }

    @Override
    public TitaniumFluidStack drain(int i, boolean simulate) {
        for (TankDefinition tankDefinition : this.tanks) {
            if (!tankDefinition.extract()) continue;
            var tank = tankMap.get(tankDefinition.name());
            var drained = tank.drain(i, simulate);
            if (!drained.isEmpty()) {
                if (!simulate) {
                    save();
                }
                return drained;
            }
        }
        return TitaniumFluidStack.EMPTY;
    }

    public void save() {
        var component = new CompoundTag();
        for (TankDefinition tankDefinition : this.tanks) {
            var tank = tankMap.get(tankDefinition.name());
            component.put(tankDefinition.name(), com.buuz135.industrial.utils.IFCompat.saveFluid(IFAttachments.registryAccess(), tank.getFluid()));
        }
        this.stack.set(IFAttachments.INFINITY_TANKS, component);
    }

    @Override
    public @NotNull List<IFactory<?>> getScreenAddons() {
        List<IFactory<?>> list = new ArrayList<>();
        for (int i = 0; i < this.tanks.size(); i++) {
            var tankDefinition = this.tanks.get(i);
            int finalI = i;
            list.add(() -> new ItemStackTankScreenAddon(tankDefinition.x, tankDefinition.y, this, finalI, tankDefinition.type, tankDefinition.definedFluidStack));
        }
        return list;
    }

    public record TankDefinition(String name, int capacity, int x, int y, Predicate<TitaniumFluidStack> filter, boolean extract,
                                 boolean insert, FluidTankComponent.Type type, TitaniumFluidStack definedFluidStack) {
    }
}
