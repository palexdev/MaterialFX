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

import io.github.palexdev.mfxcomponents.skins.MFXToolbarSkin;
import io.github.palexdev.mfxcomponents.variants.ToolbarVariants;
import io.github.palexdev.mfxcomponents.variants.api.Variant;
import io.github.palexdev.mfxcomponents.variants.api.VariantsHandler;
import io.github.palexdev.mfxcomponents.variants.api.WithVariants;
import io.github.palexdev.mfxcore.base.properties.styleable.StyleableBooleanProperty;
import io.github.palexdev.mfxcore.base.properties.styleable.StyleableDoubleProperty;
import io.github.palexdev.mfxcore.base.properties.styleable.StyleableObjectProperty;
import io.github.palexdev.mfxcore.controls.MFXBehavior;
import io.github.palexdev.mfxcore.controls.MFXControl;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;
import io.github.palexdev.mfxcore.popups.menu.MFXMenuItem;
import io.github.palexdev.mfxcore.utils.fx.PropUtils;
import io.github.palexdev.mfxcore.utils.fx.StyleUtils;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.css.CssMetaData;
import javafx.css.Styleable;
import javafx.css.StyleablePropertyFactory;
import javafx.geometry.Orientation;
import javafx.scene.Node;

import static io.github.palexdev.mfxcore.controls.MFXStyleable.styleClasses;

/// Implementation of Material Design's 'Toolbars'. Extends [MFXControl], uses [MFXToolbarSkin] as its default skin and
/// has no behavior of its own. The default CSS style class is `.mfx-toolbar`.
///
/// The toolbar is a list of nodes, see [#getItems()], placed one after the other in a row or in a column depending on
/// the [#orientationProperty()]. They are usually icon buttons, but any node is accepted.
///
/// #### Docked and floating
///
/// Docked toolbars span the full width of the window, usually at the bottom, and hold actions that stay the same from
/// page to page. Floating toolbars sit above the content and hold actions on that content. Each is a [ToolbarVariants]
/// value, set through [#setStyle(ToolbarVariants)], and [#defaultVariants()] applies the docked one upon
/// initialization.
///
/// The variant changes only the look. Placing the toolbar in the window is up to the user, for example at the bottom of
/// a `BorderPane` when docked, or in a `StackPane` with the content when floating.
///
/// #### Overflow
///
/// The actions that don't fit, or that are less important, can go in a menu, see [#getOverflowItems()]. While the list
/// is not empty, the toolbar shows a button after the last item that opens the menu.
///
/// Which actions go there is up to the user. The toolbar never moves its items to the menu when there isn't enough
/// space, because they can be any node, and there is no general way to turn a node into a [MFXMenuItem].
public class MFXToolbar extends MFXControl implements WithVariants {

    //================================================================================
    // Properties
    //================================================================================

    private final ObservableList<Node> items = FXCollections.observableArrayList();
    private final ObservableList<MFXMenuItem> overflowItems = FXCollections.observableArrayList();

    private final VariantsHandler<MFXToolbar> variantsHandler = new VariantsHandler<>(this);

    //================================================================================
    // Constructors
    //================================================================================

    public MFXToolbar(Node... items) {
        this.items.addAll(items);
        defaultVariants();
    }

    //================================================================================
    // Config
    //================================================================================

    /// Applies the default variants to the toolbar:
    /// - [ToolbarVariants#DOCKED]
    @Override
    public MFXToolbar defaultVariants() {
        setStyle(ToolbarVariants.DOCKED);
        return this;
    }

