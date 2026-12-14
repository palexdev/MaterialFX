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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.palexdev.mfxcomponents.controls.MFXNavigationItem;
import io.github.palexdev.mfxcomponents.controls.MFXNavigationRail;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;
import io.github.palexdev.mfxeffects.animations.Animations;
import io.github.palexdev.mfxeffects.animations.Animations.KeyFrames;
import io.github.palexdev.mfxeffects.animations.Animations.TimelineBuilder;
import io.github.palexdev.mfxeffects.animations.motion.M3Motion;
import io.github.palexdev.mfxeffects.animations.motion.M3Motion.MotionPreset;
import javafx.animation.Animation;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.HPos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.SkinBase;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;

import static io.github.palexdev.mfxcore.observables.When.observe;
import static io.github.palexdev.mfxcore.utils.NumberUtils.clamp;
import static io.github.palexdev.mfxcore.utils.NumberUtils.lerp;

/// Default skin implementation for [MFXNavigationRail]. Extends [MFXSkinBase].
///
/// The header, if present, is wrapped in a [StackPane] with the '.header' style class and laid out at the top. The items
/// are stacked below it, as wide as the rail, at the position given by [MFXNavigationRail#alignmentProperty()]. The
/// space before each item is [MFXNavigationRail#spacingProperty()], unless the item sets its own with
/// [MFXNavigationRail#setGapBefore(MFXNavigationItem, Double)]. Negative gaps split the free height equally and
/// leave nothing for the alignment.
///
/// #### Width
///
/// When collapsed, the rail is as wide as its min width (set from CSS). When expanded, it fits its content, which is
/// the widest between the header and the items, clamped between 220 and 360 as the specs require. The max width is
/// always equal to the pref width, so that parents don't stretch the rail.
///
/// #### Animation
///
/// The animation between collapsed and expanded computes the final layout first and then moves everything towards it
/// in a straight line, so that all icons move together towards fixed targets:
/// - when [MFXNavigationRail#expandedProperty()] changes, the skin saves the width the rail had at its last layout and
///   the current y of each item. The width is not read from the rail itself because, when the rail is modal, its
///   width may already have been changed by the time the skin is notified
/// - the items report their final sizes right away, so the final width and positions are known from the first frame
/// - the items are resized to the final width immediately, while the rail's width and the items' y are interpolated
///   from the saved values to the final ones
///
/// The rail animates only its width and the items' y. Each item animates its own content, see
/// [MFXNavigationItemSkin], with the same curve and duration, starting from the same change. During the animation,
/// the rail also stores each item's final y in the item's properties, so that the item can keep its text fixed on
/// screen without knowing the rail's layout.
///
/// #### Modal rail
///
/// A modal rail, see [MFXNavigationRail#installModal(Node, boolean)], is unmanaged and animates differently.
///
/// The problem: a [Region] draws its background aligned to the pixel grid, so an animated width moves the rail's edge
/// in steps of one pixel. A standard rail hides this because the content next to it moves too. A modal rail expands
/// over a still backdrop, and the steps become clearly visible.
///
/// The solution: instead of animating the width, the skin reveals the rail with a clip.
/// - during the animation, the rail is as wide as the larger between the start and the final width, so its background
///   is already complete
/// - a [Rectangle] clip goes from the start width to the final one, with the same curve and without snapping.
///   Shapes are antialiased at fractional sizes, so the edge moves smoothly
/// - when the animation ends, the clip is removed and the rail takes its final width
public class MFXNavigationRailSkin extends MFXSkinBase<MFXNavigationRail> {

    //================================================================================
    // Properties
    //================================================================================

    static final String FINAL_Y_KEY = "nav-rail-final-y";

    private final StackPane headerContainer;

    private final DoubleProperty expandProgress = new SimpleDoubleProperty(1.0);
    private Animation animation;
    private double fromWidth = -1.0;
    private double laidOutWidth;
    private final Rectangle revealClip = new Rectangle();
    private final Map<MFXNavigationItem, Double> fromY = new HashMap<>();

