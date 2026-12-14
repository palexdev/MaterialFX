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

import io.github.palexdev.mfxcomponents.controls.MFXProgressIndicator;
import io.github.palexdev.mfxcomponents.variants.api.Variant;

/// The variants of [MFXProgressIndicator]. The applied variant adds its name in lowercase to the indicator's style
/// classes, for example `.linear`, so that the theme can style it.
public class ProgressIndicatorVariants {
    //================================================================================
    // Constructors
    //================================================================================
    private ProgressIndicatorVariants() {}

    //================================================================================
    // Inner Classes
    //================================================================================

    /// The shapes of a progress indicator, set through [MFXProgressIndicator#setShape(ShapeVariant)]. Each has its own
    /// skin, so changing the shape replaces the skin.
    public enum ShapeVariant implements Variant {
        /// The default, a horizontal bar. It is meant to be stretched by its parent, for example along the edge of a
        /// container.
        LINEAR,

        /// A ring, for compact spaces or for the center of an empty area.
        CIRCULAR,
        ;

        @Override
        public String variantStyleClass() {
            return name().toLowerCase();
        }
    }

    /// The thicknesses of a progress indicator, from the thinnest to the thickest, set through
    /// [MFXProgressIndicator#setSize(SizeVariant)]. The default is [#S]. The height of a linear indicator and the
    /// diameter of a circular one are computed from the thickness, so this resizes the whole component.
    public enum SizeVariant implements Variant {
        S,
        M,
        L,
        ;

        @Override
        public String variantStyleClass() {
            return name().toLowerCase();
        }
    }

    /// Determines whether the active part of a progress indicator is a wave, set through
    /// [MFXProgressIndicator#setWave(WaveVariant)]. The track is never wavy.
    public enum WaveVariant implements Variant {
        /// The default. A straight line or a plain arc, better for small or dense layouts.
        FLAT,

        /// A more expressive alternative, for prominent and longer waits.
        WAVY,
        ;

        @Override
        public String variantStyleClass() {
            return name().toLowerCase();
        }
    }
}
