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

import io.github.palexdev.mfxcomponents.behaviors.MFXSearchBarBehavior;
import io.github.palexdev.mfxcomponents.skins.MFXSearchBarSkin;
import io.github.palexdev.mfxcore.base.properties.NodeProperty;
import io.github.palexdev.mfxcore.base.properties.styleable.StyleableBooleanProperty;
import io.github.palexdev.mfxcore.base.properties.styleable.StyleableDoubleProperty;
import io.github.palexdev.mfxcore.builders.bindings.BooleanBindingBuilder;
import io.github.palexdev.mfxcore.controls.MFXBehavior;
import io.github.palexdev.mfxcore.controls.MFXControl;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;
import io.github.palexdev.mfxcore.popups.MFXPopups;
import io.github.palexdev.mfxcore.popups.menu.MFXMenu;
import io.github.palexdev.mfxcore.utils.fx.PropUtils;
import io.github.palexdev.mfxresources.icon.MFXFontIcon;
import io.github.palexdev.mfxresources.icon.MFXIconWrapper;
import javafx.beans.property.*;
import javafx.css.CssMetaData;
import javafx.css.Styleable;
import javafx.css.StyleablePropertyFactory;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

import static io.github.palexdev.mfxcore.controls.MFXStyleable.styleClasses;
import static io.github.palexdev.mfxcore.popups.menu.MFXMenuItem.menuItem;
import static io.github.palexdev.mfxcore.utils.fx.StyleUtils.cssMetaDataList;
import static java.util.Optional.ofNullable;

/// Implementation of Material Design's 'Search bar'. Extends [MFXControl], uses [MFXSearchBarSkin] and
/// [MFXSearchBarBehavior] as its default skin and behavior. The default CSS style class is `.mfx-search-bar`.
///
/// Like [MFXTextField], the component wraps a [TextField] rather than extending it, see [#delegate()]. The inner
/// field's style classes are replaced with `.input`, and its context menu with an [MFXMenu], see [#buildContextMenu()].
///
/// #### Query
///
/// The [#queryProperty()] is the text to search for. It follows the [#textProperty()], but only after the user stops
/// typing for [#searchDelayProperty()] milliseconds, so that filtering or searching doesn't run on every key. Pressing
/// Enter updates it immediately, and so does [#search()], which can be called from code, for example by a separate
/// search button. With a negative delay, the query changes only in these two ways.
///
/// #### Icons
///
/// By default, the leading icon is a magnifying glass, and the trailing icon is an [MFXIconWrapper] with the
/// `.clear-icon` style class. It is visible only while there is text, and clicking it empties the field and the query
/// at once. Both can be replaced or removed through [#leadingIconProperty()] and [#trailingIconProperty()].
///
/// #### Popup
///
/// The bar can show a popup under itself, see [#popupContentProperty()]. This is optional: without content there is no
/// popup, and the query can be used to filter some other part of the UI instead.
///
/// Either way, **the bar never searches or filters anything**. It only produces the [#queryProperty()]. What to do
/// with it, and how to present the results, is entirely up to you.
public class MFXSearchBar extends MFXControl {

    //================================================================================
    // Properties
    //================================================================================

    private final TextField delegate = new TextField();
    private final ReadOnlyStringWrapper query = new ReadOnlyStringWrapper("");
    private DoubleProperty searchDelay; // init on request to avoid NPE

    private final NodeProperty popupContent = new NodeProperty();
    private final NodeProperty leadingIcon = new NodeProperty();
    private final NodeProperty trailingIcon = new NodeProperty();

    //================================================================================
    // Constructors
    //================================================================================

    public MFXSearchBar() {
        this("Search");
    }

