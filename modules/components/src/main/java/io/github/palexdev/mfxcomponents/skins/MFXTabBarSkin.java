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

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import io.github.palexdev.mfxcomponents.controls.MFXBadge;
import io.github.palexdev.mfxcomponents.controls.MFXIconButton;
import io.github.palexdev.mfxcomponents.controls.MFXTabBar;
import io.github.palexdev.mfxcomponents.controls.MFXTabBar.MFXTab;
import io.github.palexdev.mfxcomponents.variants.ButtonVariants.SizeVariant;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;
import io.github.palexdev.mfxcore.utils.fx.PseudoClasses;
import io.github.palexdev.mfxeffects.animations.Animations;
import io.github.palexdev.mfxeffects.animations.Animations.KeyFrames;
import io.github.palexdev.mfxeffects.animations.Animations.TimelineBuilder;
import io.github.palexdev.mfxeffects.animations.MomentumTransition;
import io.github.palexdev.mfxeffects.animations.motion.M3Motion;
import io.github.palexdev.mfxeffects.animations.motion.M3Motion.MotionPreset;
import io.github.palexdev.mfxeffects.animations.motion.Motion;
import javafx.animation.Animation;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.event.ActionEvent;
import javafx.geometry.Bounds;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.SkinBase;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Region;
import javafx.scene.shape.Rectangle;

import static io.github.palexdev.mfxcore.input.WhenEvent.intercept;
import static io.github.palexdev.mfxcore.observables.When.observe;
import static io.github.palexdev.mfxcore.observables.When.onInvalidated;
import static io.github.palexdev.mfxcore.utils.NumberUtils.clamp;

/// Default skin implementation for [MFXTabBar]. Extends [MFXSkinBase].
///
/// The tabs and the indicator, a [Region] with the '.indicator' style class, are the children of a [Group]. The group
/// moves as a whole when the bar scrolls, so the indicator scrolls along with the tabs. The skin's other two children
/// are the scroll buttons, two extra small [MFXIconButtons][MFXIconButton] with the '.scroll-button' style class, plus
/// '.left' or '.right'. When the bar is empty, the indicator and the buttons are hidden.
///
/// #### Layout
///
/// The tabs fill the bar's height, insets excluded. Fixed tabs split the width in equal parts, with every edge snapped
/// to the pixel grid, so that together they fill it exactly. Scrollable tabs get their pref width, never less than
/// their min width.
///
/// The bar is as tall as its tallest tab, and its min and max heights are equal to the pref one. A fixed bar is never
/// narrower than its pref width, which is the widest tab multiplied by the number of tabs. A scrollable bar can shrink
/// down to its insets, and its pref width is the sum of the tabs' widths.
///
/// #### Scrolling
///
/// When a scrollable bar is narrower than its tabs, the scroll buttons appear at its sides, and the tabs are shown in
/// the viewport between them. The group is clipped to the viewport and shifted by the scroll offset, clamped between 0
/// and the total width of the tabs minus the viewport's width.
///
/// The offset changes in three ways:
/// - when the selection changes, the bar scrolls so that the selected tab is centered in the viewport, or as close to
///   the center as the offset allows
/// - the mouse wheel scrolls with momentum, using the horizontal delta if there is one and the vertical one otherwise.
///   When the bar can't scroll further, the event isn't consumed, so that a parent can scroll instead
/// - the buttons scroll by whole tabs. The left one scrolls back until the last tab that starts before the viewport's
///   left edge ends at the viewport's right edge. The right one scrolls forward until the first tab that ends after
///   the viewport's right edge starts at the viewport's left edge. If that tab covers the whole viewport, they scroll
///   by the viewport's width instead. During a scroll animation, the buttons start from where it will end, so that
///   quick clicks add up
///
/// The buttons can't be focused with the keyboard, and each one is disabled when the bar can't scroll further in its
/// direction.
///
/// #### Indicator
///
/// The indicator sits at the bottom of the bar, horizontally centered on the selected tab. Its height comes from CSS,
/// and its width depends on [MFXTabBar#indicatorFitsContentProperty()]: either the width of the selected tab's
/// content, never less than the indicator's min width, or the width of the whole tab. When the selection changes, the
/// indicator slides and resizes towards the new tab. Any other change, a resize of the bar for example, moves it
/// immediately.
///
/// #### Animations
///
/// The animations only change the indicator's position and width or the scroll offset. Every change requests a layout,
/// which computes all the positions again. The indicator and the scrolling started by the selection or by the buttons
/// use [M3Motion#EXPRESSIVE_DEFAULT_SPATIAL] with [M3Motion#MEDIUM3]. The mouse wheel uses a [MomentumTransition] that
/// lasts [M3Motion#LONG2], with [Motion#EASE].
public class MFXTabBarSkin extends MFXSkinBase<MFXTabBar> {

