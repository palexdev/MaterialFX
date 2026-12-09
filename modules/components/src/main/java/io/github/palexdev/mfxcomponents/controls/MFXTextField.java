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

import java.util.List;
import java.util.function.Supplier;

import io.github.palexdev.mfxcomponents.skins.MFXTextFieldSkin;
import io.github.palexdev.mfxcomponents.variants.TextFieldVariants;
import io.github.palexdev.mfxcomponents.variants.api.Variant;
import io.github.palexdev.mfxcomponents.variants.api.VariantsHandler;
import io.github.palexdev.mfxcomponents.variants.api.WithVariants;
import io.github.palexdev.mfxcore.base.properties.NodeProperty;
import io.github.palexdev.mfxcore.base.properties.styleable.StyleableDoubleProperty;
import io.github.palexdev.mfxcore.builders.bindings.BooleanBindingBuilder;
import io.github.palexdev.mfxcore.controls.MFXBehavior;
import io.github.palexdev.mfxcore.controls.MFXControl;
import io.github.palexdev.mfxcore.controls.MFXSkinBase;
import io.github.palexdev.mfxcore.popups.MFXPopups;
import io.github.palexdev.mfxcore.popups.menu.MFXMenu;
import io.github.palexdev.mfxcore.utils.fx.PropUtils;
import io.github.palexdev.mfxresources.icon.MFXFontIcon;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.ObservableMap;
import javafx.css.CssMetaData;
import javafx.css.Styleable;
import javafx.css.StyleablePropertyFactory;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;

import static io.github.palexdev.mfxcore.controls.MFXStyleable.styleClasses;
import static io.github.palexdev.mfxcore.popups.menu.MFXMenuItem.menuItem;
import static io.github.palexdev.mfxcore.utils.fx.StyleUtils.cssMetaDataList;
import static java.util.Optional.ofNullable;

/// Implementation of Material Design's 'Text Fields'. Extends [MFXControl], uses [MFXTextFieldSkin] as its default skin
/// and has no behavior of its own. The default CSS style class is `.mfx-text-field`.
///
/// Rather than extending [TextField], the component wraps one, see [#delegate()]. The inner field handles editing,
/// selection and keyboard input, while the component adds what the specs describe around it: a floating label, the
/// leading and trailing icons, and the supporting text below the container. The most common properties of the inner
/// field are exposed directly ([#textProperty()], [#placeholderTextProperty()], [#editableProperty()]), everything else
/// is reachable through [#delegate()]. The inner field's style classes are replaced with `.input`, so that no default
/// JavaFX style applies to it.
///
/// The look is determined by [TextFieldVariants], set through [#setStyle(TextFieldVariants)]. The default variant is
/// applied by [#defaultVariants()] upon initialization.
///
/// #### Label and placeholder
///
/// The [#floatingTextProperty()] is the label. It rests inside the empty field and floats above the text when the
/// field is focused or filled. The placeholder ([#placeholderTextProperty()]) is shown whenever the field is empty,
/// focused or not, and a field with a placeholder keeps its label floating, so that the two never overlap.
///
/// #### Context menu
///
/// The default JavaFX context menu is replaced by an [MFXMenu] with Cut, Copy, Paste and Select All, see
/// [#buildContextMenu()]. The menu shows the shortcuts but doesn't install them, since the inner field already handles
/// them.
public class MFXTextField extends MFXControl implements WithVariants {

    //================================================================================
    // Properties
    //================================================================================

    private final TextField delegate;
    private final VariantsHandler<MFXTextField> variantsHandler = new VariantsHandler<>(this);

    private final StringProperty floatingText = new SimpleStringProperty("");
    private final StringProperty supportingText = new SimpleStringProperty("");

    private final NodeProperty leadingIcon = new NodeProperty();
    private final NodeProperty trailingIcon = new NodeProperty();

    //================================================================================
    // Constructors
    //================================================================================

    public MFXTextField() {
        this("");
    }

    public MFXTextField(String text) {
        this(text, "");
    }

    public MFXTextField(String text, String floatingText) {
        this(text, floatingText, "");
    }

