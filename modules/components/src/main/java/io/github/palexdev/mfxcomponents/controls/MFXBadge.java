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

import io.github.palexdev.mfxcomponents.controls.MFXNavigationRail.MFXNavigationRailItem;
import io.github.palexdev.mfxcomponents.controls.MFXTabBar.MFXTab;
import javafx.scene.control.Label;

/// The data of an M3 badge, the indicator a component shows on its icon, or after its text, to signal notifications or
/// new content. [MFXNavigationRailItem] and [MFXTab] support it.
///
/// The record carries only the text. The node belongs to the skin of the component that shows the badge: the skin
/// builds it with [#buildNode()], updates it when the badge changes, and removes it when there is none. The text
/// decides the variant:
/// - `null`: no badge, see [#NONE]
/// - blank: the small badge, a dot, see [#SMALL]
/// - anything else: the large badge, which shows the text. M3 allows at most four characters, so counts above 999
///   should be shown as `999+`. The app formats the count.
///
/// For the large badge, the skin also activates the ':large' pseudo state on the node.
///
/// On an icon, the badge goes inside the icon's box, at fixed offsets from its top right corner: [#SMALL_OFFSET] on
/// both axes for the small badge, [#LARGE_OFFSET_X] and [#LARGE_OFFSET_Y] for the large one. The large badge keeps its
/// left edge there and grows to the right as the text gets longer. When the badge follows a text, it sits [#TEXT_GAP]
/// after it. Each component's skin says where it puts the badge.
public record MFXBadge(String text) {

    //================================================================================
    // Properties
    //================================================================================

    /// No badge. Components remove the badge node when they get this or `null`.
    public static final MFXBadge NONE = new MFXBadge(null);
    /// The small badge, a dot.
    public static final MFXBadge SMALL = new MFXBadge("");

    /// Distance of the small badge's bottom left corner from the icon's top right corner, on both axes, toward the
    /// inside of the icon.
    public static final double SMALL_OFFSET = 6.0;
    /// Distance of the large badge's left edge from the icon's right edge, toward the inside of the icon.
    public static final double LARGE_OFFSET_X = 12.0;
    /// Distance of the large badge's bottom edge from the icon's top edge, toward the inside of the icon.
    public static final double LARGE_OFFSET_Y = 14.0;
    /// Gap between a text and the badge that follows it.
    public static final double TEXT_GAP = 4.0;

    //================================================================================
    // Methods
    //================================================================================

    /// Creates a badge with the given text, see the class docs for how the text decides the variant.
    public static MFXBadge badge(String text) {
        return new MFXBadge(text);
    }

    /// Builds a new badge node, a [Label] with the `.mfx-badge` style class. The default `.label` class stays, so
    /// themes that style all labels, for example with a global font, apply to badges too.
    public static Label buildNode() {
        Label badge = new Label();
        badge.getStyleClass().add("mfx-badge");
        return badge;
    }
}
