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

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

import io.github.palexdev.mfxcomponents.controls.base.MFXToggle;
import io.github.palexdev.mfxcomponents.skins.MFXNavigationRailSkin;
import io.github.palexdev.mfxcomponents.skins.MFXNavigationRailSkin.MFXNavigationRailItemSkin;
import io.github.palexdev.mfxcore.base.Disposable.DisposableNode;
import io.github.palexdev.mfxcore.base.properties.NodeProperty;
import io.github.palexdev.mfxcore.base.properties.styleable.StyleableBooleanProperty;
import io.github.palexdev.mfxcore.base.properties.styleable.StyleableDoubleProperty;
import io.github.palexdev.mfxcore.base.properties.styleable.StyleableObjectProperty;
import io.github.palexdev.mfxcore.controls.MFXBehavior;
import io.github.palexdev.mfxcore.controls.MFXControl;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;
import io.github.palexdev.mfxcore.selection.SelectionGroup;
import io.github.palexdev.mfxcore.utils.fx.PropUtils;
import io.github.palexdev.mfxcore.utils.fx.PseudoClasses;
import io.github.palexdev.mfxeffects.MFXBackdrop;
import io.github.palexdev.mfxeffects.animations.Animations.KeyFrames;
import io.github.palexdev.mfxeffects.animations.motion.M3Motion;
import io.github.palexdev.mfxeffects.animations.motion.M3Motion.MotionPreset;
import io.github.palexdev.mfxresources.icon.MFXFontIcon;
import javafx.animation.Timeline;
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
import javafx.css.CssMetaData;
import javafx.css.Styleable;
import javafx.css.StyleablePropertyFactory;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;

import static io.github.palexdev.mfxcore.controls.MFXStyleable.styleClasses;
import static io.github.palexdev.mfxcore.input.WhenEvent.intercept;
import static io.github.palexdev.mfxcore.observables.When.*;
import static io.github.palexdev.mfxcore.utils.fx.InsetsUtils.insets;
import static io.github.palexdev.mfxcore.utils.fx.StyleUtils.cssMetaDataList;
import static java.util.Optional.ofNullable;

/// Implementation of Material Design's 'Navigation rail' (Expressive). Extends [MFXControl], uses [MFXNavigationRailSkin]
/// as its default skin and has no behavior of its own. The default CSS style class is `.mfx-nav-rail`.
///
/// The rail holds a column of [MFXNavigationRailItems][MFXNavigationRailItem], see [#getItems()], and an optional
/// header at the top for a menu button, a FAB or a logo, see [#headerProperty()].
///
/// #### Selection
///
/// The items share a [SelectionGroup] that always keeps one of them selected, as a rail always shows the current
/// destination. Items added to [#getItems()] join the group, and items removed from it leave it. When the selected item
/// is removed, the item before it is selected, or the one after it if it was the first. The current item is exposed by
/// [#selectedItemProperty()].
///
/// #### Collapsed and expanded
///
/// The rail is collapsed by default: narrow, with the icon of each item above its text. When expanded, see
/// [#expandedProperty()], it grows to fit its content and each item shows its icon before the text. The items follow
/// the rail's state automatically, and the skin animates the rail and its items together. This also de-/activates the
/// ':expanded' pseudo state on the rail and on every item.
///
/// #### Layout
///
/// The items are stacked below the header, with [#headerGapProperty()] between the two and [#spacingProperty()]
/// between items. The [#alignmentProperty()] decides where the column of items goes in the remaining height.
///
/// An item can override the space before it with [#setGapBefore(MFXNavigationRailItem, Double)]. A negative value,
/// such as [#FILL_SPACE], makes that space take all the free height, which pushes the item and the ones after it to the
/// bottom of the rail, as for a Settings destination. When several items do this, they split the free height equally.
///
/// #### Modal
///
/// A standard rail is part of the layout: when it expands, it pushes the content next to it. A modal rail instead keeps
/// its collapsed width in the layout and overlaps the content when expanded, with a backdrop behind it. A rail becomes
/// modal through [#installModal(Node, boolean)].
public class MFXNavigationRail extends MFXControl {

    //================================================================================
    // Properties
    //================================================================================

