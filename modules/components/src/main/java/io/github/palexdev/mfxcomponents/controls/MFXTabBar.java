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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import io.github.palexdev.mfxcomponents.controls.base.MFXToggle;
import io.github.palexdev.mfxcomponents.skins.MFXTabBarSkin;
import io.github.palexdev.mfxcomponents.skins.MFXTabBarSkin.MFXTabSkin;
import io.github.palexdev.mfxcomponents.variants.TabBarVariants;
import io.github.palexdev.mfxcomponents.variants.api.Variant;
import io.github.palexdev.mfxcomponents.variants.api.VariantsHandler;
import io.github.palexdev.mfxcomponents.variants.api.WithVariants;
import io.github.palexdev.mfxcore.base.properties.styleable.StyleableBooleanProperty;
import io.github.palexdev.mfxcore.controls.MFXBehavior;
import io.github.palexdev.mfxcore.controls.MFXControl;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;
import io.github.palexdev.mfxcore.selection.SelectionGroup;
import io.github.palexdev.mfxcore.utils.fx.PropUtils;
import io.github.palexdev.mfxcore.utils.fx.PseudoClasses;
import io.github.palexdev.mfxcore.utils.fx.StyleUtils;
import io.github.palexdev.mfxresources.icon.MFXFontIcon;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.ObjectBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.css.CssMetaData;
import javafx.css.Styleable;
import javafx.css.StyleablePropertyFactory;
import javafx.scene.Node;
import javafx.scene.control.ContentDisplay;

import static io.github.palexdev.mfxcore.controls.MFXStyleable.styleClasses;

/// Implementation of Material Design's 'Tabs'. Extends [MFXControl], uses [MFXTabBarSkin] as its default skin and has no
/// behavior of its own. The default CSS style class is `.mfx-tab-bar`.
///
/// The bar is a row of [MFXTabs][MFXTab], see [#getTabs()], as tall as its tallest tab. Unlike JavaFX's `TabPane`, it
/// holds only the tabs: showing the content of the selected tab is up to the user, for example by listening to [#selectedTabProperty()].
///
/// #### Selection
///
/// The tabs share a [SelectionGroup] that always keeps one of them selected. Tabs added to [#getTabs()] join the group,
/// and tabs removed from it leave it. When the selected tab is removed, the tab before it is selected, or the one after
/// it if it was the first. An indicator below the selected tab marks it, and slides to the new tab when the selection
/// changes.
///
/// #### Primary and secondary
///
/// Primary tabs go at the top of the content pane, below the app bar, and switch between the main destinations.
/// Secondary tabs go within a content area, below the primary ones, to split it further. Each is a [TabBarVariants]
/// value, set through [#setStyle(TabBarVariants)], and [#defaultVariants()] applies the primary one upon initialization.
///
/// #### Fixed and scrollable
///
/// By default the tabs are fixed: they split the bar's width in equal parts. The bar's pref width is the widest tab
/// multiplied by the number of tabs, and the bar never gets narrower than that.
///
/// In a scrollable bar, see [#scrollableProperty()], each tab is as wide as its content and the bar can be narrower than
/// the tabs. M3 recommends it when the tabs don't fit in the available width. The tabs then scroll horizontally: the
/// selected one is scrolled to the center, the mouse wheel scrolls the bar, and when the tabs overflow, two arrow buttons
/// appear at the edges. See [MFXTabBarSkin] for the details.
public class MFXTabBar extends MFXControl implements WithVariants {

    //================================================================================
    // Properties
    //================================================================================

    private final ObservableList<MFXTab> tabs = FXCollections.observableArrayList();
    private final SelectionGroup selectionGroup = new SelectionGroup();
    private final ObservableValue<MFXTab> selectedTab = selectionGroup.getSelection().map(
        _ -> (MFXTab) selectionGroup.getFirstSelected().orElse(null));
    private final ObjectBinding<Integer> selectedIndex = Bindings.createObjectBinding(
        () -> tabs.indexOf(selectedTab.getValue()), selectedTab);

    private final BooleanProperty scrollable = new SimpleBooleanProperty() {
        @Override
        protected void invalidated() {
            PseudoClasses.setOn(MFXTabBar.this, "scrollable", get());
        }
    };

    private final VariantsHandler<MFXTabBar> variantsHandler = new VariantsHandler<>(this);

    //================================================================================
    // Constructors
    //================================================================================

    public MFXTabBar(MFXTab... tabs) {
        this.tabs.addAll(tabs);
        defaultVariants();
    }

    {
        selectionGroup.setAtLeastOneSelected(true);
        tabs.addListener((ListChangeListener<MFXTab>) c -> {
            MFXTab selected = selectedTab.getValue();
            int selectedFrom = -1;
            Set<MFXTab> rm = new HashSet<>();
            List<MFXTab> added = new ArrayList<>();
            while (c.next()) {
                if (c.wasRemoved()) {
                    rm.addAll(c.getRemoved());
                    if (c.getRemoved().contains(selected))
                        selectedFrom = c.getFrom();
                }
                if (c.wasAdded()) {
                    for (var it : c.getAddedSubList()) {
                        if (rm.contains(it)) {
                            rm.remove(it);
                            continue;
                        }
                        added.add(it);
                    }
                }
            }
            selectionGroup.addAll(added);
            if (rm.contains(selected) && !tabs.isEmpty()) {
                tabs.get(Math.max(selectedFrom - 1, 0)).setSelected(true);
            }
            selectionGroup.removeAll(rm);
            selectedIndex.invalidate();
        });
    }

    //================================================================================
    // Config
    //================================================================================