    //================================================================================
    // Constructors
    //================================================================================

    public MFXNavigationRailSkin(MFXNavigationRail rail) {
        super(rail);

        headerContainer = new StackPane();
        headerContainer.getStyleClass().add("header");
        updateChildren();
    }

    //================================================================================
    // Methods
    //================================================================================

    /// Updates the children list: the header container, if there is a header, followed by the items.
    protected void updateChildren() {
        MFXNavigationRail rail = getSkinnable();
        Node header = rail.getHeader();
        if (header != null) {
            headerContainer.getChildren().setAll(header);
            getChildren().setAll(headerContainer);
        } else {
            headerContainer.getChildren().clear();
            getChildren().clear();
        }
        getChildren().addAll(rail.getItems());
    }

    private void animateExpand() {
        MFXNavigationRail rail = getSkinnable();
        fromWidth = laidOutWidth;
        fromY.clear();
        for (MFXNavigationItem item : rail.getItems()) {
            fromY.put(item, item.getLayoutY());
        }
        if (Animations.isPlaying(animation))
            animation.stop();
        expandProgress.set(0.0);
        MotionPreset motion = MotionPreset.of(M3Motion.EXPRESSIVE_DEFAULT_SPATIAL.curve(), M3Motion.MEDIUM3);
        animation = TimelineBuilder.build()
            .add(KeyFrames.of(motion.millis(), expandProgress, 1.0, motion.curve()))
            .setOnFinished(_ -> {
                fromWidth = -1.0;
                fromY.clear();
                rail.requestLayout();
            })
            .getAnimation();
        animation.play();
    }

    protected double targetWidth(double leftInset, double rightInset) {
        MFXNavigationRail rail = getSkinnable();
        if (!rail.isExpanded()) return snapSizeX(rail.minWidth(-1));
        return snapSizeX(clamp(leftInset + contentWidth() + rightInset, 220.0, 360.0));
    }

    /// @return the space before the item at the given index: 0 for the first item, the item's own gap if it is set and
    /// not negative, otherwise [MFXNavigationRail#spacingProperty()]. The free height taken by negative gaps is added
    /// in [#layoutChildren(double, double, double, double)]
    protected double gapBefore(int index, MFXNavigationItem item) {
        if (index == 0) return 0.0;
        Double itemSpacing = MFXNavigationRail.getGapBefore(item);
        if (itemSpacing == null || itemSpacing < 0) return snapSpaceY(getSkinnable().getSpacing());
        return snapSpaceY(itemSpacing);
    }

    /// @return the total height of the items, spacing included
    protected double itemsHeight(double width) {
        List<MFXNavigationItem> items = getSkinnable().getItems();
        double height = 0.0;
        for (int i = 0; i < items.size(); i++) {
            MFXNavigationItem item = items.get(i);
            height += gapBefore(i, item) + snapSizeY(item.prefHeight(width));
        }
        return height;
    }

    /// @return the height of the header container plus the [MFXNavigationRail#headerGapProperty()], or 0 if there is
    /// no header
    protected double headerHeight(double width) {
        if (getSkinnable().getHeader() == null) return 0.0;
        return snapSizeY(headerContainer.prefHeight(width)) + snapSpaceY(getSkinnable().getHeaderGap());
    }

    /// @return the widest pref width between the header container and the items
    protected double contentWidth() {
        MFXNavigationRail rail = getSkinnable();
        double width = rail.getHeader() != null ? snapSizeX(headerContainer.prefWidth(-1)) : 0.0;
        for (MFXNavigationItem item : rail.getItems()) {
            width = Math.max(width, snapSizeX(item.prefWidth(-1)));
        }
        return width;
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    public void install() {
        MFXNavigationRail rail = getSkinnable();
        listen(
            observe(this::updateChildren, rail.headerProperty(), rail.getItems()),
            observe(this::animateExpand, rail.expandedProperty()),
            observe(rail::requestLayout, expandProgress, rail.alignmentProperty(), rail.spacingProperty(), rail.headerGapProperty())
        );
    }

    @Override
    protected double computeMinWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        return leftInset + contentWidth() + rightInset;
    }

