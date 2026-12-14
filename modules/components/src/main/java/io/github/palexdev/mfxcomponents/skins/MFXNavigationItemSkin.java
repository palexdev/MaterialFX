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
import java.util.List;

import io.github.palexdev.mfxcomponents.controls.MFXBadge;
import io.github.palexdev.mfxcomponents.controls.MFXNavigationItem;
import io.github.palexdev.mfxcomponents.controls.MFXNavigationRail;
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
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;

import static io.github.palexdev.mfxcore.input.WhenEvent.intercept;
import static io.github.palexdev.mfxcore.observables.When.observe;
import static io.github.palexdev.mfxcore.utils.NumberUtils.lerp;
import static io.github.palexdev.mfxcore.utils.fx.InsetsUtils.uniform;

/// Default skin implementation for [MFXNavigationItem]. Extends [MFXSkinBase].
///
/// The children are, in this order: the indicator, a [Region] with the '.indicator' style class, a [MFXSurface] to
/// show the various interaction states, a [MFXRippleGenerator], the icon (the item's graphic) and a [BoundLabel] for
/// the text, whose graphic binding is removed. The surface and the ripple are resized and positioned exactly like the
/// indicator, so that the states are shown on the indicator and not on the whole item. The indicator's growth on
/// selection is driven entirely by CSS. The badge, when there is one, is the last child.
///
/// #### Layout
///
/// Every size comes from CSS: the indicator's pref size, its horizontal padding (around the icon and the text when
/// expanded), the item's padding and its graphic text gap.
/// - collapsed: the indicator has its pref size, with the icon in its center and the text below it. This group is
///   centered in the item
/// - expanded: the indicator wraps the icon and the text plus its own padding. It is centered vertically, and placed
///   horizontally according to the item's alignment. The icon is at its left padding, and the text follows the icon
///
/// The pref sizes are always the ones of the final layout, see [MFXNavigationRailSkin].
///
/// #### Badge
///
/// The node is built by [MFXBadge#buildNode()] and handled by [#handleBadge()]. It is placed as M3 specifies: at
/// the icon's top trailing corner, [MFXBadge#SMALL_OFFSET] or [MFXBadge#LARGE_OFFSET_X] and
/// [MFXBadge#LARGE_OFFSET_Y] inside it, and kept within the item's bounds. It doesn't count in the item's size.
///
/// In an expanded [MFXNavigationRail], the large badge follows the text instead, at [MFXBadge#TEXT_GAP] and centered on
/// it, and the indicator wraps it too. Since it moves when the layout changes, it fades out and back in with the text.
///
/// #### Animation
///
/// The change between the two layouts is animated only in a [MFXNavigationRail]. With any other parent, the item takes
/// its final layout right away.
///
/// When the item's [MFXNavigationItem#expandedProperty()] changes, the skin saves the current geometry of the
/// indicator, the icon and the text, and animates a layout progress: the indicator and the icon are interpolated from
/// the saved geometry to the final one, while the text never moves. It fades out where it was, jumps to its final
/// position and fades back in. While the animation runs, the text is anchored to the item's starting y and to the
/// final y stored by the rail in the item's properties, so that it stays fixed on screen and doesn't follow the
/// item's overshoot.
public class MFXNavigationItemSkin extends MFXSkinBase<MFXNavigationItem> {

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

    public MFXNavigationItemSkin(MFXNavigationItem item) {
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

    private boolean isInRail() {
        return getSkinnable().getParent() instanceof MFXNavigationRail;
    }

    private void animateLayout() {
        MFXNavigationItem item = getSkinnable();
        if (!isInRail()) {
            item.requestLayout();
            return;
        }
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
        MFXNavigationItem item = getSkinnable();
        Node icon = item.getGraphic();
        double iconW = icon != null ? snapSizeX(icon.prefWidth(-1)) : 0.0;
        double iconH = icon != null ? snapSizeY(icon.prefHeight(-1)) : 0.0;
        double labelW = snapSizeX(label.prefWidth(-1));
        double labelH = snapSizeY(label.prefHeight(-1));
        double indicatorH = snapSizeY(indicator.prefHeight(-1));
        double gap = item.getGraphicTextGap();

        if (!item.isExpanded()) {
            double indicatorW = Math.min(w, snapSizeX(indicator.prefWidth(-1)));
            double indicatorX = snapPositionX(x + (w - indicatorW) / 2.0);
            double indicatorY = snapPositionY(y + (h - indicatorH - gap - labelH) / 2.0);
            return new Geometry(
                indicatorX, indicatorY, indicatorW, indicatorH,
                x + (w - iconW) / 2.0, indicatorY + (indicatorH - iconH) / 2.0,
                x + (w - labelW) / 2.0, indicatorY + indicatorH + gap
            );
        }

        double leftInset = snapSpaceX(indicator.snappedLeftInset());
        double rightInset = snapSpaceX(indicator.snappedRightInset());
        double iconSpace = icon != null ? iconW + gap : 0.0;
        double indicatorW = Math.min(w, leftInset + iconSpace + labelW + trailingBadgeWidth() + rightInset);
        double indicatorX = switch (item.getAlignment().getHpos()) {
            case LEFT -> x;
            case CENTER -> snapPositionX(x + (w - indicatorW) / 2.0);
            case RIGHT -> x + w - indicatorW;
        };
        double indicatorY = y + (h - indicatorH) / 2.0;
        double iconX = indicatorX + leftInset;
        return new Geometry(
            indicatorX, indicatorY, indicatorW, indicatorH,
            iconX, indicatorY + (indicatorH - iconH) / 2.0,
            iconX + iconSpace, indicatorY + (indicatorH - labelH) / 2.0
        );
    }

    /// @return the space the large badge takes after the text in the expanded layout, its width plus
    /// [MFXBadge#TEXT_GAP], or 0 when there is no badge, it is small, or the item is not in a [MFXNavigationRail]
    protected double trailingBadgeWidth() {
        if (badge == null || badge.getText().isBlank() || !isInRail()) return 0.0;
        return MFXBadge.TEXT_GAP + snapSizeX(Math.max(badge.minWidth(-1), badge.prefWidth(-1)));
    }

    @Override
    public void install() {
        MFXNavigationItem item = getSkinnable();
        listen(
            observe(this::updateChildren, item.graphicProperty()),
            observe(this::animateLayout, item.expandedProperty()),
            observe(this::handleBadge, item.badgeProperty()).executeNow(),
            observe(item::requestLayout, layoutProgress, item.graphicTextGapProperty(), item.alignmentProperty())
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
        MFXNavigationItem item = getSkinnable();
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
        MFXNavigationItem item = getSkinnable();
        double indicatorH = snapSizeY(indicator.prefHeight(-1));
        double target = item.isExpanded()
            ? indicatorH
            : indicatorH + item.getGraphicTextGap() + snapSizeY(label.prefHeight(-1));
        return topInset + target + bottomInset;
    }

    @Override
    protected void layoutChildren(double x, double y, double w, double h) {
        MFXNavigationItem item = getSkinnable();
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
        double finalY = item.getProperties().get(MFXNavigationRailSkin.FINAL_Y_KEY) instanceof Double d ? d : itemY;
        double anchorY = from == null ? itemY : (atTarget ? finalY : startY);
        label.relocate(snapPositionX(itemX + labelX) - itemX, snapPositionY(anchorY + labelY) - itemY);

        if (badge != null) {
            badge.autosize();
            boolean large = !badge.getText().isBlank();
            boolean expandedLayout = atTarget == item.isExpanded();
            double badgeX;
            double badgeY;
            if (large && expandedLayout && isInRail()) {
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
