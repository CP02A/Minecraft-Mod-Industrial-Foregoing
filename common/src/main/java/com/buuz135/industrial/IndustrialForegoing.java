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
package com.buuz135.industrial;

import com.buuz135.industrial.module.*;
import com.buuz135.industrial.platform.IFServices;
import com.buuz135.industrial.proxy.CommonProxy;
import com.buuz135.industrial.proxy.network.*;
import com.buuz135.industrial.recipe.LaserDrillRarity;
import com.buuz135.industrial.registry.IFRegistries;
import com.buuz135.industrial.utils.IFAttachments;
import com.buuz135.industrial.utils.IFFakePlayer;
import com.buuz135.industrial.utils.Reference;
import com.hrznstudio.titanium.module.ModuleController;
import com.hrznstudio.titanium.network.NetworkHandler;
import com.hrznstudio.titanium.network.locator.PlayerInventoryFinder;
import com.hrznstudio.titanium.platform.Services;
import com.hrznstudio.titanium.reward.Reward;
import com.hrznstudio.titanium.reward.RewardGiver;
import com.hrznstudio.titanium.reward.RewardManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Common entry point of Industrial Foregoing, created by the loader entry points.
 */
public class IndustrialForegoing extends ModuleController {

    public static NetworkHandler NETWORK = new NetworkHandler(Reference.MOD_ID);
    public static Logger LOGGER = LogManager.getLogger(Reference.MOD_ID);
    public static IndustrialForegoing INSTANCE;
    public static Reward CAT_EARS;
    public static List<String> OWN_MODS_LOADED = new ArrayList<>();

    static {
        // Custom registries must exist before the modules register their content.
        IFRegistries.init();
    }

    public IndustrialForegoing() {
        super(Reference.MOD_ID);
        IFAttachments.init();
        NETWORK.registerMessage("conveyor_button_interact", ConveyorButtonInteractMessage.class);
        NETWORK.registerMessage("conveyor_splitting_sync_entity", ConveyorSplittingSyncEntityMessage.class);
        NETWORK.registerMessage("special_particle", SpecialParticleMessage.class);
        NETWORK.registerMessage("backpack_sync", BackpackSyncMessage.class);
        NETWORK.registerMessage("backpack_open", BackpackOpenMessage.class);
        NETWORK.registerMessage("backpack_opened", BackpackOpenedMessage.class);
        NETWORK.registerMessage("transporter_sync", TransporterSyncMessage.class);
        NETWORK.registerMessage("transporter_button_interact", TransporterButtonInteractMessage.class);
        NETWORK.registerMessage("plunger_player_hit", PlungerPlayerHitMessage.class);
        CommonProxy proxy = new CommonProxy();
        Services.PLATFORM.onCommonSetup(Reference.MOD_ID, proxy::run);

        RewardGiver giver = RewardManager.get().getGiver(UUID.fromString("d28b7061-fb92-4064-90fb-7e02b95a72a6"), "Buuz135");
        try {
            CAT_EARS = new Reward(Identifier.fromNamespaceAndPath(Reference.MOD_ID, "cat_ears"), new URL("https://raw.githubusercontent.com/Buuz135/Industrial-Foregoing/master/contributors.json"), () -> iDist -> {
            }, new String[]{"normal", "cat", "spooky", "snowy"});
            giver.addReward(CAT_EARS);
        } catch (MalformedURLException e) {
            LOGGER.catching(e);
        }

        LaserDrillRarity.init();
        PlayerInventoryFinder.init();

        OWN_MODS_LOADED = IFServices.PLATFORM.getModNamesByAuthor("Buuz135");
    }

    public static net.minecraft.server.level.ServerPlayer getFakePlayer(Level world, BlockPos pos, String uuid) {
        net.minecraft.server.level.ServerPlayer player = IFFakePlayer.get(world, uuid);
        if (player != null) player.snapTo(pos.getX(), pos.getY(), pos.getZ(), 90, 90);
        return player;
    }

    @Override
    protected void initModules() {
        INSTANCE = this;


        new ModuleCore().generateFeatures(getRegistries());
        new ModuleTool().generateFeatures(getRegistries());
        new ModuleTransportStorage().generateFeatures(getRegistries());
        new ModuleGenerator().generateFeatures(getRegistries());
        new ModuleAgricultureHusbandry().generateFeatures(getRegistries());
        new ModuleResourceProduction().generateFeatures(getRegistries());
        new ModuleMisc().generateFeatures(getRegistries());

        this.addCreativeTab("core", () -> new ItemStack(ModuleCore.DISSOLUTION_CHAMBER.getBlock()), Reference.MOD_ID + "_core", ModuleCore.TAB_CORE);
        this.addCreativeTab("ag_hus", () -> new ItemStack(ModuleAgricultureHusbandry.PLANT_SOWER.getBlock()), Reference.MOD_ID + "_ag_hus", ModuleAgricultureHusbandry.TAB_AG_HUS);
        this.addCreativeTab("transport", () -> new ItemStack(ModuleTransportStorage.CONVEYOR.getBlock()), Reference.MOD_ID + "_transport", ModuleTransportStorage.TAB_TRANSPORT);
        this.addCreativeTab("resource_production", () -> new ItemStack(ModuleResourceProduction.WATER_CONDENSATOR.getBlock()), Reference.MOD_ID + "_resource_production", ModuleResourceProduction.TAB_RESOURCE);
        this.addCreativeTab("generator", () -> new ItemStack(ModuleGenerator.PITIFUL_GENERATOR.getBlock()), Reference.MOD_ID + "_generator", ModuleGenerator.TAB_GENERATOR);
        this.addCreativeTab("misc", () -> new ItemStack(ModuleMisc.ENCHANTMENT_FACTORY.getBlock()), Reference.MOD_ID + "_misc", ModuleMisc.TAB_MISC);
        this.addCreativeTab("tool", () ->  new ItemStack(ModuleTool.INFINITY_DRILL.get()), Reference.MOD_ID + "_tool", ModuleTool.TAB_TOOL);
    }
}