    public MFXTextField(String text, String floatingText, String placeholderText) {
        delegate = buildDelegateField();
        delegate.setOnContextMenuRequested(Event::consume);
        delegate.getStyleClass().setAll("input");
        setText(text);
        setFloatingText(floatingText);
        setPlaceholderText(placeholderText);
        defaultVariants();
        setFocusTraversable(false);
        buildContextMenu().install(delegate);
    }

    //================================================================================
    // Config
    //================================================================================

    /// Sets the [TextFieldVariants] that determines the look of the text field.
    public MFXTextField setStyle(TextFieldVariants style) {
        variantsHandler.setVariant(style);
        return this;
    }

    /// Applies the default variants to the text field:
    /// - [TextFieldVariants#FILLED]
    @Override
    public MFXTextField defaultVariants() {
        variantsHandler.setVariants(TextFieldVariants.FILLED);
        return this;
    }

    //================================================================================
    // Methods
    //================================================================================

    /// Creates the inner [TextField], see [#delegate()]. Subclasses can override this to use a different field, for
    /// example a [PasswordField].
    ///
    /// Beware that this is called by the constructor, before the fields of any subclass are initialized.
    protected TextField buildDelegateField() {
        return new TextField();
    }

    /// Builds the context menu installed on the inner field. Cut is disabled when there is no selection or the field
    /// isn't editable, Copy when there is no selection, and Paste when the field isn't editable.
    ///
    /// Like [#buildDelegateField()], this is called by the constructor, before the fields of any subclass are initialized.
    protected MFXMenu buildContextMenu() {
        // TODO internationalization?
        var cut = menuItem("Cut").action(() -> delegate.cut())
            .config(it -> it.disableProperty().bind(BooleanBindingBuilder.build()
                .setMapper(() -> !delegate.isEditable() ||
                                 ofNullable(delegate.getSelectedText()).map(String::isEmpty).orElse(true))
                .addSources(delegate.editableProperty(), delegate.selectedTextProperty())
                .get()
            ));
        var copy = menuItem("Copy").action(() -> delegate.copy())
            .config(it -> it.disableProperty().bind(delegate.selectedTextProperty().isEmpty()));
        var paste = menuItem("Paste").action(() -> delegate.paste())
            .config(it -> it.disableProperty().bind(delegate.editableProperty().not()));
        var select = menuItem("Select All").action(() -> delegate.selectAll());
        return MFXPopups.menu(cfg -> cfg
            .triggerButton(MouseButton.SECONDARY)
            .anchorBasedPositioning(false)
            .enableKeyTrigger(false)
            .installShortcuts(false)
            .styleableParent(delegate)
        ).addItems(cut, copy, paste, select).get();
    }

    //================================================================================
    // Delegate Methods
    //================================================================================

    /// @return the inner [TextField] that handles editing, selection and keyboard input
    public TextField delegate() {
        return delegate;
    }

    public String getText() {
        return delegate.getText();
    }

    /// Delegate for [TextField#textProperty()].
    public StringProperty textProperty() {
        return delegate.textProperty();
    }

    public void setText(String value) {
        delegate.setText(value);
    }

    public String getPlaceholderText() {
        return delegate.getPromptText();
    }

    /// Delegate for [TextField#promptTextProperty()]. See the class docs for when the placeholder is shown.
    public StringProperty placeholderTextProperty() {
        return delegate.promptTextProperty();
    }

    public void setPlaceholderText(String value) {
        delegate.setPromptText(value);
    }

    public boolean isEditable() {
        return delegate.isEditable();
    }

    /// Delegate for [TextField#editableProperty()].
    public BooleanProperty editableProperty() {
        return delegate.editableProperty();
    }

