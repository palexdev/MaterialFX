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

import java.util.ArrayList;
import java.util.List;

import io.github.palexdev.mfxcore.base.properties.styleable.StyleableStringProperty;
import io.github.palexdev.mfxcore.builders.bindings.BooleanBindingBuilder;
import io.github.palexdev.mfxcore.builders.bindings.StringBindingBuilder;
import io.github.palexdev.mfxcore.popups.MFXPopups;
import io.github.palexdev.mfxcore.popups.menu.MFXMenu;
import io.github.palexdev.mfxcore.utils.fx.PropUtils;
import io.github.palexdev.mfxcore.utils.fx.PseudoClasses;
import io.github.palexdev.mfxcore.utils.fx.StyleUtils;
import io.github.palexdev.mfxresources.icon.AnimationPresets;
import io.github.palexdev.mfxresources.icon.MFXIconWrapper;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.css.CssMetaData;
import javafx.css.Styleable;
import javafx.css.StyleablePropertyFactory;
import javafx.event.Event;
import javafx.scene.AccessibleAttribute;
import javafx.scene.Node;
import javafx.scene.control.IndexRange;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Skin;
import javafx.scene.control.skin.TextFieldSkin;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.text.Text;

import static io.github.palexdev.mfxcore.controls.MFXStyleable.extend;
import static io.github.palexdev.mfxcore.popups.menu.MFXMenuItem.menuItem;
import static java.util.Optional.ofNullable;

/// Text field for passwords and other secret content. Extends [MFXTextField] and adds the `.mfx-password-field` style
/// class on top of the base one.
///
/// The inner field is a [CustomPasswordField], so word navigation is disabled and double-clicking selects everything,
/// as in any [PasswordField]. The text is masked with the [#maskCharacterProperty()] and can be revealed through the
/// [#showPasswordProperty()]. By default, the trailing icon is an eye that toggles it, with the `.password-toggle` style
/// class. It can be replaced through [#setTrailingIcon(Node)].
///
/// While the password is hidden:
/// - copy and cut do nothing, both from the context menu and from the keyboard
/// - screen readers get only the accessible text or the placeholder, never the content
/// - the `:masked` pseudo-class is active
///
/// While it's visible, copy, cut and screen readers work as in a plain text field.
public class MFXPasswordField extends MFXTextField {

    //================================================================================
    // Properties
    //================================================================================

    private BooleanProperty showPassword; // init on request to avoid NPE

    //================================================================================
    // Constructors
    //================================================================================

    public MFXPasswordField() {
    }

    public MFXPasswordField(String text) {
        super(text);
    }

    public MFXPasswordField(String text, String floatingText) {
        super(text, floatingText);
    }

    public MFXPasswordField(String text, String floatingText, String placeholderText) {
        super(text, floatingText, placeholderText);
    }

