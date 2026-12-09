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
import java.util.Objects;

import io.github.palexdev.mfxcomponents.controls.MFXSearchBar;
import io.github.palexdev.mfxcomponents.controls.MFXSurface;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;
import io.github.palexdev.mfxcore.popups.MFXPopover;
import io.github.palexdev.mfxcore.utils.fx.AnchorHandlers.Direction;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.stage.Window;

import static io.github.palexdev.mfxcore.base.beans.Position.position;
import static io.github.palexdev.mfxcore.input.WhenEvent.intercept;
import static io.github.palexdev.mfxcore.observables.When.observe;
import static io.github.palexdev.mfxcore.utils.CollectionUtils.list;
import static io.github.palexdev.mfxcore.utils.fx.AnchorHandlers.Placement.placement;

/// Default skin implementation for [MFXSearchBars][MFXSearchBar]. Extends [MFXSkinBase].
///
/// The children are, in this order: a [MFXSurface] to show the various interaction states with the component, the
/// leading icon, the inner field ([MFXSearchBar#delegate()]) and the trailing icon. The order matters for CSS: when
/// present, the trailing icon is always the `:last-child`, and the leading icon never is.
///
/// The icons are centered vertically at the two ends, and the inner field takes the space between them. The height
/// is the insets plus the inner field's pref height, but never less than the component's min height, so that it can
/// be set from CSS. Pressing anywhere on the component focuses the inner field and moves the caret to the end of the
/// text.
///
/// #### Popup
///
/// When [MFXSearchBar#popupContentProperty()] is set, the skin creates an [MFXPopover] on first need and shows the
/// content in it, 2px under the bar. The popup's root is resized to the bar's width, and its max height is set to
/// half the window's height. Since the bar is the popup's styleable parent, it can be styled from CSS with
/// `.mfx-search-bar .mfx-popover`. See [#updatePopup()] for when it shows and hides.
///
/// #### Keyboard
///
/// While a popup is open, JavaFX sends every key event of the owner window to the popup's scene first, and to the
/// owner only if nobody consumes it there. If the popup's scene has a focus owner, the arrows and Tab also trigger the
/// popup's focus traversal, which consumes them. For this reason the content is expected not to be focus traversable:
/// the popup's scene then has no focus owner, and every key comes back to the bar. Escape hides the popup and is
/// consumed, so that it doesn't reach the bar too.
///
/// Enter shows the popup again after Escape or a click outside hid it. When the text differs from the query, the
/// search triggered by Enter changes the query, which already updates the popup. So the skin calls [#updatePopup()]
/// itself only when the two are equal, and the search would change nothing.
public class MFXSearchBarSkin extends MFXSkinBase<MFXSearchBar> {

    //================================================================================
    // Properties
    //================================================================================

    private final MFXSurface surface;
    private MFXPopover popup;

    //================================================================================
    // Constructors
    //================================================================================

    public MFXSearchBarSkin(MFXSearchBar bar) {
        super(bar);
        surface = new MFXSurface(bar);
        updateChildren();
    }

    //================================================================================
    // Methods
    //================================================================================

    /// Updates the children list in the order described by the class docs, adding the icons only when they are not
    /// `null`.
    protected void updateChildren() {
        MFXSearchBar bar = getSkinnable();
        List<Node> children = list(surface);
        if (bar.getLeadingIcon() != null) children.add(bar.getLeadingIcon());
        children.add(bar.delegate());
        if (bar.getTrailingIcon() != null) children.add(bar.getTrailingIcon());
        getChildren().setAll(children);
    }

    /// Hides the popup when there is no content. Otherwise, creates the popup if needed, updates its content and sizes,
    /// and then shows it if the bar's window is showing, the bar is focused and the query is not empty, or hides it if
    /// any of these is false.
    ///
    /// It runs when the content, the focus, the query or the bar's width change, and on Enter while the popup is hidden
    /// (see the class docs). So, after Escape or a click outside hides the popup, it stays hidden until Enter or the next
    /// one of these changes.
    protected void updatePopup() {
        MFXSearchBar bar = getSkinnable();
        Node content = bar.getPopupContent();
        if (content == null) {
            if (popup != null) {
                popup.hide();
                popup.setContent(null);
            }
            return;
        }

        if (popup == null) {
            popup = new MFXPopover().configure(c -> c
                .offset(position(0, 2.0))
                .styleableParent(bar)
                .autoHide(true)
                .hideOnEscape(false)
            );
        }
        popup.setContent(content);

        Window window = bar.getScene() != null ? bar.getScene().getWindow() : null;
        Region root = (Region) popup.getRoot();
        double width = bar.getWidth();
        root.setMinWidth(width);
        root.setPrefWidth(width);
        root.setMaxWidth(width);
        if (window != null) root.setMaxHeight(window.getHeight() / 2.0);

        boolean show = window != null && window.isShowing() &&
                       bar.isFocusWithin() &&
                       bar.getQuery() != null && !bar.getQuery().isEmpty();
        if (show && !popup.isShowing()) {
            popup.show(bar, placement(Pos.BOTTOM_LEFT, Direction.AFTER, Direction.AFTER));
        } else if (!show && popup.isShowing()) {
            popup.hide();
        }
    }

