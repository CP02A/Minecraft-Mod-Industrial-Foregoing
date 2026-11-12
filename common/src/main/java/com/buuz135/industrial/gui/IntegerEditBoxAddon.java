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
package com.buuz135.industrial.gui;

import com.hrznstudio.titanium.Titanium;
import com.hrznstudio.titanium.api.client.IScreenAddon;
import com.hrznstudio.titanium.client.screen.addon.WidgetScreenAddon;
import com.hrznstudio.titanium.network.locator.instance.TileEntityLocatorInstance;
import com.hrznstudio.titanium.network.messages.ButtonClickNetworkMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.function.IntSupplier;

/**
 * Screen addon with an integer edit box that sends its value to the tile as a button message. Lives in its own class
 * so the tiles don't reference client widgets (a dedicated server can't load them while verifying the tile).
 */
public final class IntegerEditBoxAddon {

    private IntegerEditBoxAddon() {
    }

    /**
     * @param value          the current value, shown by the edit box
     * @param allowNegative  whether a lone "-" may be typed
     * @param buttonId       the button message id the tile handles
     * @param key            the key of the integer in the message
     */
    public static IScreenAddon create(int x, int y, BlockPos tilePos, IntSupplier value, boolean allowNegative, int buttonId, String key) {
        var edit = new FilteredEditBox(Minecraft.getInstance().font, 80, 26, 40, 12, Component.literal(value.getAsInt() + "")) {
            @Override
            public String getValue() {
                return value.getAsInt() + "";
            }
        };
        edit.setValue(value.getAsInt() + "");
        edit.setFilter(string -> {
            if (string.isEmpty() || (allowNegative && string.equals("-"))) return true;
            try {
                Integer.decode(string);
                return true;
            } catch (NumberFormatException e) {
                return false;
            }
        });
        edit.setResponder(string -> {
            if (!string.isEmpty() && !(allowNegative && string.equals("-"))) {
                CompoundTag compoundTag = new CompoundTag();
                compoundTag.putInt(key, Integer.decode(string));
                Titanium.NETWORK.sendToServer(new ButtonClickNetworkMessage(new TileEntityLocatorInstance(tilePos), buttonId, compoundTag));
            }
        });
        return new WidgetScreenAddon(x, y, edit);
    }
}