    /// Sets the [TabBarVariants] that determines the look of the bar and its tabs.
    public MFXTabBar setStyle(TabBarVariants style) {
        variantsHandler.setVariant(style);
        return this;
    }

    /// Applies the default variants to the bar:
    /// - [TabBarVariants#PRIMARY]
    @Override
    public MFXTabBar defaultVariants() {
        variantsHandler.setVariants(TabBarVariants.PRIMARY);
        return this;
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    public Supplier<MFXSkinBase<? extends Node>> defaultSkinFactory() {
        return () -> new MFXTabBarSkin(this);
    }

    @Override
    public Supplier<MFXBehavior<? extends Node>> defaultBehaviorFactory() {
        return () -> new MFXBehavior<>(this) {};
    }

    @Override
    public List<String> defaultStyleClasses() {
        return styleClasses("mfx-tab-bar");
    }

    @Override
    public ObservableMap<Class<?>, Variant> getAppliedVariants() {
        return variantsHandler.getAppliedVariantsUnmodifiable();
    }

    //================================================================================
    // Styleable Properties
    //================================================================================

    private final StyleableBooleanProperty indicatorFitsContent = PropUtils.booleanProperty()
        .bean(this)
        .name("indicatorFitsContent")
        .initialValue(true)
        .asStyleable(StyleableProperties.INDICATOR_FITS_CONTENT);

    public boolean isIndicatorFitsContent() {
        return indicatorFitsContent.get();
    }

    /// Specifies whether the indicator is as wide as the selected tab's content (icon and text) or as wide as the whole tab.
    /// When it fits the content, it never gets narrower than its min width, 24px in the default theme.
    /// The theme enables it for [TabBarVariants#PRIMARY] and disables it for [TabBarVariants#SECONDARY].
    ///
    /// Can be set from CSS via the property: '-mfx-indicator-fits-content'.
    public StyleableBooleanProperty indicatorFitsContentProperty() {
        return indicatorFitsContent;
    }

    public void setIndicatorFitsContent(boolean indicatorFitsContent) {
        this.indicatorFitsContent.set(indicatorFitsContent);
    }

    //================================================================================
    // CssMetaData
    //================================================================================

    private static class StyleableProperties {
        private static final StyleablePropertyFactory<MFXTabBar> FACTORY = new StyleablePropertyFactory<>(MFXControl.getClassCssMetaData());
        private static final List<CssMetaData<? extends Styleable, ?>> cssMetaDataList;

        private static final CssMetaData<MFXTabBar, Boolean> INDICATOR_FITS_CONTENT =
            FACTORY.createBooleanCssMetaData(
                "-mfx-indicator-fits-content",
                MFXTabBar::indicatorFitsContentProperty,
                true
            );

        static {
            cssMetaDataList = StyleUtils.cssMetaDataList(MFXControl.getClassCssMetaData(), INDICATOR_FITS_CONTENT);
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

    /// @return the list of tabs in this bar, see the class docs for how they relate to the selection
    public ObservableList<MFXTab> getTabs() {
        return tabs;
    }

    /// Specifies the index of the selected tab in [#getTabs()], or `-1` if the bar is empty.
    public final ObservableValue<Integer> selectedIndexProperty() {
        return selectedIndex;
    }

    /// Specifies the currently selected tab, or `null` if the bar is empty.
    public final ObservableValue<MFXTab> selectedTabProperty() {
        return selectedTab;
    }

    public boolean isScrollable() {
        return scrollable.get();
    }

    /// Specifies whether the bar is scrollable, see the class docs. This also de-/activates the ':scrollable' pseudo state.
    public BooleanProperty scrollableProperty() {
        return scrollable;
    }

    public void setScrollable(boolean scrollable) {
        this.scrollable.set(scrollable);
    }

    //================================================================================
    // Inner Classes
    //================================================================================

    /// A tab of [MFXTabBar]. Extends [MFXToggle], uses [MFXTabSkin] as its default skin. The default CSS style class is
    /// `.mfx-tab`.
    ///
    /// A tab shows a text, an icon or both. The icon goes before the text by default. With [ContentDisplay#TOP] it goes
    /// above the text instead: the skin activates the ':top' pseudo state, on which the theme makes the tab taller.
    /// `-fx-content-display` is a CSS property, so a single rule can set the layout for all the tabs of a bar. M3 advises
    /// against giving icons to only some of the tabs in a bar.
    public static class MFXTab extends MFXToggle {

        private final ObjectProperty<MFXBadge> badge = new SimpleObjectProperty<>();

        public MFXTab() {}

        public MFXTab(String text) {
            super(text);
        }

        public MFXTab(String text, Node graphic) {
            super(text, graphic);
        }

        @Override
        public Supplier<MFXSkinBase<? extends Node>> defaultSkinFactory() {
            return () -> new MFXTabSkin(this);
        }

        @Override
        public List<String> defaultStyleClasses() {
            return styleClasses("mfx-tab");
        }

        public MFXBadge getBadge() {
            return badge.get();
        }

        /// Specifies the badge shown on the tab: [MFXBadge#SMALL] for a dot, [MFXBadge#badge(String)] for a short
        /// label, `null` or [MFXBadge#NONE] for none. M3 limits the label to four characters, so counts above 999
        /// should be shown as `999+`. Where the badge goes depends on the content display, see [MFXTabSkin].
        public ObjectProperty<MFXBadge> badgeProperty() {
            return badge;
        }

        public void setBadge(MFXBadge badge) {
            this.badge.set(badge);
        }

        /// Convenience method to set a [MFXFontIcon] with the given name as the icon.
        public MFXTab setIcon(String name) {
            setGraphic(new MFXFontIcon(name));
            return this;
        }
    }
}