    /// Sets the [ToolbarVariants] that determines the look of the toolbar.
    public MFXToolbar setStyle(ToolbarVariants style) {
        variantsHandler.setVariant(style);
        return this;
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    public Supplier<MFXSkinBase<? extends Node>> defaultSkinFactory() {
        return () -> new MFXToolbarSkin(this);
    }

    @Override
    public Supplier<MFXBehavior<? extends Node>> defaultBehaviorFactory() {
        return () -> new MFXBehavior<>(this) {};
    }

    @Override
    public List<String> defaultStyleClasses() {
        return styleClasses("mfx-toolbar");
    }

    @Override
    public ObservableMap<Class<?>, Variant> getAppliedVariants() {
        return variantsHandler.getAppliedVariantsUnmodifiable();
    }

    //================================================================================
    // Styleable Properties
    //================================================================================

    private final StyleableObjectProperty<Orientation> orientation = PropUtils.<Orientation>objectProperty()
        .bean(this)
        .name("orientation")
        .initialValue(Orientation.HORIZONTAL)
        .onInvalidated(_ -> requestLayout())
        .asStyleable(StyleableProperties.ORIENTATION, null);

    private final StyleableDoubleProperty spacing = PropUtils.doubleProperty()
        .bean(this)
        .name("spacing")
        .initialValue(0.0)
        .onInvalidated(_ -> requestLayout())
        .asStyleable(StyleableProperties.SPACING, null);

    private final StyleableBooleanProperty narrow = PropUtils.booleanProperty()
        .bean(this)
        .name("narrow")
        .initialValue(false)
        .onInvalidated(val -> {
            if (val) getStyleClass().add("narrow");
            else getStyleClass().remove("narrow");
        })
        .asStyleable(StyleableProperties.NARROW);

    public Orientation getOrientation() {
        return orientation.get();
    }

    /// Specifies whether the items are placed in a row, the default, or in a column. In the Material specs only
    /// floating toolbars can be vertical.
    ///
    /// Can be set from CSS via the property: '-mfx-orientation'.
    public StyleableObjectProperty<Orientation> orientationProperty() {
        return orientation;
    }

    public void setOrientation(Orientation orientation) {
        this.orientation.set(orientation);
    }

    public double getSpacing() {
        return spacing.get();
    }

    /// Specifies the space between the items, overflow button included.
    ///
    /// Can be set from CSS via the property: '-mfx-spacing'.
    public StyleableDoubleProperty spacingProperty() {
        return spacing;
    }

    public void setSpacing(double spacing) {
        this.spacing.set(spacing);
    }

    public boolean isNarrow() {
        return narrow.get();
    }

    /// Specifies whether the toolbar is narrow: thinner, and with its items closer together. This also adds/removes the
    /// '.narrow' style class, on which the theme sets the smaller padding and spacing. The Material specs don't have
    /// this version.
    ///
    /// Can be set from CSS via the property: '-mfx-narrow'.
    public StyleableBooleanProperty narrowProperty() {
        return narrow;
    }

    public void setNarrow(boolean narrow) {
        this.narrow.set(narrow);
    }

    //================================================================================
    // CssMetaData>
    //================================================================================

    private static class StyleableProperties {
        private static final StyleablePropertyFactory<MFXToolbar> FACTORY = new StyleablePropertyFactory<>(MFXControl.getClassCssMetaData());
        private static final List<CssMetaData<? extends Styleable, ?>> cssMetaDataList;

        private static final CssMetaData<MFXToolbar, Orientation> ORIENTATION =
            FACTORY.createEnumCssMetaData(
                Orientation.class,
                "-mfx-orientation",
                MFXToolbar::orientationProperty,
                Orientation.HORIZONTAL
            );

        private static final CssMetaData<MFXToolbar, Number> SPACING =
            FACTORY.createSizeCssMetaData(
                "-mfx-spacing",
                MFXToolbar::spacingProperty,
                0.0
            );

        private static final CssMetaData<MFXToolbar, Boolean> NARROW =
            FACTORY.createBooleanCssMetaData(
                "-mfx-narrow",
                MFXToolbar::narrowProperty,
                false
            );

        static {
            cssMetaDataList = StyleUtils.cssMetaDataList(
                MFXControl.getClassCssMetaData(), ORIENTATION, SPACING, NARROW
            );
        }
    }

    public static List<CssMetaData<? extends Styleable, ?>> getClassCssMetaData() {
        return StyleableProperties.cssMetaDataList;
    }

    @Override
    public List<CssMetaData<? extends Styleable, ?>> getControlCssMetaData() {
        return getClassCssMetaData();
    }

    //================================================================================
    // Getters/Setters
    //================================================================================

    /// @return the list of nodes shown in this toolbar, in order
    public ObservableList<Node> getItems() {
        return items;
    }

    /// @return the list of items shown in the overflow menu, see the class docs. Their
    /// [shortcuts][MFXMenuItem#shortcutProperty()] work even while the menu is closed
    public ObservableList<MFXMenuItem> getOverflowItems() {
        return overflowItems;
    }
}
