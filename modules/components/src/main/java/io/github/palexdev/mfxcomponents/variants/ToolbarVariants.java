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

package io.github.palexdev.mfxcomponents.variants;

import io.github.palexdev.mfxcomponents.controls.MFXToolbar;
import io.github.palexdev.mfxcomponents.variants.api.Variant;

/// The variants of [MFXToolbar], set through [MFXToolbar#setStyle(ToolbarVariants)]. The applied variant adds its name
/// in lowercase to the toolbar's style classes, for example `.floating`, so that the theme can style it.
public enum ToolbarVariants implements Variant {

    /// The default, applied by [MFXToolbar#defaultVariants()]. It has square corners and no shadow, and the theme sets
    /// an infinite max width on it, so that the parent can stretch it to the full width of the window.
    DOCKED,

    /// For toolbars above the content. It has fully rounded corners and a shadow, and it is as big as its items.
    FLOATING
    ;

    @Override
    public String variantStyleClass() {
        return name().toLowerCase();
    }
}
