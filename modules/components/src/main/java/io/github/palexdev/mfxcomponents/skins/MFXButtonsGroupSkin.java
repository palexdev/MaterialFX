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

import io.github.palexdev.mfxcomponents.controls.MFXButtonsGroup;
import io.github.palexdev.mfxcomponents.variants.ButtonVariants.GroupVariant;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;
import io.github.palexdev.mfxcore.utils.fx.LayoutUtils;
import io.github.palexdev.mfxeffects.animations.Animations;
import io.github.palexdev.mfxeffects.animations.Animations.KeyFrames;
import io.github.palexdev.mfxeffects.animations.Animations.TimelineBuilder;
import io.github.palexdev.mfxeffects.animations.motion.M3Motion;
import io.github.palexdev.mfxeffects.animations.motion.M3Motion.MotionPreset;
import javafx.animation.Animation;
import javafx.beans.binding.Bindings;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.Node;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;

import static io.github.palexdev.mfxcore.input.WhenEvent.intercept;
import static io.github.palexdev.mfxcore.observables.When.observe;

/// Default skin implementation for all [MFXButtonsGroups][MFXButtonsGroup].
///
/// The layout is simple: every button in [MFXButtonsGroup#getButtons()] is positioned in a row spaced by
/// the [MFXButtonsGroup#spacingProperty()]'s value, just like a [HBox].
///
/// In [standard][GroupVariant#STANDARD] groups, the pressed button expands while its neighbors shrink to make room for
/// it, as described by the M3 Expressive specs. See [#expand(List, double\[\], int)] and [#animate(double)].
public class MFXButtonsGroupSkin extends MFXSkinBase<MFXButtonsGroup> {

    //================================================================================
    // Properties
    //================================================================================

    public static final double EXPANDED_RATIO = 0.15;

    protected Node pressed;
    protected final DoubleProperty expansion = new SimpleDoubleProperty(0.0);
    protected Animation animation;

    //================================================================================
    // Constructors
    //================================================================================

    public MFXButtonsGroupSkin(MFXButtonsGroup group) {
        super(group);
    }

    //================================================================================
    // Methods
    //================================================================================

    /// Expands the button at index `i` by modifying the given `widths` in place.
    ///
    /// The button grows by [#EXPANDED_RATIO] of its width, scaled by the current [#expansion] value. The extra space
    /// is taken from the neighbors, so the total width of the group never changes: a button in the middle takes half
    /// from each side, one at either end takes everything from its only neighbor. A neighbor never shrinks more than
    /// its right inset, so that only its padding is consumed (see also [MFXButtonSkin]).
    protected void expand(List<Node> children, double[] widths, int i) {
        int last = children.size() - 1;
        double fraction = expansion.get();
        if (i > 0 && i < last) {
            double limit = Math.min(
                ((Region) children.get(i - 1)).snappedRightInset(),
                ((Region) children.get(i + 1)).snappedRightInset()
            );
            double growth = Math.round(fraction * Math.min(EXPANDED_RATIO * widths[i] / 2.0, limit));
            widths[i - 1] -= growth;
            widths[i + 1] -= growth;
            widths[i] += growth * 2.0;
        } else {
            int n = (i == 0) ? 1 : i - 1;
            double limit = ((Region) children.get(n)).snappedRightInset();
            double growth = Math.round(fraction * Math.min(EXPANDED_RATIO * widths[i], limit));
            widths[n] -= growth;
            widths[i] += growth;
        }
    }

    /// Animates [#expansion] to the given target, `1.0` on press and `0.0` on release, with the
    /// [M3Motion#STANDARD_FAST_SPATIAL] preset. Every change of the value requests a new layout.
    protected void animate(double target) {
        stopAnimation();
        MotionPreset motion = M3Motion.STANDARD_FAST_SPATIAL;
        animation = TimelineBuilder.build()
            .add(KeyFrames.of(motion.millis(), expansion, target, motion.curve()))
            .getAnimation();
        animation.play();
    }

    protected void stopAnimation() {
        if (Animations.isPlaying(animation)) animation.stop();
    }

    /// @return whether the group type is [GroupVariant#STANDARD]
    protected boolean isStandard() {
        return getSkinnable().getAppliedVariants().get(GroupVariant.class) == GroupVariant.STANDARD;
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    public void install() {
        MFXButtonsGroup group = getSkinnable();
        Bindings.bindContent(getChildren(), group.getButtons());
        listen(observe(group::requestLayout, group.spacingProperty(), expansion));
        onInput(
            intercept(group, MouseEvent.MOUSE_PRESSED).handle(e -> {
                if (e.getButton() != MouseButton.PRIMARY || !isStandard()) return;
                Node child = (Node) e.getTarget();
                while (child != null && child.getParent() != group) child = child.getParent();
                if (child == null) return;
                if (child != pressed) {
                    stopAnimation();
                    expansion.set(0.0);
                    pressed = child;
                }
                animate(1.0);
            }).asFilter(),
            intercept(group, MouseEvent.MOUSE_RELEASED).handle(_ -> animate(0.0)).asFilter(),
            intercept(group, MouseEvent.MOUSE_EXITED_TARGET).handle(e -> {
                if (e.getTarget() == pressed) animate(0.0);
            }).asFilter(),
            intercept(group, MouseEvent.MOUSE_ENTERED_TARGET).handle(e -> {
                if (e.getTarget() == pressed && e.isPrimaryButtonDown()) animate(1.0);
            }).asFilter()
        );
    }

    @Override
    protected double computePrefWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        double spacing = getSkinnable().getSpacing();
        return getChildren().stream()
                   .mapToDouble(LayoutUtils::snappedBoundWidth)
                   .sum() + leftInset + rightInset + (spacing * (getChildren().size() - 1));
    }

    @Override
    protected double computePrefHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        return getChildren().stream()
                   .mapToDouble(LayoutUtils::snappedBoundHeight)
                   .max()
                   .orElse(0.0) + topInset + bottomInset;
    }

    @Override
    protected double computeMaxWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        return getSkinnable().prefWidth(height);
    }

    @Override
    protected double computeMaxHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        return getSkinnable().prefHeight(width);
    }

    @Override
    protected void layoutChildren(double x, double y, double w, double h) {
        MFXButtonsGroup group = getSkinnable();
        List<Node> children = getChildren();
        double[] widths = children.stream()
            .mapToDouble(LayoutUtils::snappedBoundWidth)
            .toArray();
        int i = children.indexOf(pressed);
        if (i >= 0 && children.size() > 1 && isStandard()) expand(children, widths, i);

        double spacing = snapSpaceX(group.getSpacing());
        double advance = 0.0;
        for (int j = 0; j < children.size(); j++) {
            Node child = children.get(j);
            double cw = widths[j];
            double ch = LayoutUtils.boundedSize(child.minHeight(cw), h, child.maxHeight(cw));
            child.resizeRelocate(
                snapPositionX(x + advance),
                snapPositionY(y + (h - ch) / 2.0),
                cw,
                snapSizeY(ch)
            );
            advance += cw + spacing;
        }
    }

    @Override
    public void dispose() {
        MFXButtonsGroup group = getSkinnable();
        stopAnimation();
        pressed = null;
        Bindings.unbindContent(getChildren(), group.getButtons());
        getChildren().clear();
        super.dispose();
    }
}
