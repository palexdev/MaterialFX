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

import io.github.palexdev.mfxcomponents.controls.MFXSurface;
import io.github.palexdev.mfxcomponents.controls.MFXTextField;
import io.github.palexdev.mfxcomponents.variants.TextFieldVariants;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;
import io.github.palexdev.mfxcore.utils.fx.TextMeasurementCache;
import io.github.palexdev.mfxcore.utils.fx.TextUtils;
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
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

import static io.github.palexdev.mfxcore.input.WhenEvent.intercept;
import static io.github.palexdev.mfxcore.observables.When.observe;
import static io.github.palexdev.mfxcore.utils.CollectionUtils.list;
import static io.github.palexdev.mfxcore.utils.NumberUtils.lerp;
import static javafx.beans.binding.Bindings.createObjectBinding;

/// Default skin implementation for [MFXTextFields][MFXTextField]. Extends [MFXSkinBase].
///
/// Besides the inner field ([MFXTextField#delegate()]) and the optional icons, the skin adds four nodes:
/// - the `outline`, a [Region] with the '.outline' style class, drawn around the container by the outlined variant
/// - a [MFXSurface] to show the various interaction states with the component
/// - the floating label, a [Text] with the '.floating-text' style class
/// - the supporting text, a [Label] with the '.supporting-text' style class, below the container
///
/// #### Layout
///
/// The component is made of the container plus the supporting text below it. The container height is the sum of the
/// insets, the floating label height and the inner field height, but never less than the component's min height, see
/// [#containerHeight()]. The icons are centered vertically in the container, and the inner field takes the space
/// between them.
///
/// In the filled variant, the floating label and the inner field are stacked and centered as a block. In the outlined
/// variant, the inner field is centered and the floating label rests on the top border, which is cut by a notch so that
/// it doesn't cross the label, see [#NOTCH_PADDING]. In both variants, the resting label is centered in the container,
/// at the start of the text.
///
/// #### Floating label animation
///
/// The label moves between the resting and the floating state through a value that goes from 0.0 (resting) to 1.0
/// (floating). The layout interpolates the label's position and font size with it, from the inner field's font size to
/// [MFXTextField#floatingTextSizeProperty()], so the animation runs only that value and requests a layout on every
/// change. The label floats when it isn't empty and the field is focused, has text, or has a placeholder. The first
/// state is applied without animation, before the first layout.
public class MFXTextFieldSkin extends MFXSkinBase<MFXTextField> {

    //================================================================================
    // Properties
    //================================================================================

    /// The space left between the floating label and the ends of the notch in the outline.
    public static final double NOTCH_PADDING = 4.0;

    private final Text floatingText;
    private final Rectangle floatingTextClip;
    private final Label supportingText;
    private final Region outline;
    private final MFXSurface surface;

    private final DoubleProperty labelFloat = new SimpleDoubleProperty(0.0);
    private Animation animation;
    private boolean laidOut = false;
    private double floatTarget = -1.0;

    private final TextMeasurementCache floatingTMC;

    //================================================================================
    // Constructors
    //================================================================================

    public MFXTextFieldSkin(MFXTextField textField) {
        super(textField);

        floatingText = new Text();
        floatingText.textProperty().bind(textField.floatingTextProperty());
        floatingText.setMouseTransparent(true);
        floatingText.setTextOrigin(VPos.TOP);
        floatingText.getStyleClass().add("floating-text");

        floatingTextClip = new Rectangle();
        floatingText.setClip(floatingTextClip);

        supportingText = new Label();
        supportingText.textProperty().bind(textField.supportingTextProperty());
        supportingText.getStyleClass().add("supporting-text");

        outline = new Region();
        outline.setMouseTransparent(true);
        outline.getStyleClass().add("outline");

        surface = new MFXSurface(textField);

        TextField delegate = textField.delegate();
        floatingTMC = new TextMeasurementCache(
            floatingText.textProperty(), createObjectBinding(
            () -> new Font(delegate.getFont().getName(), textField.getFloatingTextSize()),
            delegate.fontProperty(), textField.floatingTextSizeProperty()));
        floatingTMC.setXSnappingFunction(textField::snapSizeX);
        floatingTMC.setYSnappingFunction(textField::snapSizeY);

        updateChildren();
    }

    //================================================================================
    // Methods
    //================================================================================