    //================================================================================
    // Properties
    //================================================================================

    private static final MotionPreset MOTION = MotionPreset.of(M3Motion.EXPRESSIVE_DEFAULT_SPATIAL.curve(), M3Motion.MEDIUM3);

    private final Group content;
    private final Region indicator;
    private final MFXIconButton leftButton;
    private final MFXIconButton rightButton;
    private final Rectangle viewportClip = new Rectangle();
    private double viewportWidth;

    private final DoubleProperty indicatorX = new SimpleDoubleProperty();
    private final DoubleProperty indicatorWidth = new SimpleDoubleProperty();
    private double targetIndicatorX = Double.NaN;
    private double targetIndicatorWidth;
    private Animation indicatorAnimation;

    private final DoubleProperty scrollOffset = new SimpleDoubleProperty();
    private double targetScrollOffset;
    private double maxScrollOffset;
    private boolean selectionChanged = true;
    private Animation barAnimation;
    private final Set<Animation> scrollAnimations = new LinkedHashSet<>();

    //================================================================================
    // Constructors
    //================================================================================

    public MFXTabBarSkin(MFXTabBar bar) {
        super(bar);

        indicator = new Region();
        indicator.getStyleClass().add("indicator");
        content = new Group();
        content.setAutoSizeChildren(false);

        leftButton = new MFXIconButton().setIcon("fas-chevron-left");
        leftButton.setSize(SizeVariant.XS);
        leftButton.getStyleClass().addAll("scroll-button", "left");
        leftButton.setFocusTraversable(false);
        leftButton.setVisible(false);
        rightButton = new MFXIconButton().setIcon("fas-chevron-right");
        rightButton.setSize(SizeVariant.XS);
        rightButton.getStyleClass().addAll("scroll-button", "right");
        rightButton.setFocusTraversable(false);
        rightButton.setVisible(false);

        getChildren().setAll(content, leftButton, rightButton);
    }

    //================================================================================
    // Methods
    //================================================================================

    /// Sets the group's children: the tabs, in the order of [MFXTabBar#getTabs()], followed by the indicator, so that
    /// it's drawn above them.
    protected void updateChildren() {
        content.getChildren().setAll(getSkinnable().getTabs());
        content.getChildren().add(indicator);
    }

    /// @return the width of the given tab in a scrollable bar: its pref width, never less than its min width
    protected double tabWidth(MFXTab tab) {
        return snapSizeX(Math.max(tab.minWidth(-1), tab.prefWidth(-1)));
    }

    /// Animates the scroll offset to the given value. Stops the mouse wheel animations and any previous scroll
    /// animation, and saves the target: while the animation runs, the scroll buttons start from there instead of the
    /// current offset.
    protected void animateScrollOffset(double target) {
        stopScrollAnimations();
        if (Animations.isPlaying(barAnimation))
            barAnimation.stop();
        targetScrollOffset = target;
        barAnimation = TimelineBuilder.build()
            .add(KeyFrames.of(MOTION.millis(), scrollOffset, target, MOTION.curve()))
            .getAnimation();
        barAnimation.play();
    }