    /// Value for [#setGapBefore(MFXNavigationRailItem, Double)] that makes the space before an item take all the free
    /// height of the rail. Any negative value has the same effect.
    public static final double FILL_SPACE = -1.0;
    private static final String ITEM_GAP_KEY = "mfx-nav-rail-item-gap";

    private final NodeProperty header = new NodeProperty();
    private final ObservableList<MFXNavigationRailItem> items = FXCollections.observableArrayList();
    private final SelectionGroup selectionGroup = new SelectionGroup();
    private final ObservableValue<MFXNavigationRailItem> selectedItem = selectionGroup.getSelection().map(
        _ -> (MFXNavigationRailItem) selectionGroup.getFirstSelected().orElse(null));
    private final ObjectBinding<Integer> selectedIndex = Bindings.createObjectBinding(
        () -> items.indexOf(selectedItem.getValue()), selectedItem);

    private final BooleanProperty expanded = new SimpleBooleanProperty(false) {
        @Override
        protected void invalidated() {
            PseudoClasses.setOn(MFXNavigationRail.this, "expanded", get());
        }
    };

    //================================================================================
    // Constructors
    //================================================================================

    public MFXNavigationRail() {}

    public MFXNavigationRail(MFXNavigationRailItem... items) {
        this.items.addAll(items);
    }