    /// Updates the children list, adding the icons only when they are not `null`.
    protected void updateChildren() {
        MFXTextField textField = getSkinnable();
        List<Node> children = list(outline, surface, floatingText, supportingText, textField.delegate());
        if (textField.getLeadingIcon() != null) children.add(textField.getLeadingIcon());
        if (textField.getTrailingIcon() != null) children.add(textField.getTrailingIcon());
        getChildren().setAll(children);
    }

    private void updateLabelFloat() {
        MFXTextField textField = getSkinnable();
        boolean floating = !textField.getFloatingText().isEmpty() &&
                           (textField.isFocusWithin() || !textField.getText().isEmpty() || !textField.getPlaceholderText().isEmpty());
        double target = floating ? 1.0 : 0.0;
        if (target == floatTarget) return;
        floatTarget = target;
        if (!laidOut) {
            labelFloat.set(target);
            return;
        }
        animateFloat(target);
    }

    private void animateFloat(double target) {
        if (Animations.isPlaying(animation))
            animation.stop();
        MotionPreset motion = M3Motion.STANDARD_FAST_SPATIAL;
        animation = TimelineBuilder.build()
            .add(KeyFrames.of(motion.millis(), labelFloat, target, motion.curve()))
            .getAnimation();
        animation.play();
    }

    /// Computes the container height: the insets, plus the floating label height at the floating size, plus the inner
    /// field's pref height. The result is never less than the component's min height, so that it can be set from CSS.
    protected double containerHeight() {
        TextField delegate = getSkinnable().delegate();
        double measuredHeight = snappedTopInset() +
                                floatingTMC.getSnappedHeight() + snapSizeY(delegate.prefHeight(-1)) +
                                snappedBottomInset();
        return Math.max(measuredHeight, snapSizeY(getSkinnable().getMinHeight()));
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    public void install() {
        MFXTextField textField = getSkinnable();
        listen(
            observe(this::updateChildren, textField.leadingIconProperty(), textField.trailingIconProperty()),
            observe(this::updateLabelFloat, textField.focusWithinProperty(), textField.textProperty(), textField.floatingTextProperty(), textField.placeholderTextProperty()).executeNow(),
            observe(textField::requestLayout, labelFloat, textField.floatingTextSizeProperty(),
                textField.delegate().fontProperty(), textField.supportingTextProperty(), textField.getAppliedVariants())
        );
        onInput(
            intercept(textField, MouseEvent.MOUSE_PRESSED).handle(_ -> {
                textField.delegate().requestFocus();
                textField.delegate().positionCaret(Integer.MAX_VALUE);
            })
        );
    }

    @Override
    protected double computeMinWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        MFXTextField textField = getSkinnable();
        Node lIcon = textField.getLeadingIcon();
        Node tIcon = textField.getTrailingIcon();
        double lIconW = lIcon != null ? snapSizeX(lIcon.prefWidth(-1)) + textField.getIconGap() : 0.0;
        double tIconW = tIcon != null ? snapSizeX(tIcon.prefWidth(-1)) + textField.getIconGap() : 0.0;
        return leftInset + lIconW + tIconW + rightInset;
    }