    private void stopScrollAnimations() {
        scrollAnimations.forEach(Animation::stop);
        scrollAnimations.clear();
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    public void install() {
        MFXTabBar bar = getSkinnable();
        listen(
            observe(this::updateChildren, bar.getTabs()).executeNow(),
            observe(() -> {
                selectionChanged = true;
                bar.requestLayout();
            }, bar.selectedTabProperty()),
            observe(bar::requestLayout, indicatorX, indicatorWidth, scrollOffset, bar.scrollableProperty(), bar.indicatorFitsContentProperty())
        );
        onInput(
            intercept(bar, ScrollEvent.SCROLL).handle(e -> {
                double delta = (e.getDeltaX() != 0.0) ? e.getDeltaX() : e.getDeltaY();
                double currentScrollOffset = clamp(scrollOffset.get(), 0.0, maxScrollOffset);
                boolean canScroll = (delta > 0.0 && currentScrollOffset > 0.0) || (delta < 0.0 && currentScrollOffset < maxScrollOffset);
                if (!canScroll) return;

                if (Animations.isPlaying(barAnimation))
                    barAnimation.stop();
                scrollOffset.set(currentScrollOffset);
                MomentumTransition wheelAnimation = MomentumTransition.fromTime(-delta, M3Motion.LONG2.toMillis());
                wheelAnimation.setOnUpdate(step -> scrollOffset.set(clamp(scrollOffset.get() + step, 0.0, maxScrollOffset)));
                wheelAnimation.setInterpolatorFluent(Motion.EASE);
                wheelAnimation.setOnFinished(_ -> scrollAnimations.remove(wheelAnimation));
                scrollAnimations.add(wheelAnimation);
                wheelAnimation.play();
                e.consume();
            }),
            intercept(leftButton, ActionEvent.ACTION).handle(_ -> {
                List<MFXTab> tabs = bar.getTabs();
                double base = Animations.isPlaying(barAnimation) ? targetScrollOffset : clamp(scrollOffset.get(), 0.0, maxScrollOffset);
                double target = base - viewportWidth;
                for (int i = tabs.size() - 1; i >= 0; i--) {
                    MFXTab tab = tabs.get(i);
                    if (tab.getLayoutX() < base) {
                        double tabRight = tab.getLayoutX() + tab.getWidth();
                        if (tabRight < base + viewportWidth) target = tabRight - viewportWidth;
                        break;
                    }
                }
                animateScrollOffset(clamp(target, 0.0, maxScrollOffset));
            }),
            intercept(rightButton, ActionEvent.ACTION).handle(_ -> {
                double base = Animations.isPlaying(barAnimation) ? targetScrollOffset : clamp(scrollOffset.get(), 0.0, maxScrollOffset);
                double target = base + viewportWidth;
                for (MFXTab tab : bar.getTabs()) {
                    if (tab.getLayoutX() + tab.getWidth() > base + viewportWidth) {
                        if (tab.getLayoutX() > base) target = tab.getLayoutX();
                        break;
                    }
                }
                animateScrollOffset(clamp(target, 0.0, maxScrollOffset));
            })
        );
    }

    @Override
    protected double computeMinWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        if (getSkinnable().isScrollable()) return leftInset + rightInset;
        return getSkinnable().prefWidth(height);
    }