    /// Computes the bar's height: the insets plus the inner field's pref height, but never less than the component's
    /// min height.
    protected double containerHeight() {
        MFXSearchBar bar = getSkinnable();
        double measuredHeight = snappedTopInset() + snapSizeY(bar.delegate().prefHeight(-1)) + snappedBottomInset();
        return Math.max(measuredHeight, snapSizeY(bar.getMinHeight()));
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    public void install() {
        MFXSearchBar bar = getSkinnable();
        listen(
            observe(this::updateChildren, bar.leadingIconProperty(), bar.trailingIconProperty()),
            observe(this::updatePopup, bar.popupContentProperty(), bar.focusWithinProperty(), bar.queryProperty(), bar.widthProperty())
        );
        onInput(
            intercept(bar, MouseEvent.MOUSE_PRESSED).handle(_ -> {
                bar.delegate().requestFocus();
                bar.delegate().positionCaret(Integer.MAX_VALUE);
            }),
            intercept(bar, KeyEvent.KEY_PRESSED)
                .condition(_ -> popup != null && popup.isShowing())
                .handle(e -> {
                    if (e.getCode() == KeyCode.ESCAPE) {
                        popup.hide();
                        e.consume();
                    }
                })
                .asFilter(),
            intercept(bar, KeyEvent.KEY_PRESSED)
                .condition(e -> e.getCode() == KeyCode.ENTER &&
                                popup != null && !popup.isShowing() &&
                                Objects.equals(bar.getText(), bar.getQuery())
                ).handle(_ -> updatePopup())
        );
    }

    @Override
    protected double computeMinWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        MFXSearchBar bar = getSkinnable();
        Node lIcon = bar.getLeadingIcon();
        Node tIcon = bar.getTrailingIcon();
        double lIconW = lIcon != null ? snapSizeX(lIcon.prefWidth(-1)) + bar.getIconGap() : 0.0;
        double tIconW = tIcon != null ? snapSizeX(tIcon.prefWidth(-1)) + bar.getIconGap() : 0.0;
        return leftInset + lIconW + tIconW + rightInset;
    }

    @Override
    protected double computePrefWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        MFXSearchBar bar = getSkinnable();
        Node lIcon = bar.getLeadingIcon();
        Node tIcon = bar.getTrailingIcon();
        double lIconW = lIcon != null ? snapSizeX(lIcon.prefWidth(-1)) + bar.getIconGap() : 0.0;
        double tIconW = tIcon != null ? snapSizeX(tIcon.prefWidth(-1)) + bar.getIconGap() : 0.0;
        return leftInset + lIconW + snapSizeX(bar.delegate().prefWidth(-1)) + tIconW + rightInset;
    }

    @Override
    protected double computeMaxWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        return Double.MAX_VALUE;
    }

    @Override
    protected double computeMinHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        return containerHeight();
    }

    @Override
    protected double computePrefHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        return containerHeight();
    }

    @Override
    protected double computeMaxHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        return containerHeight();
    }

    @Override
    protected void layoutChildren(double x, double y, double w, double h) {
        MFXSearchBar bar = getSkinnable();
        TextField delegate = bar.delegate();
        double iconGap = bar.getIconGap();

        Node lIcon = bar.getLeadingIcon();
        if (lIcon != null) layoutInArea(lIcon, x, y, w, h, 0, HPos.LEFT, VPos.CENTER);
        Node tIcon = bar.getTrailingIcon();
        if (tIcon != null) layoutInArea(tIcon, x, y, w, h, 0, HPos.RIGHT, VPos.CENTER);

        double contentStart = lIcon != null ? x + lIcon.getLayoutBounds().getWidth() + iconGap : x;
        double contentEnd = (tIcon != null ? w - tIcon.getLayoutBounds().getWidth() - iconGap : w) + x;
        double inputHeight = snapSizeY(delegate.prefHeight(-1));
        delegate.resizeRelocate(contentStart, y + (h - inputHeight) / 2.0, contentEnd - contentStart, inputHeight);

        surface.resizeRelocate(0, 0, bar.getWidth(), bar.getHeight());
    }

    @Override
    public void dispose() {
        if (popup != null) {
            popup.hide();
            popup.setContent(null);
            popup = null;
        }
        getChildren().clear();
        super.dispose();
    }
}
