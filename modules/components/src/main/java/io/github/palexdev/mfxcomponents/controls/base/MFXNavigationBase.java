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

package io.github.palexdev.mfxcomponents.controls.base;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import io.github.palexdev.mfxcomponents.controls.MFXNavigationBar;
import io.github.palexdev.mfxcomponents.controls.MFXNavigationItem;
import io.github.palexdev.mfxcomponents.controls.MFXNavigationRail;
import io.github.palexdev.mfxcore.controls.MFXBehavior;
import io.github.palexdev.mfxcore.controls.MFXControl;
import io.github.palexdev.mfxcore.selection.SelectionGroup;
import io.github.palexdev.mfxcore.utils.fx.PseudoClasses;
import io.github.palexdev.mfxresources.icon.MFXFontIcon;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.ObjectBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.scene.Node;

import static java.util.Optional.ofNullable;

/// Base class for [MFXNavigationBar] and [MFXNavigationRail], the components that let the user switch between the main
/// destinations of an app. Extends [MFXControl] and has no behavior of its own.
///
/// It holds the [MFXNavigationItems][MFXNavigationItem], see [#getItems()], and handles their selection. Where the
/// items go is up to the subclasses and their skins.
///
/// #### Selection
///
/// The items share a [SelectionGroup] that always keeps one of them selected, the current destination of the app.
/// Items added to [#getItems()] join the group, and items removed from it leave it. When the selected item is removed,
/// the item before it is selected, or the one after it if it was the first. The current item is exposed by
/// [#selectedItemProperty()].
///
/// When items are added to an empty list, the first one that is already selected stays selected. If there is none, the
/// first item is selected.
///
/// The same items can move from a bar to a rail, for example when the window gets larger. To keep the current
/// destination, first remove all of them from the bar, then add them to the rail with a single operation.
///
/// #### Expanded
///
/// Each item shows its icon above the text or, when expanded, before it, see [#expandedProperty()]. The items follow
/// the property automatically, and the ':expanded' pseudo state is de-/activated on the component and on every item.
public abstract class MFXNavigationBase extends MFXControl {

    //================================================================================
    // Properties
    //================================================================================

    private final ObservableList<MFXNavigationItem> items = FXCollections.observableArrayList();
    private final SelectionGroup selectionGroup = new SelectionGroup();
    private final ObservableValue<MFXNavigationItem> selectedItem = selectionGroup.getSelection().map(
        _ -> (MFXNavigationItem) selectionGroup.getFirstSelected().orElse(null));
    private final ObjectBinding<Integer> selectedIndex = Bindings.createObjectBinding(
        () -> items.indexOf(selectedItem.getValue()), selectedItem);

    private final BooleanProperty expanded = new SimpleBooleanProperty(false) {
        @Override
        protected void invalidated() {
            PseudoClasses.setOn(MFXNavigationBase.this, "expanded", get());
        }
    };

    //================================================================================
    // Constructors
    //================================================================================

    protected MFXNavigationBase(MFXNavigationItem... items) {
        this.items.addAll(items);
    }

    {
        selectionGroup.setAtLeastOneSelected(true);
        items.addListener((ListChangeListener<MFXNavigationItem>) c -> {
            MFXNavigationItem selected = selectedItem.getValue();
            int selectedFrom = -1;
            Set<MFXNavigationItem> rm = new HashSet<>();
            List<MFXNavigationItem> added = new ArrayList<>();
            while (c.next()) {
                if (c.wasRemoved()) {
                    rm.addAll(c.getRemoved());
                    if (c.getRemoved().contains(selected)) selectedFrom = c.getFrom();
                }
                if (c.wasAdded()) {
                    for (var it : c.getAddedSubList()) {
                        if (rm.contains(it)) {
                            rm.remove(it);
                            continue;
                        }
                        added.add(it);
                        it.expandedProperty().bind(expandedProperty());
                    }
                }
            }
            selectionGroup.addAll(added);
            if (rm.contains(selected) && !items.isEmpty()) {
                items.get(Math.max(selectedFrom - 1, 0)).setSelected(true);
            }
            selectionGroup.removeAll(rm);
            rm.forEach(it -> it.expandedProperty().unbind());
            selectedIndex.invalidate();
        });
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    public Supplier<MFXBehavior<? extends Node>> defaultBehaviorFactory() {
        return () -> new MFXBehavior<>(this) {};
    }

    //================================================================================
    // Getters/Setters
    //================================================================================

    /// @return the list of items, see the class docs for how they relate to the selection
    public ObservableList<MFXNavigationItem> getItems() {
        return items;
    }

    /// Convenience method to add an item with the given text and [MFXFontIcon] name. The action, if not `null`, runs every
    /// time the item becomes selected.
    public MFXNavigationBase addItem(String text, String iconName, Runnable action) {
        MFXNavigationItem item = new MFXNavigationItem(text);
        ofNullable(iconName).ifPresent(item::setIcon);
        ofNullable(action).ifPresent(item::onSelected);
        items.add(item);
        return this;
    }

    /// Removes every item whose text is equal to the given one.
    public void removeItem(String text) {
        items.removeIf(item -> item.getText().equals(text));
    }

    /// Specifies the index of the selected item in [#getItems()], or `-1` if there are no items.
    public final ObservableValue<Integer> selectedIndexProperty() {
        return selectedIndex;
    }

    /// Specifies the currently selected item, or `null` if there are no items.
    public final ObservableValue<MFXNavigationItem> selectedItemProperty() {
        return selectedItem;
    }

    public boolean isExpanded() {
        return expanded.get();
    }

    /// Specifies whether the items show their icon before the text instead of above it, see the class docs. This also
    /// de-/activates the ':expanded' pseudo state.
    public BooleanProperty expandedProperty() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        this.expanded.set(expanded);
    }
}
