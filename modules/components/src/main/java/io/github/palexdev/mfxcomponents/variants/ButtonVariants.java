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

import io.github.palexdev.mfxcomponents.controls.MFXButton;
import io.github.palexdev.mfxcomponents.controls.MFXButtonsGroup;
import io.github.palexdev.mfxcomponents.controls.MFXIconButton;
import io.github.palexdev.mfxcomponents.controls.MFXSplitButton;
import io.github.palexdev.mfxcomponents.variants.api.Variant;

/// The variants of [MFXButton], [MFXIconButton], [MFXSplitButton] and [MFXButtonsGroup]. Some components don't support
/// all of them, the docs of each variant list the exceptions.
///
/// The applied variant adds its name in lowercase to the component's style classes, for example `.filled`, so that the
/// theme can style it.
public class ButtonVariants {
    //================================================================================
    // Constructors
    //================================================================================
    private ButtonVariants() {}

    //================================================================================
    // Inner Classes
    //================================================================================

    /// The types of button group, set through [MFXButtonsGroup#setGroupType(GroupVariant)].
    public enum GroupVariant implements Variant {
        /// The default. The buttons are spaced apart, and when one is pressed it expands while its neighbors shrink to
        /// make room for it. Meant for a set of related actions.
        STANDARD,

        /// The buttons almost touch, and only the outer corners of the group are fully rounded, so that it reads as a
        /// single control. Meant for choosing among options, with toggles.
        CONNECTED,
        ;

        @Override
        public String variantStyleClass() {
            return name().toLowerCase();
        }
    }

    /// The shapes of a button, set through [MFXButton#setShape(ShapeVariant)]. A selected toggle takes the opposite
    /// shape.
    ///
    /// [MFXSplitButton] doesn't support them, because its two halves must keep the split shape.
    public enum ShapeVariant implements Variant {
        /// The default. The corners are fully rounded.
        ROUNDED,

        /// The corners are only slightly rounded, with a radius that grows with the [SizeVariant].
        SQUARED,
        ;

        @Override
        public String variantStyleClass() {
            return name().toLowerCase();
        }
    }

    /// The preset sizes of a button, from the smallest to the largest, set through [MFXButton#setSize(SizeVariant)].
    /// They determine the height, the padding, and the size of the text and icon. The default is [#S], which fits most
    /// layouts. The larger ones are for prominent actions.
    ///
    /// In a [MFXButtonsGroup] the size applies to all the buttons, and also determines the space between them.
    public enum SizeVariant implements Variant {
        XS,
        S,
        M,
        L,
        XL,
        ;

        @Override
        public String variantStyleClass() {
            return name().toLowerCase();
        }
    }

    /// The color styles of a button, set through [MFXButton#setStyle(StyleVariant)]. They differ mainly in emphasis,
    /// which should match the importance of the action.
    public enum StyleVariant implements Variant {
        /// A light container with a shadow, to separate the button from a busy background. [MFXIconButton] doesn't
        /// support it and falls back to its standard style, which has no container and no style class.
        ELEVATED,

        /// The default, except for [MFXIconButton]. It has the highest emphasis, for the most important action.
        FILLED,

        /// A border and no background. It has medium emphasis, for example for the alternative to a filled button.
        OUTLINED,

        /// No container, it appears only on interaction. It has the lowest emphasis, for optional actions.
        /// [MFXIconButton] doesn't support it and falls back to its standard style, [MFXSplitButton] and
        /// [MFXButtonsGroup] fall back to [#FILLED].
        TEXT,

        /// A softer background than [#FILLED]. It has slightly less emphasis, for actions that matter but are not the
        /// primary one.
        TONAL,
        ;

        @Override
        public String variantStyleClass() {
            return name().toLowerCase();
        }
    }

    /// The widths of a [MFXIconButton], set through [MFXIconButton#setWidth(WidthVariant)]. They change the horizontal
    /// padding around the icon, while the height depends only on the [SizeVariant]. Other buttons don't support them.
    public enum WidthVariant implements Variant {
        /// The button is as wide as it is tall. This removes the variant, so there is no `.default` style class.
        DEFAULT,

        /// Narrower than it is tall, for tighter layouts.
        NARROW,

        /// Wider than it is tall, for roomier layouts.
        WIDE,
        ;

        @Override
        public String variantStyleClass() {
            return name().toLowerCase();
        }
    }
}