    @Override
    protected double computePrefWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        MFXTabBar bar = getSkinnable();
        List<MFXTab> tabs = bar.getTabs();
        if (!bar.isScrollable()) {
            double widestTab = 0.0;
            for (MFXTab tab : tabs) widestTab = Math.max(widestTab, tabWidth(tab));
            return leftInset + widestTab * tabs.size() + rightInset;
        }
        double tabsWidth = 0.0;
        for (MFXTab tab : tabs) tabsWidth += tabWidth(tab);
        return leftInset + tabsWidth + rightInset;
    }

    /// Returns the pref height. The default implementation of [SkinBase] derives the min height from the children's
    /// current positions, which depend on the bar's own height because the indicator sits at its bottom. With any
    /// inset, the bar would then grow at every layout.
    @Override
    protected double computeMinHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        return getSkinnable().prefHeight(width);
    }

    @Override
    protected double computePrefHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        double tallestTab = 0.0;
        for (MFXTab tab : getSkinnable().getTabs()) {
            tallestTab = Math.max(tallestTab, snapSizeY(Math.max(tab.minHeight(-1), tab.prefHeight(-1))));
        }
        return topInset + tallestTab + bottomInset;
    }

    @Override
    protected double computeMaxHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        return getSkinnable().prefHeight(width);
    }

    @Override
    protected void layoutChildren(double x, double y, double w, double h) {
        MFXTabBar bar = getSkinnable();
        List<MFXTab> tabs = bar.getTabs();
        MFXTab selectedTab = bar.selectedTabProperty().getValue();
        if (selectedTab == null) {
            indicator.setVisible(false);
            leftButton.setVisible(false);
            rightButton.setVisible(false);
            targetIndicatorX = Double.NaN;
            return;
        }
        indicator.setVisible(true);

        // 1. Tabs
        boolean scrollable = bar.isScrollable();
        double tabLeft = 0.0;
        for (int i = 0; i < tabs.size(); i++) {
            MFXTab tab = tabs.get(i);
            double tabWidth = scrollable ? tabWidth(tab) : snapPositionX(w * (i + 1) / tabs.size()) - tabLeft;
            tab.resizeRelocate(tabLeft, 0.0, tabWidth, h);
            tabLeft += tabWidth;
        }

        // 2. Viewport and scroll
        boolean overflowing = scrollable && tabLeft > w;
        double buttonWidth = overflowing ? snapSizeX(Math.max(leftButton.minWidth(-1), leftButton.prefWidth(-1))) : 0.0;
        double viewportX = x + buttonWidth;
        viewportWidth = w - buttonWidth * 2.0;
        maxScrollOffset = Math.max(0.0, tabLeft - viewportWidth);
        if (selectionChanged) {
            double centeredScrollOffset = clamp(selectedTab.getLayoutX() - (viewportWidth - selectedTab.getWidth()) / 2.0, 0.0, maxScrollOffset);
            if (centeredScrollOffset != scrollOffset.get()) animateScrollOffset(centeredScrollOffset);
        }
        double clampedScrollOffset = clamp(scrollOffset.get(), 0.0, maxScrollOffset);
        content.setLayoutX(snapPositionX(viewportX - clampedScrollOffset));
        content.setLayoutY(y);

        // 3. Scroll buttons
        leftButton.setVisible(overflowing);
        rightButton.setVisible(overflowing);
        if (overflowing) {
            double buttonHeight = snapSizeY(Math.max(leftButton.minHeight(-1), leftButton.prefHeight(-1)));
            double buttonY = snapPositionY(y + (h - buttonHeight) / 2.0);
            leftButton.resizeRelocate(x, buttonY, buttonWidth, buttonHeight);
            rightButton.resizeRelocate(snapPositionX(x + w - buttonWidth), buttonY, buttonWidth, buttonHeight);
            leftButton.setDisable(clampedScrollOffset <= 0.0);
            rightButton.setDisable(clampedScrollOffset >= maxScrollOffset);
        }

        // 4. Indicator
        double tabContentWidth = Math.min(selectedTab.prefWidth(-1), selectedTab.getWidth())
                                 - selectedTab.snappedLeftInset() - selectedTab.snappedRightInset();
        double finalIndicatorWidth = bar.isIndicatorFitsContent()
            ? snapSizeX(Math.max(indicator.minWidth(-1), tabContentWidth))
            : selectedTab.getWidth();
        double finalIndicatorX = snapPositionX(selectedTab.getLayoutX() + (selectedTab.getWidth() - finalIndicatorWidth) / 2.0);
        if (finalIndicatorX != targetIndicatorX || finalIndicatorWidth != targetIndicatorWidth) {
            if (Animations.isPlaying(indicatorAnimation))
                indicatorAnimation.stop();
            if (selectionChanged && !Double.isNaN(targetIndicatorX)) {
                indicatorAnimation = TimelineBuilder.build()
                    .add(KeyFrames.of(MOTION.millis(), indicatorX, finalIndicatorX, MOTION.curve()))
                    .add(KeyFrames.of(MOTION.millis(), indicatorWidth, finalIndicatorWidth, MOTION.curve()))
                    .getAnimation();
                indicatorAnimation.play();
            } else {
                indicatorX.set(finalIndicatorX);
                indicatorWidth.set(finalIndicatorWidth);
            }
        }
        targetIndicatorX = finalIndicatorX;
        targetIndicatorWidth = finalIndicatorWidth;
        selectionChanged = false;
        double indicatorHeight = snapSizeY(indicator.prefHeight(-1));
        indicator.resizeRelocate(indicatorX.get(), bar.getHeight() - y - indicatorHeight, indicatorWidth.get(), indicatorHeight);

        // 5. Clip
        if (scrollable) {
            viewportClip.setX(viewportX - content.getLayoutX());
            viewportClip.setY(-y);
            viewportClip.setWidth(viewportWidth);
            viewportClip.setHeight(bar.getHeight());
            if (content.getClip() != viewportClip) content.setClip(viewportClip);
        } else if (content.getClip() == viewportClip) {
            content.setClip(null);
        }
    }

    @Override
    public void dispose() {
        if (Animations.isPlaying(indicatorAnimation))
            indicatorAnimation.stop();
        if (Animations.isPlaying(barAnimation))
            barAnimation.stop();
        stopScrollAnimations();
        content.getChildren().clear();
        getChildren().clear();
        super.dispose();
    }

    //================================================================================
    // Inner Classes
    //================================================================================

    /// Default skin implementation for [MFXTabs][MFXTab]. Extends [MFXButtonSkin].
    ///
    /// Sets the ':top' pseudo-class on the tab when its content display is [ContentDisplay#TOP], so that the theme can
    /// give stacked tabs their own height and gap between icon and text. The pref size is the label's pref size plus
    /// the insets, because the computation of [MFXButtonSkin] always puts the icon beside the text, which is wrong for
    /// stacked tabs.
    ///
    /// The badge, built by [MFXBadge#buildNode()], is the last child. It sits on the icon, at the offsets of
    /// [MFXBadge], when the icon is above the text or alone, and when it is small. Otherwise it follows the text at
    /// [MFXBadge#TEXT_GAP], centered on it, it counts in the pref width, and the text and the badge are centered
    /// together. In that case the ':trailing' pseudo-class is active on the badge.
    public static class MFXTabSkin extends MFXButtonSkin {
        private Label badge;
        private boolean trailingBadge;

        public MFXTabSkin(MFXTab tab) {
            super(tab);
        }

        /// Builds, updates or removes the badge node according to the tab's badge, and decides where it goes, see the
        /// class docs. A `null` badge, or one with a `null` text, removes the node.
        protected void handleBadge() {
            MFXTab tab = (MFXTab) getControl();
            MFXBadge value = tab.getBadge();
            if (value == null || value.text() == null) {
                if (badge != null) {
                    getChildren().remove(badge);
                    badge = null;
                }
                trailingBadge = false;
                return;
            }
            if (badge == null) {
                badge = MFXBadge.buildNode();
                badge.setMouseTransparent(true);
                getChildren().add(badge);
            }
            boolean large = !value.text().isBlank();
            ContentDisplay cd = tab.getContentDisplay();
            boolean iconShown = tab.getGraphic() != null && cd != ContentDisplay.TEXT_ONLY;
            trailingBadge = !iconShown || (large && (cd == ContentDisplay.LEFT || cd == ContentDisplay.RIGHT));
            badge.setText(value.text());
            PseudoClasses.setOn(badge, "large", large);
            PseudoClasses.setOn(badge, "trailing", trailingBadge);
        }

        /// @return the space the badge takes after the text, its width plus [MFXBadge#TEXT_GAP], or 0 when there is no
        /// badge or it sits on the icon
        protected double trailingBadgeWidth() {
            if (badge == null || !trailingBadge) return 0.0;
            return MFXBadge.TEXT_GAP + snapSizeX(Math.max(badge.minWidth(-1), badge.prefWidth(-1)));
        }

        @Override
        public void install() {
            super.install();
            MFXTab tab = (MFXTab) getControl();
            listen(
                onInvalidated(tab.contentDisplayProperty())
                    .then(cd -> PseudoClasses.setOn(tab, "top", cd == ContentDisplay.TOP))
                    .executeNow(),
                observe(this::handleBadge, tab.badgeProperty(), tab.contentDisplayProperty(), tab.graphicProperty())
                    .executeNow()
            );
        }

        @Override
        protected double computePrefWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
            return leftInset + snapSizeX(label.prefWidth(-1)) + trailingBadgeWidth() + rightInset;
        }

        @Override
        protected double computePrefHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
            return topInset + snapSizeY(label.prefHeight(-1)) + bottomInset;
        }

        @Override
        protected void layoutChildren(double x, double y, double w, double h) {
            super.layoutChildren(x, y, w - trailingBadgeWidth(), h);
            if (badge != null) {
                badge.autosize();
                double badgeX;
                double badgeY;
                if (trailingBadge) {
                    badgeX = label.getLayoutX() + label.getWidth() + MFXBadge.TEXT_GAP;
                    badgeY = label.getLayoutY() + (label.getHeight() - badge.getHeight()) / 2.0;
                } else {
                    label.layout();
                    Node icon = getControl().getGraphic();
                    Bounds iconBounds = label.localToParent(icon.localToParent(icon.getLayoutBounds()));
                    boolean large = !badge.getText().isBlank();
                    double offsetX = large ? MFXBadge.LARGE_OFFSET_X : MFXBadge.SMALL_OFFSET;
                    double offsetY = large ? MFXBadge.LARGE_OFFSET_Y : MFXBadge.SMALL_OFFSET;
                    badgeX = Math.min(iconBounds.getMaxX() - offsetX, getControl().getWidth() - badge.getWidth());
                    badgeY = Math.max(iconBounds.getMinY() + offsetY - badge.getHeight(), 0.0);
                }
                badge.relocate(snapPositionX(badgeX), snapPositionY(badgeY));
            }
        }
    }
}
