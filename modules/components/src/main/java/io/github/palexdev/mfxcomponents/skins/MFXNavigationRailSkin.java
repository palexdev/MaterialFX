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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.palexdev.mfxcomponents.controls.MFXBadge;
import io.github.palexdev.mfxcomponents.controls.MFXNavigationRail;
import io.github.palexdev.mfxcomponents.controls.MFXNavigationRail.MFXNavigationRailItem;
import io.github.palexdev.mfxcomponents.controls.MFXSurface;
import io.github.palexdev.mfxcore.controls.BoundLabel;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;
import io.github.palexdev.mfxcore.utils.fx.PseudoClasses;
import io.github.palexdev.mfxeffects.animations.Animations;
import io.github.palexdev.mfxeffects.animations.Animations.KeyFrames;
import io.github.palexdev.mfxeffects.animations.Animations.TimelineBuilder;
import io.github.palexdev.mfxeffects.animations.motion.M3Motion;
import io.github.palexdev.mfxeffects.animations.motion.M3Motion.MotionPreset;
import io.github.palexdev.mfxeffects.beans.Position;
import io.github.palexdev.mfxeffects.ripple.MFXRippleGenerator;
import javafx.animation.Animation;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.SkinBase;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

import static io.github.palexdev.mfxcore.input.WhenEvent.intercept;
import static io.github.palexdev.mfxcore.observables.When.observe;
import static io.github.palexdev.mfxcore.utils.NumberUtils.clamp;
import static io.github.palexdev.mfxcore.utils.NumberUtils.lerp;
import static io.github.palexdev.mfxcore.utils.fx.InsetsUtils.uniform;

