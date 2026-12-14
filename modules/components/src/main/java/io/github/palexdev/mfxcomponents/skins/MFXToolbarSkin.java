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

package io.github.palexdev.mfxcomponents.skins;

import io.github.palexdev.mfxcomponents.controls.MFXIconButton;
import io.github.palexdev.mfxcomponents.controls.MFXToolbar;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;
import io.github.palexdev.mfxcore.input.ShortcutManager;
import io.github.palexdev.mfxcore.popups.MFXPopups;
import io.github.palexdev.mfxcore.popups.menu.MFXMenu;
import io.github.palexdev.mfxcore.utils.fx.AnchorHandlers.Direction;
import io.github.palexdev.mfxcore.utils.fx.LayoutUtils;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

import static io.github.palexdev.mfxcore.base.beans.Position.position;
import static io.github.palexdev.mfxcore.observables.When.observe;
import static io.github.palexdev.mfxcore.utils.fx.AnchorHandlers.Placement.placement;

/// Default skin implementation for [MFXToolbar]. Extends [MFXSkinBase].
///
/// The children are the toolbar's items, see [MFXToolbar#getItems()], followed by the overflow button if there are
/// overflow items, see [MFXToolbar#getOverflowItems()].
///
/// #### Layout
///
/// The children are placed in a row or in a column, depending on [MFXToolbar#orientationProperty()], with
/// [MFXToolbar#spacingProperty()] between them. Along this direction each child gets its pref size, within its min and
/// max sizes, and if the toolbar is longer than its content, the content is centered as a whole. In the other direction
/// each child takes all the space it can, up to its max size, and is centered in it.
///
/// The pref size fits the content. The min and max sizes are equal to it, so that parents neither shrink nor stretch
/// the toolbar, unless the max size is set from outside, as the theme does for the width of docked toolbars.
///
/// #### Overflow menu
///
/// The overflow button is a [MFXIconButton] that opens a [MFXMenu] on a primary click, Enter or Space. The toolbar is
/// the menu's styleable parent, so it can be styled from CSS with `.mfx-toolbar .mfx-menu`.
///
/// The side on which the menu opens depends on where the button is in the window, see [#updateMenuPlacement()]. The
/// placement must be updated before the menu is asked to show, because by the time it notifies that it is showing, it
/// has already read the old one. For this reason the skin uses two event filters on the button, which run before the
/// menu's own triggers: one for the mouse press, the other for Enter and Space.
public class MFXToolbarSkin extends MFXSkinBase<MFXToolbar> {

    //================================================================================
    // Properties
    //================================================================================

    private MFXIconButton overflowButton;
    private MFXMenu menu;

    //================================================================================
    // Constructors
    //================================================================================

    public MFXToolbarSkin(MFXToolbar toolbar) {
        super(toolbar);
    }

    //================================================================================
    // Methods
    //================================================================================

    /// Updates the children list: the items, followed by the overflow button, if there is one.
    protected void updateChildren() {
        getChildren().setAll(getSkinnable().getItems());
        if (overflowButton != null) getChildren().add(overflowButton);
    }