    {
        selectionGroup.setAtLeastOneSelected(true);
        items.addListener((ListChangeListener<MFXNavigationRailItem>) c -> {
            MFXNavigationRailItem selected = selectedItem.getValue();
            int selectedFrom = -1;
            Set<MFXNavigationRailItem> rm = new HashSet<>();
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
                        it.setSelectionGroup(selectionGroup);
                        it.expandedProperty().bind(expandedProperty());
                    }
                }
            }
            if (rm.contains(selected) && !items.isEmpty()) {
                items.get(Math.max(selectedFrom - 1, 0)).setSelected(true);
            }
            selectionGroup.removeAll(rm);
            rm.forEach(it -> it.expandedProperty().unbind());
            selectedIndex.invalidate();
        });
    }

    //================================================================================
    // Methods
    //================================================================================

    /// Turns this rail into a modal rail inside the given parent, which must be a [Pane]. The parent is accepted as a
    /// generic [Node] for convenience with [Scene#getRoot()].
    ///
    /// A modal rail occupies its collapsed width like a standard one, but when expanded it overlaps the rest of the
    /// parent instead of pushing it, with a [MFXBackdrop] behind it. Clicking the backdrop or pressing Escape collapses
    /// the rail. To achieve this, the method:
    /// - adds the rail to the parent's children, makes it unmanaged and positions it at the parent's top left corner,
    ///   as tall as the parent and as wide as its pref width
    /// - gives it a view order lower than the backdrop's, so that it is drawn above it
    /// - adds the '.modal' style class, on which the theme sets the modal look (container color, shape and shadow)
    /// - shows the backdrop on the parent while the rail is expanded, fading it in and out
    ///
    /// Since the rail is unmanaged, it doesn't take space in the parent's layout. With `reserveSpace` set to `true`,
    /// the parent's left padding is increased by the rail's collapsed width (its min width), so that the rest of the
    /// content starts after it. Beware that this padding is set from code: while the rail is installed, a padding set on
    /// the parent from CSS is ignored. Also, a plain [Pane] ignores its padding when positioning its children. With
    /// `reserveSpace` set to `false`, the parent is left untouched and making room for the rail is up to the user.
    ///
    /// The rail is drawn above the backdrop and the parent's other children thanks to the view order, which works
    /// only among siblings. The parent should therefore be the node that contains the whole UI the backdrop must cover,
    /// typically the scene's root.
    ///
    /// @return a [DisposableNode] whose [DisposableNode#dispose()] uninstalls the modal behavior: the rail is removed
    /// from the parent and becomes managed again, and the view order, the style class and the parent's padding are restored
    /// @throws IllegalArgumentException if the parent is not a [Pane]
    /// @throws IllegalStateException if the rail already has a parent
    public DisposableNode<MFXNavigationRail> installModal(Node parent, boolean reserveSpace) {
        if (!(parent instanceof Pane pane))
            throw new IllegalArgumentException("Parent must be a Pane");
        if (getParent() != null)
            throw new IllegalStateException("The rail is already installed in the scenegraph");

        var originalPadding = pane.getPadding();
        var layoutListener = observe(
            () -> {
                resizeRelocate(0, 0, prefWidth(-1), pane.getHeight());
                if (reserveSpace) {
                    pane.setPadding(insets(originalPadding).left(originalPadding.getLeft() + minWidth(-1)).get());
                }
            },
            pane.layoutBoundsProperty(), layoutBoundsProperty()
        ).executeNow().listen();
        Runnable resizeHandler = () -> {
            double w = prefWidth(-1);
            if (getWidth() != w || getHeight() != pane.getHeight())
                resizeRelocate(0, 0, w, pane.getHeight());
        };
        var sceneListener = onChanged(pane.sceneProperty())
            .then((o, n) -> {
                if (o != null) o.removePreLayoutPulseListener(resizeHandler);
                if (n != null) n.addPreLayoutPulseListener(resizeHandler);
            })
            .executeNow(() -> pane.getScene() != null)
            .listen();

        MFXBackdrop backdrop = new MFXBackdrop();
        backdrop.setOnMouseClicked(_ -> setExpanded(false));
        Timeline fade = new Timeline();
        var expandListener = onInvalidated(expandedProperty())
            .then(exp -> {
                fade.stop();
                MotionPreset motion = MotionPreset.of(M3Motion.EXPRESSIVE_DEFAULT_EFFECTS.curve(), M3Motion.MEDIUM3);
                if (exp && backdrop.getParent() == null) {
                    backdrop.setOpacity(0.0);
                    backdrop.show(pane);
                }
                fade.getKeyFrames().setAll(KeyFrames.of(motion.millis(), backdrop.opacityProperty(), exp ? 1.0 : 0.0, motion.curve()));
                fade.setOnFinished(exp ? null : _ -> backdrop.hide());
                fade.play();
            })
            .executeNow(this::isExpanded)
            .listen();
        var keyHandler = intercept(pane, KeyEvent.KEY_PRESSED)
            .condition(e -> e.getCode() == KeyCode.ESCAPE && isExpanded())
            .handle(_ -> setExpanded(false))
            .register();

        getStyleClass().add("modal");
        setManaged(false);
        setViewOrder(backdrop.getViewOrder() - 1); // above the backdrop
        pane.getChildren().add(this);

        return DisposableNode.wrap(this, layoutListener, sceneListener, expandListener, keyHandler)
            .onDispose(() -> {
                fade.stop();
                if (pane.getScene() != null)
                    pane.getScene().removePreLayoutPulseListener(resizeHandler);
                pane.getChildren().remove(this);
                getStyleClass().removeAll("modal");
                setManaged(true);
                setViewOrder(0);
                pane.setPadding(originalPadding);
                backdrop.hide();
                backdrop.setOpacity(1.0);
            });
    }

    /// @return the gap set on the given item with [#setGapBefore(MFXNavigationRailItem, Double)], or `null` if there is
    /// none
    public static Double getGapBefore(MFXNavigationRailItem item) {
        return item.hasProperties() ? (Double) item.getProperties().get(ITEM_GAP_KEY) : null;
    }

    /// Sets the space between the given item and the one before it, in place of [#spacingProperty()]. With a negative
    /// value, see [#FILL_SPACE], the space grows to take all the free height, and is never smaller than
    /// [#spacingProperty()]. If several items do this, they split the free height equally. `null` removes the override.
    ///
    /// It has no effect on the first item.
    public static void setGapBefore(MFXNavigationRailItem item, Double spacing) {
        Double curr = getGapBefore(item);
        if (Objects.equals(curr, spacing)) return;
        item.getProperties().put(ITEM_GAP_KEY, spacing);
        ofNullable(item.getParent()).ifPresent(Parent::requestLayout);
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    public Supplier<MFXSkinBase<? extends Node>> defaultSkinFactory() {
        return () -> new MFXNavigationRailSkin(this);
    }

    @Override
    public Supplier<MFXBehavior<? extends Node>> defaultBehaviorFactory() {
        return () -> new MFXBehavior<>(this) {};
    }

    @Override
    public List<String> defaultStyleClasses() {
        return styleClasses("mfx-nav-rail");
    }

    //================================================================================
    // Styleable Properties
    //================================================================================

    private final StyleableObjectProperty<VPos> alignment = PropUtils.<VPos>objectProperty()
        .bean(this)
        .name("alignment")
        .initialValue(VPos.TOP)
        .asStyleable(StyleableProperties.ALIGNMENT, null);

    private final StyleableDoubleProperty spacing = PropUtils.doubleProperty()
        .bean(this)
        .name("spacing")
        .initialValue(0.0)
        .asStyleable(StyleableProperties.SPACING, null);

    private final StyleableDoubleProperty headerGap = PropUtils.doubleProperty()
        .bean(this)
        .name("headerGap")
        .initialValue(0.0)
        .asStyleable(StyleableProperties.HEADER_GAP, null);

    private final StyleableBooleanProperty narrow = PropUtils.booleanProperty()
        .bean(this)
        .name("narrow")
        .initialValue(false)
        .onInvalidated(val -> {
            if (val) getStyleClass().add("narrow");
            else getStyleClass().remove("narrow");
        })
        .asStyleable(StyleableProperties.NARROW);

    public VPos getAlignment() {
        return alignment.get();
    }

    /// Specifies where the items are placed vertically: below the header with [VPos#TOP], the default, at the bottom with
    /// [VPos#BOTTOM]. With [VPos#CENTER] the items are centered on the whole height of the rail, header included, as long
    /// as they don't overlap it.
    ///
    /// When an item's gap takes the free height, see [#setGapBefore(MFXNavigationRailItem, Double)], no height is left
    /// for the alignment and this has no effect.
    ///
    /// Can be set from CSS via the property: '-mfx-items-align'.
    public StyleableObjectProperty<VPos> alignmentProperty() {
        return alignment;
    }

    public void setAlignment(VPos alignment) {
        this.alignment.set(alignment);
    }

    public double getSpacing() {
        return spacing.get();
    }

    /// Specifies the vertical space between the items.
    ///
    /// Can be set from CSS via the property: '-mfx-spacing'.
    public StyleableDoubleProperty spacingProperty() {
        return spacing;
    }

    public void setSpacing(double spacing) {
        this.spacing.set(spacing);
    }

    public double getHeaderGap() {
        return headerGap.get();
    }

    /// Specifies the space between the header and the first item. It is not added when there is no header.
    ///
    /// Can be set from CSS via the property: '-mfx-header-gap'.
    public StyleableDoubleProperty headerGapProperty() {
        return headerGap;
    }

    public void setHeaderGap(double headerGap) {
        this.headerGap.set(headerGap);
    }

    public boolean isNarrow() {
        return narrow.get();
    }

    /// Specifies whether the rail uses the narrow width of the baseline spec, 80px instead of 96px when collapsed. This
    /// also adds/removes the '.narrow' style class, on which the theme sets the smaller width and paddings.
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
        private static final StyleablePropertyFactory<MFXNavigationRail> FACTORY = new StyleablePropertyFactory<>(MFXControl.getClassCssMetaData());
        private static final List<CssMetaData<? extends Styleable, ?>> cssMetaDataList;

        private static final CssMetaData<MFXNavigationRail, VPos> ALIGNMENT =
            FACTORY.createEnumCssMetaData(
                VPos.class,
                "-mfx-items-align",
                MFXNavigationRail::alignmentProperty,
                VPos.TOP
            );

        private static final CssMetaData<MFXNavigationRail, Number> SPACING =
            FACTORY.createSizeCssMetaData(
                "-mfx-spacing",
                MFXNavigationRail::spacingProperty,
                0.0
            );

        private static final CssMetaData<MFXNavigationRail, Number> HEADER_GAP =
            FACTORY.createSizeCssMetaData(
                "-mfx-header-gap",
                MFXNavigationRail::headerGapProperty,
                0.0
            );

        private static final CssMetaData<MFXNavigationRail, Boolean> NARROW =
            FACTORY.createBooleanCssMetaData(
                "-mfx-narrow",
                MFXNavigationRail::narrowProperty,
                false
            );

        static {
            cssMetaDataList = cssMetaDataList(MFXControl.getClassCssMetaData(), ALIGNMENT, SPACING, HEADER_GAP, NARROW);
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

    public Node getHeader() {
        return header.get();
    }

    /// Specifies the node shown at the top of the rail, typically a menu button that toggles [#expandedProperty()], a FAB
    /// or a logo. Any node is accepted. It is placed in a container with the '.header' style class, so that its position
    /// can be adjusted from CSS through the container's padding.
    public NodeProperty headerProperty() {
        return header;
    }

    public void setHeader(Node header) {
        this.header.set(header);
    }

    /// @return the list of items in this rail, see the class docs for how they relate to the selection
    public ObservableList<MFXNavigationRailItem> getItems() {
        return items;
    }

    /// Convenience method to add an item with the given text and [MFXFontIcon] name. The action, if not `null`, runs every
    /// time the item becomes selected.
    public MFXNavigationRail addItem(String text, String iconName, Runnable action) {
        MFXNavigationRailItem item = new MFXNavigationRailItem(text);
        ofNullable(iconName).ifPresent(item::setIcon);
        ofNullable(action).ifPresent(item::onSelected);
        items.add(item);
        return this;
    }

    /// Removes every item whose text is equal to the given one.
    public void removeItem(String text) {
        items.removeIf(item -> item.getText().equals(text));
    }

    /// Specifies the index of the selected item in [#getItems()], or `-1` if the rail is empty.
    public final ObservableValue<Integer> selectedIndexProperty() {
        return selectedIndex;
    }

    /// Specifies the currently selected item, or `null` if the rail is empty.
    public final ObservableValue<MFXNavigationRailItem> selectedItemProperty() {
        return selectedItem;
    }

    public boolean isExpanded() {
        return expanded.get();
    }

    /// Specifies whether the rail is expanded, see the class docs. This also de-/activates the ':expanded' pseudo state.
    public BooleanProperty expandedProperty() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        this.expanded.set(expanded);
    }

    //================================================================================
    // Inner Classes
    //================================================================================

    /// A destination of [MFXNavigationRail]. Extends [MFXToggle], uses [MFXNavigationRailItemSkin] as its default skin.
    /// The default CSS style class is `.mfx-nav-rail-item`.
    ///
    /// An item shows an icon and a text. The selection indicator and the interaction states are drawn
    /// behind the icon only (behind the icon and the text when expanded), not on the whole item. The layout depends on
    /// [#expandedProperty()], which the rail manages for the items it holds.
    public static class MFXNavigationRailItem extends MFXToggle {

        private final BooleanProperty expanded = new SimpleBooleanProperty(false) {
            @Override
            protected void invalidated() {
                PseudoClasses.setOn(MFXNavigationRailItem.this, "expanded", get());
            }
        };
        private final ObjectProperty<MFXBadge> badge = new SimpleObjectProperty<>();

        public MFXNavigationRailItem() {}

        public MFXNavigationRailItem(String text) {
            super(text);
        }

        /// Creates an item with the given text and icon. Any node is accepted as icon, see [#setIcon(String)] for font
        /// icons.
        public MFXNavigationRailItem(String text, Node icon) {
            super(text, icon);
        }

        @Override
        public Supplier<MFXSkinBase<? extends Node>> defaultSkinFactory() {
            return () -> new MFXNavigationRailSkin.MFXNavigationRailItemSkin(this);
        }

        @Override
        public List<String> defaultStyleClasses() {
            return styleClasses("mfx-nav-rail-item");
        }

        public boolean isExpanded() {
            return expanded.get();
        }

        /// Specifies whether the item uses the expanded layout. This also de-/activates the ':expanded' pseudo state.
        ///
        /// It is bound to [MFXNavigationRail#expandedProperty()] while the item belongs to a rail, so it should not be
        /// set directly.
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
        /// should be shown as `999+`. Where the badge goes depends on the layout, see [MFXNavigationRailItemSkin].
        public ObjectProperty<MFXBadge> badgeProperty() {
            return badge;
        }

        public void setBadge(MFXBadge badge) {
            this.badge.set(badge);
        }

        /// Convenience method to set a [MFXFontIcon] with the given name as the icon.
        public MFXNavigationRailItem setIcon(String name) {
            setGraphic(new MFXFontIcon(name));
            return this;
        }
    }
}
