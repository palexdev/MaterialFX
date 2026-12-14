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
import io.github.palexdev.mfxcomponents.controls.base.MFXToggle;
import io.github.palexdev.mfxcomponents.skins.MFXNavigationItemSkin;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;
import io.github.palexdev.mfxcore.utils.fx.PseudoClasses;
import io.github.palexdev.mfxresources.icon.MFXFontIcon;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;

import static io.github.palexdev.mfxcore.controls.MFXStyleable.styleClasses;

/// A destination of [MFXNavigationBar] and [MFXNavigationRail]. Extends [MFXToggle], uses [MFXNavigationItemSkin] as
/// its default skin. The default CSS style class is `.mfx-nav-item`.
///
/// An item shows an icon and a text. The selection indicator and the interaction states are drawn behind the icon only
/// (behind the icon and the text when expanded), not on the whole item. The layout depends on [#expandedProperty()],
/// which is managed by the bar or the rail that holds the item.
public class MFXNavigationItem extends MFXToggle {

    private final BooleanProperty expanded = new SimpleBooleanProperty(false) {
        @Override
        protected void invalidated() {
            PseudoClasses.setOn(MFXNavigationItem.this, "expanded", get());
        }
    };
    private final ObjectProperty<MFXBadge> badge = new SimpleObjectProperty<>();

    public MFXNavigationItem() {}

    public MFXNavigationItem(String text) {
        super(text);
    }

    /// Creates an item with the given text and icon. Any node is accepted as icon, see [#setIcon(String)] for font
    /// icons.
    public MFXNavigationItem(String text, Node icon) {
        super(text, icon);
    }

    @Override
    public Supplier<MFXSkinBase<? extends Node>> defaultSkinFactory() {
        return () -> new MFXNavigationItemSkin(this);
    }

    @Override
    public List<String> defaultStyleClasses() {
        return styleClasses("mfx-nav-item");
    }

    public boolean isExpanded() {
        return expanded.get();
    }

    /// Specifies whether the item uses the expanded layout. This also de-/activates the ':expanded' pseudo state.
    ///
    /// It is bound to [MFXNavigationBase#expandedProperty()] while the item belongs to a bar or a rail, so it should not
    /// be set directly.
    public BooleanProperty expandedProperty() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        this.expanded.set(expanded);
    }

    public MFXBadge getBadge() {
        return badge.get();
    }

    /// Specifies the badge shown on the item: [MFXBadge#SMALL] for a dot, [MFXBadge#badge(String)] for a short
    /// label, `null` or [MFXBadge#NONE] for none. M3 limits the label to four characters, so counts above 999
    /// should be shown as `999+`. Where the badge goes depends on the layout, see [MFXNavigationItemSkin].
    public ObjectProperty<MFXBadge> badgeProperty() {
        return badge;
    }

    public void setBadge(MFXBadge badge) {
        this.badge.set(badge);
    }

    /// Convenience method to set a [MFXFontIcon] with the given name as the icon.
    public MFXNavigationItem setIcon(String name) {
        setGraphic(new MFXFontIcon(name));
        return this;
    }
}
