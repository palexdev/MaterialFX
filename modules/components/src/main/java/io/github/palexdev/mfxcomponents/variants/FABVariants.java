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

import io.github.palexdev.mfxcomponents.controls.MFXFab;
import io.github.palexdev.mfxcomponents.controls.MFXFabMenu;
import io.github.palexdev.mfxcomponents.variants.api.Variant;

/// The variants of [MFXFab] and [MFXFabMenu]. The applied variant adds its name in lowercase to the component's style
/// classes, with hyphens instead of underscores, for example `.tonal-primary`, so that the theme can style it.
public class FABVariants {
    //================================================================================
    // Constructors
    //================================================================================
    private FABVariants() {}

    //================================================================================
    // Inner Classes
    //================================================================================

    /// The preset sizes of a [MFXFab], from the smallest to the largest, set through [MFXFab#setSize(SizeVariant)]. The
    /// default is [#S].
    public enum SizeVariant implements Variant {
        /// The old small FAB. M3 Expressive deprecated it, so prefer the other sizes.
        XS,

        /// The default, the standard size of the specs.
        S,

        /// The size recommended by the specs for most cases.
        M,

        /// The largest, for actions that need even more emphasis.
        L,
        ;

        @Override
        public String variantStyleClass() {
            return name().toLowerCase();
        }
    }

    /// The color styles of a [MFXFab], set through [MFXFab#setStyle(StyleVariant)]. The tonal ones use the container
    /// colors of the scheme and are softer, the others use the solid colors and have more contrast with the rest of the
    /// UI.
    ///
    /// [MFXFabMenu] accepts only [#PRIMARY], [#SECONDARY] and [#TERTIARY], and converts the tonal ones to them. It uses
    /// the tonal styles by itself, for its buttons and for the entry FAB while the menu is closed.
    public enum StyleVariant implements Variant {
        /// Uses the primary color. The default for [MFXFabMenu].
        PRIMARY,

        /// Uses the secondary color.
        SECONDARY,

        /// Uses the tertiary color.
        TERTIARY,

        /// Uses the primary container color. The default for [MFXFab].
        TONAL_PRIMARY,

        /// Uses the secondary container color.
        TONAL_SECONDARY,

        /// Uses the tertiary container color.
        TONAL_TERTIARY,
        ;

        @Override
        public String variantStyleClass() {
            return name().replace("_", "-").toLowerCase();
        }
    }
}
