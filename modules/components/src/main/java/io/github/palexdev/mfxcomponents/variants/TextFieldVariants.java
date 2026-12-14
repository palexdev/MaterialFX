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

import io.github.palexdev.mfxcomponents.controls.MFXTextField;
import io.github.palexdev.mfxcomponents.variants.api.Variant;

/// The variants of [MFXTextField], set through [MFXTextField#setStyle(TextFieldVariants)]. The applied variant adds its
/// name in lowercase to the field's style classes, for example `.outlined`, so that the theme can style it.
public enum TextFieldVariants implements Variant {
    /// The default, applied by [MFXTextField#defaultVariants()]. The container has a background and a line at the
    /// bottom, and the label floats inside it, above the text. It has more emphasis, so it stands out when surrounded
    /// by other content.
    FILLED,

    /// The container has no background, and a border on all sides. The label floats on the top border, which is cut to
    /// make room for it. It has less emphasis, which keeps the layout lighter in forms with many fields.
    OUTLINED;

    @Override
    public String variantStyleClass() {
        return name().toLowerCase();
    }
}
