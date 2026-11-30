/*
 * Copyright (C) 2026 Parisi Alessandro - alessandro.parisi406@gmail.com
 * This file is part of MaterialFX (https://github.com/palexdev/MaterialFX)
 *
 * MaterialFX is free software: you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public License
 * as published by the Free Software Foundation; either version 3 of the License,
 * or (at your option) any later version.
 *
 * MaterialFX is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with MaterialFX. If not, see <http://www.gnu.org/licenses/>.
 */

package io.github.palexdev.mfxcomponents.controls;

import java.util.List;
import java.util.function.Supplier;

import io.github.palexdev.mfxcomponents.controls.base.MFXToggle;
import io.github.palexdev.mfxcomponents.skins.MFXSwitchSkin;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;
import javafx.scene.Node;

import static io.github.palexdev.mfxcore.controls.MFXStyleable.styleClasses;

/// Custom implementation of a switch which extends [MFXToggle] and has its own skin [MFXSwitchSkin].<br >
/// The default style class of this component is: '.mfx-switch'.
///
/// Like [MFXRadioButton], a switch is either on or off, so this class adds nothing on top of the API already offered by
/// [MFXToggle]: the on state is simply the [#selectedProperty()].
///
/// The handle can optionally show an icon. It is specified entirely from CSS, through the `-mfx-icon` property of the
/// `.mfx-icon-wrapper` node, so that a different icon can be used for each state with the `:selected` pseudo-class.
/// See [MFXSwitchSkin].
public class MFXSwitch extends MFXToggle {

    //================================================================================
    // Constructors
    //================================================================================

    public MFXSwitch() {
        this("Switch");
    }

    public MFXSwitch(String text) {
        super(text);
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    public Supplier<MFXSkinBase<? extends Node>> defaultSkinFactory() {
        return () -> new MFXSwitchSkin(this);
    }

    @Override
    public List<String> defaultStyleClasses() {
        return styleClasses("mfx-switch");
    }
}
