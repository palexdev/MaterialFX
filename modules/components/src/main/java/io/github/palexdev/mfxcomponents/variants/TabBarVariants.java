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

import io.github.palexdev.mfxcomponents.controls.MFXTabBar;
import io.github.palexdev.mfxcomponents.variants.api.Variant;

/// The variants of [MFXTabBar], set through [MFXTabBar#setStyle(TabBarVariants)]. The applied variant adds its name in
/// lowercase to the bar's style classes, for example `.secondary`, so that the theme can style the bar and its tabs.
public enum TabBarVariants implements Variant {
    /// The default, applied by [MFXTabBar#defaultVariants()]. The indicator fits the selected tab's content and has
    /// rounded top corners, and the selected tab's text and icon use the primary color.
    PRIMARY,

    /// For tabs within a content area, below the primary ones. The indicator is thinner and spans the whole tab, and the
    /// selected tab's text and icon use the on-surface color.
    SECONDARY;

    @Override
    public String variantStyleClass() {
        return name().toLowerCase();
    }
}
