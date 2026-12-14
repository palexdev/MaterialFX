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

import java.util.List;

import io.github.palexdev.mfxcomponents.controls.MFXNavigationBar;
import io.github.palexdev.mfxcomponents.controls.MFXNavigationItem;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;

import static io.github.palexdev.mfxcore.observables.When.observe;
import static io.github.palexdev.mfxcore.utils.NumberUtils.clamp;

/// Default skin implementation for [MFXNavigationBar]. Extends [MFXSkinBase]. The bar's items are its only children.
///
/// #### Layout
///
/// The items are as tall as the bar, insets excluded, and their edges are snapped to the pixel grid. By default they
/// split the bar's width in equal parts.
///
/// When the bar is expanded, the items take only a portion of the width, and are centered in it. The portion is the one
/// used by Compose and depends on the number of items: 60% with three of them, 10% more for each further item, up to
/// the whole width. The items split it in equal parts, but one that needs more space can grow up to the width it would
/// have if the bar was not expanded.
///
/// #### Sizes
///
/// The bar is never narrower than its pref width, which is the widest item multiplied by the number of items. It is as
/// tall as its tallest item, and its max height is equal to the pref one. The theme sets a larger min height.
public class MFXNavigationBarSkin extends MFXSkinBase<MFXNavigationBar> {

    //================================================================================
    // Constructors
    //================================================================================

    public MFXNavigationBarSkin(MFXNavigationBar bar) {
        super(bar);
        updateChildren();
    }

    //================================================================================
    // Methods
    //================================================================================

    /// Updates the children list with the bar's items.
    protected void updateChildren() {
        getChildren().setAll(getSkinnable().getItems());
    }

    /// @return the width of the given item, given the width available for all of them. See the class docs for how it is
    /// computed
    protected double itemWidth(MFXNavigationItem item, double availableWidth) {
        MFXNavigationBar bar = getSkinnable();
        int count = bar.getItems().size();
        double maxWidth = availableWidth / count;
        double minWidth = bar.isExpanded() ? maxWidth * Math.min(1.0, (count + 3) / 10.0) : maxWidth;
        return clamp(snapSizeX(item.prefWidth(-1)), minWidth, maxWidth);
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    public void install() {
        MFXNavigationBar bar = getSkinnable();
        listen(
            observe(this::updateChildren, bar.getItems()),
            observe(bar::requestLayout, bar.expandedProperty())
        );
    }

    @Override
    protected double computeMinWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        return getSkinnable().prefWidth(height);
    }

    @Override
    protected double computePrefWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        List<MFXNavigationItem> items = getSkinnable().getItems();
        double widestItem = 0.0;
        for (MFXNavigationItem item : items) widestItem = Math.max(widestItem, snapSizeX(item.prefWidth(-1)));
        return leftInset + widestItem * items.size() + rightInset;
    }

    @Override
    protected double computeMinHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        return getSkinnable().prefHeight(width);
    }

    @Override
    protected double computePrefHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        double tallestItem = 0.0;
        for (MFXNavigationItem item : getSkinnable().getItems()) {
            tallestItem = Math.max(tallestItem, snapSizeY(item.prefHeight(-1)));
        }
        return topInset + tallestItem + bottomInset;
    }

    @Override
    protected double computeMaxHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        return getSkinnable().prefHeight(width);
    }

    @Override
    protected void layoutChildren(double x, double y, double w, double h) {
        List<MFXNavigationItem> items = getSkinnable().getItems();
        double contentWidth = 0.0;
        for (MFXNavigationItem item : items) contentWidth += itemWidth(item, w);

        double itemX = x + (w - contentWidth) / 2.0;
        for (MFXNavigationItem item : items) {
            double start = snapPositionX(itemX);
            itemX += itemWidth(item, w);
            item.resizeRelocate(start, y, snapPositionX(itemX) - start, h);
        }
    }

    @Override
    public void dispose() {
        getChildren().clear();
        super.dispose();
    }
}
