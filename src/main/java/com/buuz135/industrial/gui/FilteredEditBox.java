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

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Edit box that reverts to the last valid value when the text stops matching the filter (EditBox lost its filter in
 * 26.x). The responder only receives valid values.
 */
public class FilteredEditBox extends EditBox {

    private Predicate<String> filter = value -> true;
    private Consumer<String> responder = value -> {
    };
    private String lastValid = "";
    private boolean reverting;

    public FilteredEditBox(Font font, int x, int y, int width, int height, Component message) {
        super(font, x, y, width, height, message);
        super.setResponder(this::onChanged);
    }

    public void setFilter(Predicate<String> filter) {
        this.filter = filter;
    }

    @Override
    public void setResponder(Consumer<String> responder) {
        this.responder = responder;
    }

    @Override
    public void setValue(String value) {
        if (filter.test(value)) lastValid = value;
        super.setValue(value);
    }

    private void onChanged(String value) {
        if (reverting) return;
        if (filter.test(value)) {
            lastValid = value;
            responder.accept(value);
        } else {
            reverting = true;
            try {
                super.setValue(lastValid);
            } finally {
                reverting = false;
            }
        }
    }
}