    @Override
    protected double computePrefWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        double target = targetWidth(leftInset, rightInset);
        if (fromWidth < 0.0) return target;
        if (!getSkinnable().isManaged()) return Math.max(fromWidth, target);
        return snapSizeX(lerp(fromWidth, target, expandProgress.get()));
    }

    @Override
    protected double computeMaxWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        return getSkinnable().prefWidth(height);
    }

    /// Returns the pref height. The default implementation of [SkinBase] derives the min height from
    /// the current position of the children, which follow the animation. The overshoot at the end of a collapse would
    /// then make the rail taller than its parent, and the extra height would never be given back.
    @Override
    protected double computeMinHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        return computePrefHeight(width, topInset, rightInset, bottomInset, leftInset);
    }

    @Override
    protected double computePrefHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        double contentWidth = width - leftInset - rightInset;
        return topInset + headerHeight(contentWidth) + itemsHeight(contentWidth) + bottomInset;
    }

    @Override
    protected void layoutChildren(double x, double y, double w, double h) {
        MFXNavigationRail rail = getSkinnable();
        laidOutWidth = rail.getWidth();

        double itemsTop = y;
        if (rail.getHeader() != null) {
            double headerHeight = snapSizeY(headerContainer.prefHeight(w));
            layoutInArea(headerContainer, x, y, w, headerHeight, 0, HPos.LEFT, VPos.TOP);
            itemsTop += headerHeight + snapSpaceY(rail.getHeaderGap());
        }

        List<MFXNavigationItem> items = rail.getItems();
        double contentHeight = itemsHeight(w);
        int fillingGaps = 0;
        for (int i = 1; i < items.size(); i++) {
            Double itemSpacing = MFXNavigationRail.getGapBefore(items.get(i));
            if (itemSpacing != null && itemSpacing < 0) fillingGaps++;
        }
        double fillPortion = 0.0;
        if (fillingGaps > 0) {
            double freeSpace = Math.max(0.0, y + h - itemsTop - contentHeight);
            fillPortion = freeSpace / fillingGaps;
            contentHeight += freeSpace;
        }

        double itemY = switch (rail.getAlignment()) {
            case CENTER -> Math.max(itemsTop, y + (h - contentHeight) / 2.0);
            case BOTTOM, BASELINE -> Math.max(itemsTop, y + h - contentHeight);
            default -> itemsTop;
        };
        double itemW = targetWidth(snappedLeftInset(), snappedRightInset()) - snappedLeftInset() - snappedRightInset();
        double p = expandProgress.get();
        for (int i = 0; i < items.size(); i++) {
            MFXNavigationItem item = items.get(i);
            Double itemSpacing = MFXNavigationRail.getGapBefore(item);
            itemY += gapBefore(i, item);
            if (i > 0 && itemSpacing != null && itemSpacing < 0) itemY += fillPortion;
            double itemHeight = snapSizeY(item.prefHeight(itemW));
            double finalY = snapPositionY(itemY);
            Double startY = fromY.get(item);
            item.getProperties().put(FINAL_Y_KEY, finalY);
            item.resizeRelocate(x, startY != null ? lerp(startY, finalY, p) : finalY, itemW, itemHeight);
            itemY += itemHeight;
        }

        if (!rail.isManaged() && fromWidth >= 0.0) {
            revealClip.setWidth(lerp(fromWidth, targetWidth(snappedLeftInset(), snappedRightInset()), p));
            revealClip.setHeight(rail.getHeight());
            if (rail.getClip() != revealClip) rail.setClip(revealClip);
        } else if (rail.getClip() == revealClip) {
            rail.setClip(null);
        }
    }

    @Override
    public void dispose() {
        if (Animations.isPlaying(animation))
            animation.stop();
        fromY.clear();
        if (getSkinnable().getClip() == revealClip) getSkinnable().setClip(null);
        headerContainer.getChildren().clear();
        getChildren().clear();
        super.dispose();
    }
}