    /// Updates the overflow button and its menu when [MFXToolbar#getOverflowItems()] changes. Both are created when the
    /// first item is added, and removed when the list becomes empty.
    ///
    /// While the menu exists, only its items are replaced. [ShortcutManager] reads the shortcuts from the menu's items,
    /// so they are uninstalled before the change and installed again after it.
    protected void handleOverflow() {
        MFXToolbar toolbar = getSkinnable();
        var oItems = toolbar.getOverflowItems();
        if (oItems.isEmpty()) {
            if (menu != null) {
                menu.uninstall();
                menu = null;
                getChildren().remove(overflowButton);
                overflowButton = null;
            }
            return;
        }

        if (menu == null) {
            overflowButton = new MFXIconButton().setIcon("fas-ellipsis-vertical");
            getChildren().add(overflowButton);
            menu = MFXPopups.menu(cfg -> cfg
                    .triggerButton(MouseButton.PRIMARY)
                    .enableKeyTrigger(true)
                    .styleableParent(toolbar))
                .setItems(oItems)
                .install(overflowButton);
            overflowButton.addEventFilter(MouseEvent.MOUSE_PRESSED, _ -> updateMenuPlacement());
            overflowButton.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
                if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE)
                    updateMenuPlacement();
            });
        } else {
            ShortcutManager.uninstallFor(menu);
            menu.getItems().setAll(oItems);
            ShortcutManager.installFor(menu);
        }
    }

    /// Computes where the menu opens from the position of the overflow button in the window. A horizontal toolbar opens
    /// it above the button if this is in the lower half, otherwise below. A vertical one opens it to the left of the
    /// button if this is in the right half, otherwise to the right. There are 4px between the menu and the button.
    ///
    /// In the other direction the menu always extends along the toolbar, starting from the button's outer edge, since
    /// the button is the last child. The half of the window can't be used here: when the toolbar is centered, the
    /// button is close to the middle, and a few pixels would be enough to make the menu open on the other side.
    protected void updateMenuPlacement() {
        MFXToolbar toolbar = getSkinnable();
        var scene = toolbar.getScene();
        var bounds = overflowButton.localToScene(overflowButton.getLayoutBounds());
        if (toolbar.getOrientation() == Orientation.VERTICAL) {
            boolean left = bounds.getCenterX() > scene.getWidth() / 2.0;
            menu.configure(cfg -> cfg
                .placement(placement(
                    left ? Pos.BOTTOM_LEFT : Pos.BOTTOM_RIGHT,
                    left ? Direction.BEFORE : Direction.AFTER,
                    Direction.BEFORE
                ))
                .offset(position(left ? -4 : 4, 0)));
        } else {
            boolean up = bounds.getCenterY() > scene.getHeight() / 2.0;
            menu.configure(cfg -> cfg
                .placement(placement(
                    up ? Pos.TOP_RIGHT : Pos.BOTTOM_RIGHT,
                    Direction.BEFORE,
                    up ? Direction.BEFORE : Direction.AFTER
                ))
                .offset(position(0, up ? -4 : 4)));
        }
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    public void install() {
        MFXToolbar toolbar = getSkinnable();
        super.install();
        listen(
            observe(this::updateChildren, toolbar.getItems()).executeNow(),
            observe(this::handleOverflow, toolbar.getOverflowItems()).executeNow()
        );
    }

    @Override
    protected double computeMinWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        return getSkinnable().prefWidth(-1);
    }

    @Override
    protected double computeMinHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        return getSkinnable().prefHeight(-1);
    }

    @Override
    protected double computePrefWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        MFXToolbar toolbar = getSkinnable();
        boolean vertical = toolbar.getOrientation() == Orientation.VERTICAL;
        double spacing = snapSpaceX(toolbar.getSpacing());
        double width = 0.0;
        int count = 0;
        for (Node child : getChildren()) {
            if (!child.isManaged()) continue;
            double cw = LayoutUtils.snappedBoundWidth(child);
            width = vertical ? Math.max(width, cw) : width + cw;
            count++;
        }
        if (!vertical && count > 1) width += spacing * (count - 1);
        return leftInset + width + rightInset;
    }

    @Override
    protected double computePrefHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        MFXToolbar toolbar = getSkinnable();
        boolean vertical = toolbar.getOrientation() == Orientation.VERTICAL;
        double spacing = snapSpaceY(toolbar.getSpacing());
        double height = 0.0;
        int count = 0;
        for (Node child : getChildren()) {
            if (!child.isManaged()) continue;
            double ch = LayoutUtils.snappedBoundHeight(child);
            height = vertical ? height + ch : Math.max(height, ch);
            count++;
        }
        if (vertical && count > 1) height += spacing * (count - 1);
        return topInset + height + bottomInset;
    }

    @Override
    protected double computeMaxWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        return getSkinnable().prefWidth(-1);
    }

    @Override
    protected double computeMaxHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        return getSkinnable().prefHeight(-1);
    }

    @Override
    protected void layoutChildren(double x, double y, double w, double h) {
        MFXToolbar toolbar = getSkinnable();
        if (toolbar.getOrientation() == Orientation.VERTICAL) {
            double spacing = snapSpaceY(toolbar.getSpacing());
            double contentHeight = computePrefHeight(-1, 0.0, 0.0, 0.0, 0.0);
            double childY = y + Math.max(0.0, (h - contentHeight) / 2.0);
            for (Node child : getChildren()) {
                if (!child.isManaged()) continue;
                double ch = LayoutUtils.snappedBoundHeight(child);
                double cw = snapSizeX(LayoutUtils.boundedSize(child.minWidth(-1), w, child.maxWidth(-1)));
                child.resizeRelocate(snapPositionX(x + (w - cw) / 2.0), snapPositionY(childY), cw, ch);
                childY += ch + spacing;
            }
            return;
        }

        double spacing = snapSpaceX(toolbar.getSpacing());
        double contentWidth = computePrefWidth(-1, 0.0, 0.0, 0.0, 0.0);
        double childX = x + Math.max(0.0, (w - contentWidth) / 2.0);
        for (Node child : getChildren()) {
            if (!child.isManaged()) continue;
            double cw = LayoutUtils.snappedBoundWidth(child);
            double ch = snapSizeY(LayoutUtils.boundedSize(child.minHeight(-1), h, child.maxHeight(-1)));
            child.resizeRelocate(snapPositionX(childX), snapPositionY(y + (h - ch) / 2.0), cw, ch);
            childX += cw + spacing;
        }
    }

    @Override
    public void dispose() {
        if (menu != null) {
            menu.uninstall();
            menu = null;
        }
        getChildren().clear();
        super.dispose();
    }
}