/// Default skin implementation for [MFXNavigationRail]. Extends [MFXSkinBase].
///
/// The header, if present, is wrapped in a [StackPane] with the '.header' style class and laid out at the top. The items
/// are stacked below it, as wide as the rail, at the position given by [MFXNavigationRail#alignmentProperty()]. The
/// space before each item is [MFXNavigationRail#spacingProperty()], unless the item sets its own with
/// [MFXNavigationRail#setGapBefore(MFXNavigationRailItem, Double)]. Negative gaps split the free height equally and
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
/// [MFXNavigationRailItemSkin], with the same curve and duration, starting from the same change. During the animation,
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

    private static final String FINAL_Y_KEY = "nav-rail-final-y";

    private final StackPane headerContainer;

    private final DoubleProperty expandProgress = new SimpleDoubleProperty(1.0);
    private Animation animation;
    private double fromWidth = -1.0;
    private double laidOutWidth;
    private final Rectangle revealClip = new Rectangle();
    private final Map<MFXNavigationRailItem, Double> fromY = new HashMap<>();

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
        for (MFXNavigationRailItem item : rail.getItems()) {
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
    protected double gapBefore(int index, MFXNavigationRailItem item) {
        if (index == 0) return 0.0;
        Double itemSpacing = MFXNavigationRail.getGapBefore(item);
        if (itemSpacing == null || itemSpacing < 0) return snapSpaceY(getSkinnable().getSpacing());
        return snapSpaceY(itemSpacing);
    }

    /// @return the total height of the items, spacing included
    protected double itemsHeight(double width) {
        List<MFXNavigationRailItem> items = getSkinnable().getItems();
        double height = 0.0;
        for (int i = 0; i < items.size(); i++) {
            MFXNavigationRailItem item = items.get(i);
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
        for (MFXNavigationRailItem item : rail.getItems()) {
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

        List<MFXNavigationRailItem> items = rail.getItems();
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
            MFXNavigationRailItem item = items.get(i);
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

    //================================================================================
    // Inner Classes
    //================================================================================

    /// Default skin implementation for [MFXNavigationRailItem]. Extends [MFXSkinBase].
    ///
    /// The children are, in this order: the indicator, a [Region] with the '.indicator' style class, a [MFXSurface] to
    /// show the various interaction states, a [MFXRippleGenerator], the icon (the item's graphic) and a [BoundLabel] for
    /// the text, whose graphic binding is removed. The surface and the ripple are resized and positioned exactly like the
    /// indicator, so that the states are shown on the indicator and not on the whole item. The indicator's growth on
    /// selection is driven entirely by CSS. The badge, when there is one, is the last child.
    ///
    /// #### Layout
    ///
    /// Every size comes from CSS: the indicator's pref height, its horizontal padding (around the icon and the text when
    /// expanded), the item's padding and its graphic text gap.
    /// - collapsed: the indicator is as wide as the item's content and at the top, the icon is centered in it, and the
    ///   text is centered below it
    /// - expanded: the indicator wraps the icon and the text plus its own padding, it is centered vertically and aligned
    ///   to the left, the icon is at its left padding, and the text follows the icon
    ///
    /// The pref sizes are always the ones of the final layout, see [MFXNavigationRailSkin].
    ///
    /// #### Badge
    ///
    /// The node is built by [MFXBadge#buildNode()] and handled by [#handleBadge()]. It is placed as M3 specifies: at
    /// the icon's top trailing corner, [MFXBadge#SMALL_OFFSET] or [MFXBadge#LARGE_OFFSET_X] and
    /// [MFXBadge#LARGE_OFFSET_Y] inside it, and kept within the item's bounds. It doesn't count in the item's size. In
    /// the expanded layout, the large badge follows the text instead, at [MFXBadge#TEXT_GAP] and centered on it, and
    /// the indicator wraps it too. Since it moves when the layout changes, it fades out and back in with the text.
    ///
    /// #### Animation
    ///
    /// When the item's [MFXNavigationRailItem#expandedProperty()] changes, the skin saves the current geometry of the
    /// indicator, the icon and the text, and animates a layout progress: the indicator and the icon are interpolated from
    /// the saved geometry to the final one, while the text never moves. It fades out where it was, jumps to its final
    /// position and fades back in. While the animation runs, the text is anchored to the item's starting y and to the
    /// final y stored by the rail in the item's properties, so that it stays fixed on screen and doesn't follow the
    /// item's overshoot.
    public static class MFXNavigationRailItemSkin extends MFXSkinBase<MFXNavigationRailItem> {

        private final Region indicator;
        private final MFXSurface surface;
        private final MFXRippleGenerator rg;
        private final BoundLabel label;
        private Label badge;

        private final DoubleProperty layoutProgress = new SimpleDoubleProperty(1.0);
        private Animation animation;
        private Geometry from;
        private boolean labelSwapped;
        private double startY;

        public MFXNavigationRailItemSkin(MFXNavigationRailItem item) {
            super(item);

            indicator = new Region();
            indicator.getStyleClass().add("indicator");
            indicator.setMouseTransparent(true);

            surface = new MFXSurface(item);

            rg = new MFXRippleGenerator(item);
            rg.getStyleClass().add("surface-ripple");
            rg.setClipSupplier(() -> {
                Region clip = new Region();
                clip.setBackground(new Background(new BackgroundFill(
                    Color.WHITE, uniform(999.0).toRadius(false), Insets.EMPTY))
                );
                return clip;
            });
            rg.setMeToPosConverter(me -> (me.getButton() == MouseButton.PRIMARY)
                ? Position.of(me.getX() - rg.getLayoutX(), me.getY() - rg.getLayoutY())
                : null
            );

            label = new BoundLabel(item);
            label.graphicProperty().unbind();
            label.setGraphic(null);
            label.setMouseTransparent(true);

            updateChildren();
        }

        /// Updates the children list in the order described by the class docs, adding the icon and the badge only if
        /// not `null`.
        protected void updateChildren() {
            Node icon = getSkinnable().getGraphic();
            List<Node> children = new ArrayList<>(List.of(indicator, surface, rg));
            if (icon != null) children.add(icon);
            children.add(label);
            if (badge != null) children.add(badge);
            getChildren().setAll(children);
        }

        /// Builds, updates or removes the badge node according to the item's badge. A `null` badge, or one with a
        /// `null` text, removes the node. Otherwise, the node shows the text and the ':large' pseudo state is active
        /// when the text is not blank.
        protected void handleBadge() {
            MFXBadge value = getSkinnable().getBadge();
            if (value == null || value.text() == null) {
                if (badge != null) {
                    getChildren().remove(badge);
                    badge = null;
                }
                return;
            }
            if (badge == null) {
                badge = MFXBadge.buildNode();
                badge.setMouseTransparent(true);
                getChildren().add(badge);
            }
            badge.setText(value.text());
            PseudoClasses.setOn(badge, "large", !value.text().isBlank());
        }

        private void animateLayout() {
            MFXNavigationRailItem item = getSkinnable();
            Node icon = item.getGraphic();
            from = new Geometry(
                indicator.getLayoutX(), indicator.getLayoutY(), indicator.getWidth(), indicator.getHeight(),
                icon != null ? icon.getLayoutX() + icon.getLayoutBounds().getMinX() : 0.0,
                icon != null ? icon.getLayoutY() + icon.getLayoutBounds().getMinY() : 0.0,
                label.getLayoutX() + label.getLayoutBounds().getMinX(),
                label.getLayoutY() + label.getLayoutBounds().getMinY()
            );
            startY = item.getLayoutY();
            if (Animations.isPlaying(animation))
                animation.stop();
            layoutProgress.set(0.0);
            labelSwapped = false;
            MotionPreset motion = MotionPreset.of(M3Motion.EXPRESSIVE_DEFAULT_SPATIAL.curve(), M3Motion.MEDIUM3);
            animation = TimelineBuilder.build()
                .add(KeyFrames.of(motion.millis(), layoutProgress, 1.0, motion.curve()))
                .add(KeyFrames.of(75.0, label.opacityProperty(), 0.0, M3Motion.EXPRESSIVE_FAST_EFFECTS.curve()))
                .add(KeyFrames.of(75.0, _ -> {
                    labelSwapped = true;
                    item.requestLayout();
                }))
                .add(KeyFrames.of(150.0, label.opacityProperty(), 1.0, M3Motion.EXPRESSIVE_DEFAULT_EFFECTS.curve()))
                .setOnFinished(_ -> from = null)
                .getAnimation();
            animation.play();
        }

        protected Geometry target(double x, double y, double w, double h) {
            MFXNavigationRailItem item = getSkinnable();
            Node icon = item.getGraphic();
            double iconW = icon != null ? snapSizeX(icon.prefWidth(-1)) : 0.0;
            double iconH = icon != null ? snapSizeY(icon.prefHeight(-1)) : 0.0;
            double labelW = snapSizeX(label.prefWidth(-1));
            double labelH = snapSizeY(label.prefHeight(-1));
            double indicatorH = snapSizeY(indicator.prefHeight(-1));
            double gap = item.getGraphicTextGap();

            if (!item.isExpanded()) {
                return new Geometry(
                    x, y, w, indicatorH,
                    x + (w - iconW) / 2.0, y + (indicatorH - iconH) / 2.0,
                    x + (w - labelW) / 2.0, y + indicatorH + gap
                );
            }

            double indicatorY = y + (h - indicatorH) / 2.0;
            double iconX = x + snapSpaceX(indicator.snappedLeftInset());
            double labelX = icon != null ? iconX + iconW + gap : iconX;
            double labelEnd = labelX + labelW + trailingBadgeWidth();
            double indicatorW = Math.min(w, labelEnd + snapSpaceX(indicator.snappedRightInset()) - x);
            return new Geometry(
                x, indicatorY, indicatorW, indicatorH,
                iconX, indicatorY + (indicatorH - iconH) / 2.0,
                labelX, indicatorY + (indicatorH - labelH) / 2.0
            );
        }

        /// @return the space the large badge takes after the text in the expanded layout, its width plus
        /// [MFXBadge#TEXT_GAP], or 0 when there is no badge or it is small
        protected double trailingBadgeWidth() {
            if (badge == null || badge.getText().isBlank()) return 0.0;
            return MFXBadge.TEXT_GAP + snapSizeX(Math.max(badge.minWidth(-1), badge.prefWidth(-1)));
        }

        @Override
        public void install() {
            MFXNavigationRailItem item = getSkinnable();
            listen(
                observe(this::updateChildren, item.graphicProperty()),
                observe(this::animateLayout, item.expandedProperty()),
                observe(this::handleBadge, item.badgeProperty()).executeNow(),
                observe(item::requestLayout, layoutProgress, item.graphicTextGapProperty())
            );
            onInput(
                intercept(item, MouseEvent.MOUSE_PRESSED).handle(e -> behavior().mousePressed(e, () -> rg.generate(e))),
                intercept(item, MouseEvent.MOUSE_RELEASED).handle(_ -> rg.release()),
                intercept(item, MouseEvent.MOUSE_EXITED).handle(_ -> rg.release()),
                intercept(item, MouseEvent.MOUSE_CLICKED).handle(e -> behavior().mouseClicked(e)),
                intercept(item, KeyEvent.KEY_PRESSED).handle(e -> behavior().keyPressed(e, () -> {
                    if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) {
                        rg.generate(indicator.getWidth() / 2.0, indicator.getHeight() / 2.0);
                        rg.release();
                    }
                }))
            );
        }

        @Override
        protected double computePrefWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
            MFXNavigationRailItem item = getSkinnable();
            Node icon = item.getGraphic();
            double iconW = icon != null ? snapSizeX(icon.prefWidth(-1)) : 0.0;
            double labelW = snapSizeX(label.prefWidth(-1));
            double target = item.isExpanded()
                ? snapSpaceX(indicator.snappedLeftInset()) + iconW + (icon != null ? item.getGraphicTextGap() : 0.0) +
                  labelW + trailingBadgeWidth() + snapSpaceX(indicator.snappedRightInset())
                : Math.max(snapSizeX(indicator.prefWidth(-1)), Math.max(iconW, labelW));
            return leftInset + target + rightInset;
        }

        @Override
        protected double computePrefHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
            MFXNavigationRailItem item = getSkinnable();
            double indicatorH = snapSizeY(indicator.prefHeight(-1));
            double target = item.isExpanded()
                ? indicatorH
                : indicatorH + item.getGraphicTextGap() + snapSizeY(label.prefHeight(-1));
            return topInset + target + bottomInset;
        }

        @Override
        protected void layoutChildren(double x, double y, double w, double h) {
            MFXNavigationRailItem item = getSkinnable();
            Node icon = item.getGraphic();
            Geometry to = target(x, y, w, h);
            double p = layoutProgress.get();
            Geometry start = from != null ? from : to;

            double indicatorX = lerp(start.indicatorX(), to.indicatorX(), p);
            double indicatorY = lerp(start.indicatorY(), to.indicatorY(), p);
            double indicatorW = lerp(start.indicatorW(), to.indicatorW(), p);
            double indicatorH = lerp(start.indicatorH(), to.indicatorH(), p);
            indicator.resizeRelocate(indicatorX, indicatorY, indicatorW, indicatorH);
            surface.resizeRelocate(indicatorX, indicatorY, indicatorW, indicatorH);
            rg.resizeRelocate(indicatorX, indicatorY, indicatorW, indicatorH);

            if (icon != null) {
                icon.autosize();
                icon.relocate(lerp(start.iconX(), to.iconX(), p), lerp(start.iconY(), to.iconY(), p));
            }
            label.autosize();
            double itemX = item.getLayoutX();
            double itemY = item.getLayoutY();
            boolean atTarget = labelSwapped || from == null;
            double labelX = atTarget ? to.labelX() : start.labelX();
            double labelY = atTarget ? to.labelY() : start.labelY();
            double finalY = item.getProperties().get(FINAL_Y_KEY) instanceof Double d ? d : itemY;
            double anchorY = from == null ? itemY : (atTarget ? finalY : startY);
            label.relocate(snapPositionX(itemX + labelX) - itemX, snapPositionY(anchorY + labelY) - itemY);

            if (badge != null) {
                badge.autosize();
                boolean large = !badge.getText().isBlank();
                boolean expandedLayout = atTarget == item.isExpanded();
                double badgeX;
                double badgeY;
                if (large && expandedLayout) {
                    badgeX = label.getLayoutX() + label.getWidth() + MFXBadge.TEXT_GAP;
                    badgeY = label.getLayoutY() + (label.getHeight() - badge.getHeight()) / 2.0;
                } else {
                    Node anchor = icon != null ? icon : label;
                    double anchorRight = anchor.getLayoutX() + anchor.getLayoutBounds().getMaxX();
                    double anchorTop = anchor.getLayoutY() + anchor.getLayoutBounds().getMinY();
                    double offsetX = large ? MFXBadge.LARGE_OFFSET_X : MFXBadge.SMALL_OFFSET;
                    double offsetY = large ? MFXBadge.LARGE_OFFSET_Y : MFXBadge.SMALL_OFFSET;
                    badgeX = Math.min(anchorRight - offsetX, item.getWidth() - badge.getWidth());
                    badgeY = Math.max(anchorTop + offsetY - badge.getHeight(), 0.0);
                }
                badge.setOpacity(large ? label.getOpacity() : 1.0);
                badge.relocate(snapPositionX(badgeX), snapPositionY(badgeY));
            }
        }

        @Override
        public void dispose() {
            if (Animations.isPlaying(animation))
                animation.stop();
            label.setOpacity(1.0);
            surface.dispose();
            rg.dispose();
            getChildren().clear();
            super.dispose();
        }

        /// The position and size of the indicator, and the position of the icon and the text, used to save the layout at
        /// the start of the animation and to describe the final one.
        protected record Geometry(
            double indicatorX, double indicatorY, double indicatorW, double indicatorH,
            double iconX, double iconY,
            double labelX, double labelY
        ) {}
    }
}
