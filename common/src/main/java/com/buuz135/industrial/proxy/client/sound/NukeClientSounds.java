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
 * FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR
 * OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER
 * DEALINGS IN THE SOFTWARE.
 */
package com.buuz135.industrial.proxy.client.sound;

import com.buuz135.industrial.entity.InfinityNukeEntity;
import com.buuz135.industrial.module.ModuleTool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundSource;

/**
 * Client side sounds of the {@link InfinityNukeEntity}. Kept out of the entity so a dedicated server never loads
 * client classes while verifying it.
 */
public class NukeClientSounds {

    private TickeableSound chargingSound;
    private TickeableSound explodingSound;

    /**
     * @param state the sound state kept by the entity, or null on the first call
     * @return the sound state to keep
     */
    public static Object tick(InfinityNukeEntity entity, Object state) {
        NukeClientSounds sounds = state instanceof NukeClientSounds existing ? existing : new NukeClientSounds();
        sounds.tick(entity);
        return sounds;
    }

    public static void playArming(InfinityNukeEntity entity) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(ModuleTool.NUKE_ARMING.get(), SoundSource.BLOCKS, 1, 1, Minecraft.getInstance().level.getRandom(), entity.blockPosition()));
    }

    private void tick(InfinityNukeEntity entity) {
        if (chargingSound == null && entity.isDataExploding()) {
            Minecraft.getInstance().getSoundManager().play(chargingSound = new TickeableSound(entity.level(), entity.blockPosition(), ModuleTool.NUKE_CHARGING.get(), entity.getRadius(), 10, entity.level().getRandom()));
        }
        if (chargingSound != null) {
            chargingSound.setDistance(entity.getRadius());
            chargingSound.increase();
            if (!Minecraft.getInstance().getSoundManager().isActive(chargingSound) && explodingSound == null) {
                explodingSound = new TickeableSound(entity.level(), entity.blockPosition(), ModuleTool.NUKE_EXPLOSION.get(), entity.getRadius(), 10, entity.level().getRandom());
                explodingSound.setPitch(1);
                Minecraft.getInstance().getSoundManager().play(explodingSound);
            }
        }
    }
}
