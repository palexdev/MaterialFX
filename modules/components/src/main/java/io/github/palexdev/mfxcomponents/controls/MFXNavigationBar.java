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

import io.github.palexdev.mfxcomponents.controls.base.MFXNavigationBase;
import io.github.palexdev.mfxcomponents.skins.MFXNavigationBarSkin;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;
import javafx.scene.Node;

import static io.github.palexdev.mfxcore.controls.MFXStyleable.styleClasses;

/// Implementation of Material Design's 'Navigation bar' (Expressive, called 'Flexible navigation bar' in the specs).
/// Extends [MFXNavigationBase], which handles the items and their selection, and uses [MFXNavigationBarSkin] as its
/// default skin. The default CSS style class is `.mfx-nav-bar`.
///
/// The bar is a row of [MFXNavigationItems][MFXNavigationItem] that goes at the bottom of small and medium windows. In
/// larger ones a [MFXNavigationRail] takes its place, and can use the same items.
///
/// #### Layout
///
/// The bar has two layouts, chosen by [#expandedProperty()]:
/// - by default, the one for small windows: the icons are above the text, and the items split the bar's width in equal
///   parts
/// - when expanded, the one for medium windows: the icons are before the text, and the items are grouped in the center
///
/// The bar never changes layout by itself. If the layout should follow the size of the window, bind
/// [#expandedProperty()] to the bar's width. The change is not animated.
///
/// #### Badges
///
/// The badges sit on the icon in both layouts, see [MFXNavigationItem#badgeProperty()]. When the bar is expanded,
/// prefer the small ones: a large badge can cover the beginning of the text.
public class MFXNavigationBar extends MFXNavigationBase {

    //================================================================================
    // Constructors
    //================================================================================

    public MFXNavigationBar(MFXNavigationItem... items) {
        super(items);
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    public Supplier<MFXSkinBase<? extends Node>> defaultSkinFactory() {
        return () -> new MFXNavigationBarSkin(this);
    }

    @Override
    public MFXNavigationBar addItem(String text, String iconName, Runnable action) {
        super.addItem(text, iconName, action);
        return this;
    }

    @Override
    public List<String> defaultStyleClasses() {
        return styleClasses("mfx-nav-bar");
    }
}