    public void setEditable(boolean value) {
        delegate.setEditable(value);
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    public void requestFocus() {
        delegate.requestFocus();
    }

    @Override
    public Supplier<MFXSkinBase<? extends Node>> defaultSkinFactory() {
        return () -> new MFXTextFieldSkin(this);
    }

    @Override
    public Supplier<MFXBehavior<? extends Node>> defaultBehaviorFactory() {
        return () -> new MFXBehavior<Node>(this) {};
    }

    @Override
    public List<String> defaultStyleClasses() {
        return styleClasses("mfx-text-field");
    }

    @Override
    public ObservableMap<Class<?>, Variant> getAppliedVariants() {
        return variantsHandler.getAppliedVariantsUnmodifiable();
    }

    //================================================================================
    // Styleable Properties
    //================================================================================

    private final StyleableDoubleProperty floatingTextSize = PropUtils.doubleProperty()
        .bean(this)
        .name("floatingTextSize")
        .initialValue(12.0)
        .asStyleable(StyleableProperties.FLOATING_TEXT_SIZE, null);

    private final StyleableDoubleProperty iconGap = PropUtils.doubleProperty()
        .bean(this)
        .name("iconGap")
        .initialValue(12.0)
        .asStyleable(StyleableProperties.ICON_GAP, null);

    public double getFloatingTextSize() {
        return floatingTextSize.get();
    }

    /// Specifies the font size of the label while it floats. While it rests, the label uses the inner field's font size.
    ///
    /// Can be set from CSS via the property: '-mfx-floating-text-size'.
    public StyleableDoubleProperty floatingTextSizeProperty() {
        return floatingTextSize;
    }

    public void setFloatingTextSize(double floatingTextSize) {
        this.floatingTextSize.set(floatingTextSize);
    }

    public double getIconGap() {
        return iconGap.get();
    }

    /// Specifies the space between the icons and the text.
    ///
    /// Can be set from CSS via the property: '-mfx-icon-gap'.
    public StyleableDoubleProperty iconGapProperty() {
        return iconGap;
    }

    public void setIconGap(double iconGap) {
        this.iconGap.set(iconGap);
    }

    //================================================================================
    // CssMetaData
    //================================================================================

    private static class StyleableProperties {
        private static final StyleablePropertyFactory<MFXTextField> FACTORY = new StyleablePropertyFactory<>(MFXControl.getClassCssMetaData());
        private static final List<CssMetaData<? extends Styleable, ?>> cssMetaDataList;

        private static final CssMetaData<MFXTextField, Number> FLOATING_TEXT_SIZE =
            FACTORY.createSizeCssMetaData(
                "-mfx-floating-text-size",
                MFXTextField::floatingTextSizeProperty,
                12.0
            );

        private static final CssMetaData<MFXTextField, Number> ICON_GAP =
            FACTORY.createSizeCssMetaData(
                "-mfx-icon-gap",
                MFXTextField::iconGapProperty,
                12.0
            );

        static {
            cssMetaDataList = cssMetaDataList(MFXControl.getClassCssMetaData(), FLOATING_TEXT_SIZE, ICON_GAP);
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

    public String getFloatingText() {
        return floatingText.get();
    }

    /// Specifies the label of the text field, see the class docs.
    public StringProperty floatingTextProperty() {
        return floatingText;
    }

    public void setFloatingText(String floatingText) {
        this.floatingText.set(floatingText);
    }

    public String getSupportingText() {
        return supportingText.get();
    }

    /// Specifies the text shown below the container. Nothing is shown while it's empty.
    public StringProperty supportingTextProperty() {
        return supportingText;
    }

    public void setSupportingText(String supportingText) {
        this.supportingText.set(supportingText);
    }

    public Node getLeadingIcon() {
        return leadingIcon.get();
    }

    /// Specifies the node shown at the start of the container. Any node is accepted.
    public NodeProperty leadingIconProperty() {
        return leadingIcon;
    }

    public MFXTextField setLeadingIcon(Node leadingIcon) {
        this.leadingIcon.set(leadingIcon);
        return this;
    }

    /// Convenience method to set a [MFXFontIcon] with the given name as the leading icon.
    public MFXTextField setLeadingIcon(String iconName) {
        this.leadingIcon.set(new MFXFontIcon(iconName));
        return this;
    }

    public Node getTrailingIcon() {
        return trailingIcon.get();
    }

    /// Specifies the node shown at the end of the container. Any node is accepted.
    public NodeProperty trailingIconProperty() {
        return trailingIcon;
    }

    public MFXTextField setTrailingIcon(Node trailingIcon) {
        this.trailingIcon.set(trailingIcon);
        return this;
    }

    /// Convenience method to set a [MFXFontIcon] with the given name as the trailing icon.
    public MFXTextField setTrailingIcon(String iconName) {
        this.trailingIcon.set(new MFXFontIcon(iconName));
        return this;
    }
}
