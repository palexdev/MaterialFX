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

package io.github.palexdev.mfxcore.controls;

import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;

import static io.github.palexdev.mfxcore.observables.When.onInvalidated;

/// Base implementation of [ThemeEngine] that takes care of the theme mode, so that subclasses only have to manage the
/// stylesheets and apply the mode.
///
/// The [#preferredThemeModeProperty()] is resolved into the [#activeThemeModeProperty()] every time it changes, and
/// every time the OS switches between light and dark (see [Platform#getPreferences()]). A [ThemeMode#SYSTEM]
/// preference takes the OS color scheme, any other value is used as it is. Subclasses are told about the result by
/// [#onThemeModeChanged(boolean)].
public abstract class ThemeEngineBase implements ThemeEngine {

    //================================================================================
    // Properties
    //================================================================================

    private final ObjectProperty<ThemeMode> preferredThemeMode = new SimpleObjectProperty<>(ThemeMode.SYSTEM) {
        @Override
        protected void invalidated() {
            activeThemeMode.set(resolve(get()));
        }
    };
    private final ReadOnlyObjectWrapper<ThemeMode> activeThemeMode = new ReadOnlyObjectWrapper<>(resolve(ThemeMode.SYSTEM)) {
        @Override
        protected void invalidated() {
            onThemeModeChanged(animateModeChange);
        }
    };
    private boolean animateModeChange = false;

    //================================================================================
    // Constructors
    //================================================================================

    protected ThemeEngineBase() {
        onInvalidated(Platform.getPreferences().colorSchemeProperty())
            .then(_ -> activeThemeMode.set(resolve(getPreferredThemeMode())))
            .listen();
    }

    //================================================================================
    // Methods
    //================================================================================

    private static ThemeMode resolve(ThemeMode mode) {
        return mode == ThemeMode.SYSTEM ?
            ThemeMode.valueOf(Platform.getPreferences().getColorScheme().name()) :
            mode;
    }

    //================================================================================
    // Abstract Methods
    //================================================================================

    /// Called every time the [#activeThemeModeProperty()] changes. A preference change that leaves the result as it is,
    /// like going from `SYSTEM` to `DARK` while the OS is already dark, does not call it.
    ///
    /// Implementations apply the new mode here, animating it if `animate` is `true`, see [#animateModeChange()].
    protected abstract void onThemeModeChanged(boolean animate);

    //================================================================================
    // Getters/Setters
    //================================================================================

    @Override
    public ObjectProperty<ThemeMode> preferredThemeModeProperty() {
        return preferredThemeMode;
    }

    @Override
    public ReadOnlyObjectProperty<ThemeMode> activeThemeModeProperty() {
        return activeThemeMode.getReadOnlyProperty();
    }

    /// Specifies whether changes to the [#activeThemeModeProperty()] should be animated. This is the value passed to
    /// [#onThemeModeChanged(boolean)], and how the animation looks is up to the subclass. Disabled by default.
    public boolean animateModeChange() {
        return animateModeChange;
    }

    public ThemeEngineBase setAnimateModeChange(boolean animateModeChange) {
        this.animateModeChange = animateModeChange;
        return this;
    }
}