    @Override
    protected double computePrefWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        MFXTextField textField = getSkinnable();
        TextField delegate = textField.delegate();
        Node lIcon = textField.getLeadingIcon();
        Node tIcon = textField.getTrailingIcon();
        double lIconW = lIcon != null ? snapSizeX(lIcon.prefWidth(-1)) + textField.getIconGap() : 0.0;
        double tIconW = tIcon != null ? snapSizeX(tIcon.prefWidth(-1)) + textField.getIconGap() : 0.0;
        double restingLabelW = snapSizeX(TextUtils.computeTextWidth(delegate.getFont(), textField.getFloatingText()));
        double textW = Math.max(snapSizeX(delegate.prefWidth(-1)), restingLabelW);
        return leftInset + lIconW + textW + tIconW + rightInset;
    }

    @Override
    protected double computeMaxWidth(double height, double topInset, double rightInset, double bottomInset, double leftInset) {
        return Double.MAX_VALUE;
    }

    @Override
    protected double computeMinHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        return getSkinnable().prefHeight(width);
    }

    @Override
    protected double computePrefHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        MFXTextField textField = getSkinnable();
        double supportingHeight = textField.getSupportingText().isEmpty()
            ? 0.0
            : snapSizeY(supportingText.prefHeight(width - leftInset - rightInset));
        return containerHeight() + supportingHeight;
    }

    @Override
    protected double computeMaxHeight(double width, double topInset, double rightInset, double bottomInset, double leftInset) {
        return getSkinnable().prefHeight(width);
    }

    @Override
    protected void layoutChildren(double x, double y, double w, double h) {
        MFXTextField textField = getSkinnable();
        TextField delegate = textField.delegate();
        boolean filled = textField.getAppliedVariant(TextFieldVariants.class) == TextFieldVariants.FILLED;
        double containerHeight = containerHeight();
        double containerInnerHeight = containerHeight - snappedTopInset() - snappedBottomInset();

        // Icons
        double iconGap = textField.getIconGap();
        Node lIcon = textField.getLeadingIcon();
        if (lIcon != null) layoutInArea(lIcon, x, y, w, containerInnerHeight, 0, HPos.LEFT, VPos.CENTER);
        Node tIcon = textField.getTrailingIcon();
        if (tIcon != null) layoutInArea(tIcon, x, y, w, containerInnerHeight, 0, HPos.RIGHT, VPos.CENTER);

        // Text
        // 1. Update font and get height
        Font font = delegate.getFont();
        double fontSize = lerp(font.getSize(), textField.getFloatingTextSize(), labelFloat.get());
        floatingText.setFont(new Font(font.getName(), fontSize));
        double floatingTextHeight = floatingText.getLayoutBounds().getHeight();
        // 2. Layout input field
        double contentStart = lIcon != null ? x + lIcon.getLayoutBounds().getWidth() + iconGap : x;
        double contentEnd = (tIcon != null ? w - tIcon.getLayoutBounds().getWidth() - iconGap : w) + x;
        double contentWidth = contentEnd - contentStart;
        double inputTextHeight = snapSizeY(delegate.prefHeight(-1));
        double filledContentY = (containerHeight - floatingTMC.getSnappedHeight() - inputTextHeight) / 2.0;
        if (filled) {
            delegate.resizeRelocate(contentStart, filledContentY + floatingTMC.getSnappedHeight(), contentWidth, inputTextHeight);
        } else {
            delegate.resizeRelocate(contentStart, (containerHeight - inputTextHeight) / 2.0, contentWidth, inputTextHeight);
        }
        // 3. Layout floating text
        double restX = contentStart;
        double restY = (containerHeight - floatingTextHeight) / 2.0;
        double floatX, floatY;
        if (filled) {
            floatX = contentStart;
            floatY = filledContentY;
        } else {
            floatX = x;
            floatY = -floatingTextHeight / 2.0;
        }
        floatingText.relocate(lerp(restX, floatX, labelFloat.get()), lerp(restY, floatY, labelFloat.get()));
        // 4. Clip
        double maxFloatW = contentEnd - floatingText.getLayoutX();
        floatingTextClip.setWidth(Math.max(0, maxFloatW));
        floatingTextClip.setHeight(floatingTextHeight);

        // Misc
        double totalW = textField.getWidth();
        outline.resizeRelocate(0, 0, totalW, containerHeight);
        surface.resizeRelocate(0, 0, totalW, containerHeight);
        supportingText.setVisible(!textField.getSupportingText().isEmpty());
        supportingText.resizeRelocate(x, containerHeight, w, supportingText.prefHeight(w));

        // Outline notch
        double labelFloatValue = labelFloat.get();
        if (!filled && labelFloatValue > 0.0 && !textField.getFloatingText().isEmpty()) {
            double visibleLabelW = Math.min(floatingText.getLayoutBounds().getWidth(), floatingTextClip.getWidth());
            double notchW = visibleLabelW * labelFloatValue + NOTCH_PADDING * 2.0;
            double notchH = floatingTextHeight * labelFloatValue;
            Rectangle fullArea = new Rectangle(totalW, containerHeight);
            Rectangle notch = new Rectangle(x - NOTCH_PADDING, -notchH / 2.0, notchW, notchH);
            outline.setClip(Shape.subtract(fullArea, notch));
        } else {
            outline.setClip(null);
        }

        laidOut = true;
    }

    @Override
    public void dispose() {
        if (Animations.isPlaying(animation))
            animation.stop();
        getChildren().clear();
        super.dispose();
    }
}