    public MFXSearchBar(String placeholderText) {
        delegate.getStyleClass().setAll("input");
        setPlaceholderText(placeholderText);
        setFocusTraversable(false);
        buildContextMenu().install(delegate);

        // Default icons
        setLeadingIcon("fas-magnifying-glass");
        MFXIconWrapper trIcon = new MFXIconWrapper().setIcon("fas-xmark");
        trIcon.addEventFilter(MouseEvent.MOUSE_PRESSED, Event::consume);
        trIcon.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                setText("");
                search();
            }
        });
        trIcon.visibleProperty().bind(textProperty().isNotEmpty());
        trIcon.getStyleClass().add("clear-icon");
        setTrailingIcon(trIcon);
    }

    //================================================================================
    // Methods
    //================================================================================

    /// Copies the current text to the [#queryProperty()] immediately, without waiting for the
    /// [#searchDelayProperty()].
    public void search() {
        query.set(getText());
    }

    /// Builds the context menu installed on the inner field, the same as [MFXTextField#buildContextMenu()]. Cut is
    /// disabled when there is no selection or the field isn't editable, Copy when there is no selection, and Paste when
    /// the field isn't editable.
    protected MFXMenu buildContextMenu() {
        // TODO internationalization?
        var cut = menuItem("Cut").action(() -> delegate.cut())
            .config(it -> it.disableProperty().bind(BooleanBindingBuilder.build()
                .setMapper(() -> !delegate.isEditable() ||
                                 ofNullable(delegate.getSelectedText()).map(String::isEmpty).orElse(true))
                .addSources(delegate.editableProperty(), delegate.selectedTextProperty())
                .get()
            ));
        var copy = menuItem("Copy").action(() -> delegate.copy())
            .config(it -> it.disableProperty().bind(delegate.selectedTextProperty().isEmpty()));
        var paste = menuItem("Paste").action(() -> delegate.paste())
            .config(it -> it.disableProperty().bind(delegate.editableProperty().not()));
        var select = menuItem("Select All").action(() -> delegate.selectAll());
        return MFXPopups.menu(cfg -> cfg
            .triggerButton(MouseButton.SECONDARY)
            .anchorBasedPositioning(false)
            .enableKeyTrigger(false)
            .installShortcuts(false)
            .styleableParent(delegate)
        ).addItems(cut, copy, paste, select).get();
    }

    //================================================================================
    // Delegate Methods
    //================================================================================

    /// @return the inner [TextField] that handles editing, selection and keyboard input
    public TextField delegate() {
        return delegate;
    }

    public String getText() {
        return delegate.getText();
    }

    /// Delegate for [TextField#textProperty()].
    public StringProperty textProperty() {
        return delegate.textProperty();
    }

    public void setText(String value) {
        delegate.setText(value);
    }

    public String getPlaceholderText() {
        return delegate.getPromptText();
    }

    /// Delegate for [TextField#promptTextProperty()]. Defaults to "Search".
    public StringProperty placeholderTextProperty() {
        return delegate.promptTextProperty();
    }

    public void setPlaceholderText(String value) {
        delegate.setPromptText(value);
    }

    public boolean isEditable() {
        return delegate.isEditable();
    }

    /// Delegate for [TextField#editableProperty()].
    public BooleanProperty editableProperty() {
        return delegate.editableProperty();
    }

    public void setEditable(boolean value) {
        delegate.setEditable(value);
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    public void requestFocus() {
        delegate.requestFocus();
    }

    @Override
    public Supplier<MFXSkinBase<? extends Node>> defaultSkinFactory() {
        return () -> new MFXSearchBarSkin(this);
    }

    @Override
    public Supplier<MFXBehavior<? extends Node>> defaultBehaviorFactory() {
        return () -> new MFXSearchBarBehavior(this);
    }

    @Override
    public List<String> defaultStyleClasses() {
        return styleClasses("mfx-search-bar");
    }

    //================================================================================
    // Styleable Properties
    //================================================================================

    private final StyleableDoubleProperty iconGap = PropUtils.doubleProperty()
        .bean(this)
        .name("iconGap")
        .initialValue(12.0)
        .asStyleable(StyleableProperties.ICON_GAP, null);

    private final StyleableBooleanProperty narrow = PropUtils.booleanProperty()
        .bean(this)
        .name("narrow")
        .initialValue(false)
        .onInvalidated(val -> {
            if (val) getStyleClass().add("narrow");
            else getStyleClass().remove("narrow");
        })
        .asStyleable(StyleableProperties.NARROW);


    public double getIconGap() {
        return iconGap.get();
    }

    /// Specifies the space between the icons and the text.
    ///
    /// Can be set from CSS via the property: '-mfx-icon-gap'.
    public StyleableDoubleProperty iconGapProperty() {
        return iconGap;
    }

    public void setIconGap(double iconGap) {
        this.iconGap.set(iconGap);
    }

    public boolean isNarrow() {
        return narrow.get();
    }

    /// Specifies whether the bar uses the narrow height, 40px instead of 52px, for example to fit in a toolbar. This also
    /// adds/removes the '.narrow' style class, on which the theme sets the smaller height.
    ///
    /// Can be set from CSS via the property: '-mfx-narrow'.
    public StyleableBooleanProperty narrowProperty() {
        return narrow;
    }

    public void setNarrow(boolean narrow) {
        this.narrow.set(narrow);
    }

    //================================================================================
    // CssMetaData
    //================================================================================

    private static class StyleableProperties {
        private static final StyleablePropertyFactory<MFXSearchBar> FACTORY = new StyleablePropertyFactory<>(MFXControl.getClassCssMetaData());
        private static final List<CssMetaData<? extends Styleable, ?>> cssMetaDataList;

        private static final CssMetaData<MFXSearchBar, Number> ICON_GAP =
            FACTORY.createSizeCssMetaData(
                "-mfx-icon-gap",
                MFXSearchBar::iconGapProperty,
                12.0
            );

        private static final CssMetaData<MFXSearchBar, Boolean> NARROW =
            FACTORY.createBooleanCssMetaData(
                "-mfx-narrow",
                MFXSearchBar::narrowProperty,
                false
            );

        static {
            cssMetaDataList = cssMetaDataList(MFXControl.getClassCssMetaData(), ICON_GAP, NARROW);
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

    public String getQuery() {
        return query.get();
    }

    /// Specifies the text to search for. It follows the [#textProperty()] with a delay, see the class docs.
    public ReadOnlyStringProperty queryProperty() {
        return query.getReadOnlyProperty();
    }

    public double getSearchDelay() {
        return searchDelayProperty().get();
    }

    /// Specifies how long, in milliseconds, the user must stop typing before the [#queryProperty()] is updated.
    /// Defaults to 150ms. With 0, the query follows the text immediately. A negative value disables the automatic
    /// search: the query is then updated only by Enter, [#search()] and the clear icon.
    public DoubleProperty searchDelayProperty() {
        if (searchDelay == null) searchDelay = new SimpleDoubleProperty(150.0);
        return searchDelay;
    }

    public void setSearchDelay(double searchDelay) {
        searchDelayProperty().set(searchDelay);
    }

    public Node getPopupContent() {
        return popupContent.get();
    }

    /// Specifies the node shown in a popup under the bar. While it is `null`, the default, there is no popup.
    ///
    /// The content can be any node, and it is managed entirely by the user. The bar knows nothing about it: it doesn't
    /// filter it, doesn't update it when the query changes, and doesn't know how results are presented. A typical
    /// setup is a list whose items are filtered by a listener on the [#queryProperty()], but a list of suggestions, a
    /// recent searches panel or anything else works the same. The bar only decides where the popup goes, how big it
    /// is, and when it shows.
    ///
    /// The popup is as wide as the bar, at most half as tall as the window, and the node is responsible for scrolling
    /// its own content. It shows while the bar is focused and the query is not empty, and hides when the query empties,
    /// on Escape and on a click outside of it.
    ///
    /// The content should not be focus traversable, for example `list.setFocusTraversable(false)`. Otherwise, while
    /// the popup is open, it takes the arrow keys away from the bar. To navigate the results with the keyboard, add a
    /// key filter on the bar that moves the selection of the content, as JavaFX's `ComboBox` does:
    /// ```java
    /// FilteredList<String> results = new FilteredList<>(items);
    /// SelectionModel<String> selection = new SelectionModel<>(results);
    /// VFXList<String, MFXCell<String>> list = new VFXList<>(results, MFXCell::new);
    /// list.context().setLocked(ISelectionModel.class, selection);
    /// list.setFocusTraversable(false);
    /// bar.setPopupContent(new VFXScrollPane(list));
    /// bar.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
    ///     int delta = switch (e.getCode()) {
    ///         case DOWN -> 1;
    ///         case UP -> -1;
    ///         default -> 0;
    ///     };
    ///     if (delta == 0 || results.isEmpty()) return;
    ///     int index = Math.clamp(results.indexOf(selection.getLastSelectedItem()) + delta, 0, results.size() - 1);
    ///     selection.replaceSelection(index);
    ///     list.scrollToIndex(index);
    ///     e.consume();
    /// });
    /// ```
    public NodeProperty popupContentProperty() {
        return popupContent;
    }

    public void setPopupContent(Node popupContent) {
        this.popupContent.set(popupContent);
    }

    public Node getLeadingIcon() {
        return leadingIcon.get();
    }

    /// Specifies the node shown at the start of the container. Any node is accepted.
    public NodeProperty leadingIconProperty() {
        return leadingIcon;
    }

    public MFXSearchBar setLeadingIcon(Node leadingIcon) {
        this.leadingIcon.set(leadingIcon);
        return this;
    }

    /// Convenience method to set a [MFXFontIcon] with the given name as the leading icon.
    public MFXSearchBar setLeadingIcon(String iconName) {
        this.leadingIcon.set(new MFXFontIcon(iconName));
        return this;
    }

    public Node getTrailingIcon() {
        return trailingIcon.get();
    }

    /// Specifies the node shown at the end of the container. Any node is accepted.
    public NodeProperty trailingIconProperty() {
        return trailingIcon;
    }

    public MFXSearchBar setTrailingIcon(Node trailingIcon) {
        this.trailingIcon.set(trailingIcon);
        return this;
    }

    /// Convenience method to set a [MFXFontIcon] with the given name as the trailing icon.
    public MFXSearchBar setTrailingIcon(String iconName) {
        this.trailingIcon.set(new MFXFontIcon(iconName));
        return this;
    }
}