    {
        PseudoClasses.setOn(MFXPasswordField.this, "masked", !isShowPassword());
        // Default icon
        MFXIconWrapper icon = new MFXIconWrapper();
        icon.iconNameProperty().bind(showPasswordProperty().map(s -> s ? "fas-eye-slash" : "fas-eye"));
        icon.setAnimated(true);
        icon.setAnimationPreset(AnimationPresets.SCALE);
        icon.addEventFilter(MouseEvent.MOUSE_PRESSED, Event::consume);
        icon.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            if (e.getButton() == MouseButton.PRIMARY) setShowPassword(!isShowPassword());
        });
        icon.getStyleClass().add("password-toggle");
        setTrailingIcon(icon);
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    /// Creates a [CustomPasswordField].
    @Override
    protected PasswordField buildDelegateField() {
        return new CustomPasswordField();
    }

    /// Same menu as [MFXTextField#buildContextMenu()], but Cut and Copy are also disabled while the password is hidden.
    @Override
    protected MFXMenu buildContextMenu() {
        // TODO internationalization?
        PasswordField delegate = delegate();
        var cut = menuItem("Cut").action(() -> delegate.cut())
            .config(it -> it.disableProperty().bind(BooleanBindingBuilder.build()
                .setMapper(() -> !isShowPassword() ||
                                 !delegate.isEditable() ||
                                 ofNullable(delegate.getSelectedText()).map(String::isEmpty).orElse(true))
                .addSources(showPasswordProperty(), delegate.editableProperty(), delegate.selectedTextProperty())
                .get()
            ));
        var copy = menuItem("Copy").action(() -> delegate.copy())
            .config(it -> it.disableProperty().bind(BooleanBindingBuilder.build()
                .setMapper(() -> !isShowPassword() || ofNullable(delegate.getSelectedText()).map(String::isEmpty).orElse(true))
                .addSources(showPasswordProperty(), delegate.selectedTextProperty())
                .get()
            ));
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

    /// @return the inner [PasswordField], see [CustomPasswordField]
    @Override
    public PasswordField delegate() {
        return (PasswordField) super.delegate();
    }

    @Override
    public List<String> defaultStyleClasses() {
        return extend(super.defaultStyleClasses(), "mfx-password-field");
    }

    //================================================================================
    // Styleable Properties
    //================================================================================

    // TODO limit to one char?
    private final StyleableStringProperty maskCharacter = PropUtils.stringProperty()
        .bean(this)
        .name("maskCharacter")
        .initialValue("●")
        .asStyleable(StyleableProperties.MASK_CHARACTER, null);

    public String getMaskCharacter() {
        return maskCharacter.get();
    }

    /// Specifies the string used to mask each character of the password. Defaults to '●'.
    ///
    /// Can be set from CSS via the property: '-mfx-mask-character'.
    public StyleableStringProperty maskCharacterProperty() {
        return maskCharacter;
    }

    public void setMaskCharacter(String maskCharacter) {
        this.maskCharacter.set(maskCharacter);
    }

    //================================================================================
    // CssMetaData
    //================================================================================

    private static class StyleableProperties {
        private static final StyleablePropertyFactory<MFXPasswordField> FACTORY = new StyleablePropertyFactory<>(MFXTextField.getClassCssMetaData());
        private static final List<CssMetaData<? extends Styleable, ?>> cssMetaDataList;

        private static final CssMetaData<MFXPasswordField, String> MASK_CHARACTER =
            FACTORY.createStringCssMetaData(
                "-mfx-mask-character",
                MFXPasswordField::maskCharacterProperty,
                "●"
            );

        static {
            cssMetaDataList = StyleUtils.cssMetaDataList(
                MFXTextField.getClassCssMetaData(), MASK_CHARACTER
            );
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

    public boolean isShowPassword() {
        return showPasswordProperty().get();
    }

    /// Specifies whether the password is visible. This also de-/activates the ':masked' pseudo state on the field.
    public BooleanProperty showPasswordProperty() {
        if (showPassword == null) {
            showPassword = new SimpleBooleanProperty(false) {
                @Override
                protected void invalidated() {
                    PseudoClasses.setOn(MFXPasswordField.this, "masked", !get());
                }
            };
        }
        return showPassword;
    }

    public void setShowPassword(boolean showPassword) {
        showPasswordProperty().set(showPassword);
    }

    //================================================================================
    // Inner Classes
    //================================================================================

    /// The inner field of [MFXPasswordField]: a [PasswordField] whose copy, cut and accessible text depend on
    /// [MFXPasswordField#showPasswordProperty()].
    ///
    /// Its default skin is the standard [TextFieldSkin], with the text node rebound so that it shows either the text or
    /// the [MFXPasswordField#maskCharacterProperty()] repeated for each character. The text node is found through its
    /// `.text` style class.
    protected class CustomPasswordField extends PasswordField {
        /// Cuts the selection only while the password is visible, otherwise does nothing.
        @Override
        public void cut() {
            if (!isShowPassword()) return;
            copy();
            IndexRange selection = getSelection();
            deleteText(selection.getStart(), selection.getEnd());
        }

        /// Copies the selection only while the password is visible, otherwise does nothing.
        @Override
        public void copy() {
            if (!isShowPassword()) return;
            final String selectedText = getSelectedText();
            if (selectedText.length() > 0) {
                final ClipboardContent content = new ClipboardContent();
                content.putString(selectedText);
                Clipboard.getSystemClipboard().setContent(content);
            }
        }

        /// Returns the text for [AccessibleAttribute#TEXT] only while the password is visible. Otherwise, it behaves as
        /// [PasswordField], returning the accessible text or the placeholder.
        @Override
        public Object queryAccessibleAttribute(AccessibleAttribute attribute, Object... parameters) {
            if (attribute == AccessibleAttribute.TEXT && isShowPassword()) return getText();
            return super.queryAccessibleAttribute(attribute, parameters);
        }

        @Override
        protected Skin<?> createDefaultSkin() {
            return new TextFieldSkin(this) {
                {
                    Text textNode = (Text) new ArrayList<>(lookupAll(".text")).getLast();
                    textNode.textProperty().bind(StringBindingBuilder.build()
                            .setMapper(() -> isShowPassword() ? getText() : getMaskCharacter().repeat(getLength()))
                            .addSources(textProperty(), showPasswordProperty(), maskCharacterProperty())
                        .get());
                }
            };
        }
    }
}
