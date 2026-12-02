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

import java.net.URL;
import java.util.ServiceLoader;

import io.github.palexdev.mfxcore.utils.fx.CSSFragment;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.collections.ObservableList;

/// Public API to manage an application's theme: the CSS sources to apply (see [Stylesheet]) and whether
/// the UI should be light, dark, or follow the system preference (see [ThemeMode]).
///
/// The API is intentionally minimal as it describes _what_ a theme engine exposes, not _how_ it applies any of it.
/// Where the stylesheets end up, which nodes are informed about the mode, etc., are all decisions left to the implementation.
///
/// ##### Theme Mode
/// [ThemeMode] has three values, but only two of them are ever "real". [ThemeMode#SYSTEM] means _follow the OS_, so it
/// has to be resolved to either [ThemeMode#LIGHT] or [ThemeMode#DARK] before it's of any use. This is why there are two
/// properties rather than one:
/// 1) [#preferredThemeModeProperty()] holds the user's choice, `SYSTEM` included. This is the one to set, to bind
///    settings controls to, or to save in the app's preferences
/// 2) [#activeThemeModeProperty()] holds the mode the UI is actually rendered in, never `SYSTEM`. It's read-only, and
///    it's the one to listen to when something has to follow the theme
///
/// A single property would not be enough because JavaFX properties notify their listeners only when their value
/// changes. With the preference set to `SYSTEM`, switching the OS from light to dark leaves the preference untouched,
/// so nobody would hear about it. The active mode does change, and its listeners are notified.
///
/// ##### Service
/// Engines are consumed as a service: this module declares `uses ThemeEngine`, so that anything in here can get hold of
/// one through [ServiceLoader] without depending on whoever implements it.
///
/// Implementors are responsible for registering themselves with a `provides ThemeEngine with ...` directive in their own
/// `module-info`. Since engines tend to be singletons, and [ServiceLoader] cannot instantiate those, the
/// registered class is typically a small provider exposing a `public static ThemeEngine provider()` method.
///
/// `provides` directives are honored only on the module path. Apps running on the classpath won't find the engine this way.
public interface ThemeEngine {

    /// @return the [Stylesheets][Stylesheet] currently managed by the engine. Implementations are free to manage this
    /// list however they like (for example, return an unmodifiable list)
    ObservableList<Stylesheet> stylesheets();

    default ThemeMode getPreferredThemeMode() {
        return preferredThemeModeProperty().get();
    }

    /// Specifies the [ThemeMode] chosen by the user, [ThemeMode#SYSTEM] included.<br >
    /// Implementations are expected to keep the [#activeThemeModeProperty()] in sync with it.
    ObjectProperty<ThemeMode> preferredThemeModeProperty();

    default void setPreferredThemeMode(ThemeMode mode) {
        preferredThemeModeProperty().set(mode);
    }

    default ThemeMode getActiveThemeMode() {
        return activeThemeModeProperty().get();
    }

    /// Specifies the [ThemeMode] the UI is actually rendered in, either [ThemeMode#LIGHT] or [ThemeMode#DARK].<br >
    /// It changes when the [#preferredThemeModeProperty()] changes and, while the preference is [ThemeMode#SYSTEM],
    /// when the OS switches between light and dark.
    ReadOnlyObjectProperty<ThemeMode> activeThemeModeProperty();

    /// Flips the mode between [ThemeMode#LIGHT] and [ThemeMode#DARK], by setting the preferred mode to the opposite of
    /// the active one. A [ThemeMode#SYSTEM] preference is replaced in the process.
    default void switchThemeMode() {
        setPreferredThemeMode(getActiveThemeMode() == ThemeMode.LIGHT ? ThemeMode.DARK : ThemeMode.LIGHT);
    }

    //================================================================================
    // Inner Classes
    //================================================================================

    enum ThemeMode {
        LIGHT, DARK, SYSTEM
    }

    /// Abstraction layer over a "true" CSS source, see [#src()].
    ///
    /// Any type can act as a CSS source by implementing this. The typical case is an enum of presets, each constant
    /// backed by its own `.css` file, so that the constants can be handed to a [ThemeEngine] as they are.
    ///
    /// What [#src()] returns is up to the implementation, as long as JavaFX accepts it. Usually it's the external form
    /// of a [URL], see [URL#toExternalForm()], but it can also be a data URI, which allows for sources generated at
    /// runtime rather than loaded from a file, see [CSSFragment#toDataUri()].
    ///
    /// @see #stylesheet(String)
    /// @see #stylesheet(URL)
    interface Stylesheet {

        /// @return the CSS source, in any form accepted by JavaFX
        String src();

        /// Convenience factory to create a `Stylesheet` object from the given string src (URL, data URI, etc...).
        static Stylesheet stylesheet(String src) {
            return () -> src;
        }

        /// Convenience factory to create a `Stylesheet` object from the given URL which resolves as [URL#toExternalForm()].
        static Stylesheet stylesheet(URL src) {
            return () -> src.toExternalForm();
        }
    }

}
