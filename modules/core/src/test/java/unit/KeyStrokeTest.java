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

package unit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import io.github.palexdev.mfxcore.input.KeyModifier;
import io.github.palexdev.mfxcore.input.KeyStroke;
import io.github.palexdev.mfxcore.utils.fx.KeyCodeUtils;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class KeyStrokeTest {

    private static final KeyModifier[] MODIFIERS = {KeyModifier.SHIFT, KeyModifier.CONTROL, KeyModifier.ALT, KeyModifier.META};
    private static final String[] MODIFIERS_NAMES = {"Shift", "Ctrl", "Alt", "Meta"};
    private static final int MODIFIERS_COMBINATIONS = 1 << MODIFIERS.length;

    @Test
    @DisplayName("fromEvent converts every valid key, with any modifiers, regardless of the event's text")
    void testFromEventValidKeys() {
        List<String> failures = new ArrayList<>();
        for (KeyCode code : KeyCode.values()) {
            if (!KeyCodeUtils.isValidShortcutKey(code)) continue;
            for (int mask = 0; mask < MODIFIERS_COMBINATIONS; mask++) {
                EnumSet<KeyModifier> modifiers = modifiers(mask);
                KeyStroke expected = new KeyStroke(code, modifiers.toArray(KeyModifier[]::new));
                for (String text : List.of("", code.getName())) {
                    KeyStroke ks = KeyStroke.fromEvent(pressed(code, text, mask));
                    if (!expected.equals(ks) ||
                        expected.hashCode() != ks.hashCode() ||
                        ks.key() != code ||
                        !modifiers.equals(ks.modifiers())
                    ) failures.add(describe(code, modifiers, text) + " -> " + ks);
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.size() + " wrong conversions:\n" + String.join("\n", failures));
    }

    @Test
    @DisplayName("fromEvent returns null for every key that cannot be part of a KeyStroke")
    void testFromEventInvalidKeys() {
        List<String> failures = new ArrayList<>();
        for (KeyCode code : KeyCode.values()) {
            if (KeyCodeUtils.isValidShortcutKey(code)) continue;
            for (int mask = 0; mask < MODIFIERS_COMBINATIONS; mask++) {
                for (String text : List.of("", code.getName())) {
                    KeyStroke ks = KeyStroke.fromEvent(pressed(code, text, mask));
                    if (ks != null) failures.add(describe(code, modifiers(mask), text) + " -> " + ks);
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.size() + " wrong conversions:\n" + String.join("\n", failures));
    }

    @Test
    @DisplayName("fromEvent returns null for KEY_TYPED events")
    void testFromEventKeyTyped() {
        for (int mask = 0; mask < MODIFIERS_COMBINATIONS; mask++) {
            KeyEvent typed = new KeyEvent(
                KeyEvent.KEY_TYPED, "a", "a", KeyCode.A,
                (mask & 1) != 0, (mask & 2) != 0, (mask & 4) != 0, (mask & 8) != 0
            );
            assertNull(KeyStroke.fromEvent(typed), "KEY_TYPED " + modifiers(mask));
        }
    }

    @Test
    @DisplayName("fromEvent matches SHORTCUT with the platform's shortcut key")
    void testFromEventShortcut() {
        int shortcutMask = KeyModifier.SHORTCUT.keyCode() == KeyCode.META ? 8 : 2;
        List<String> failures = new ArrayList<>();
        for (KeyCode code : KeyCode.values()) {
            if (!KeyCodeUtils.isValidShortcutKey(code)) continue;
            KeyStroke expected = new KeyStroke(code, KeyModifier.SHORTCUT);
            for (String text : List.of("", code.getName())) {
                KeyStroke ks = KeyStroke.fromEvent(pressed(code, text, shortcutMask));
                if (!expected.equals(ks) || expected.hashCode() != ks.hashCode())
                    failures.add(describe(code, modifiers(shortcutMask), text) + " -> " + ks);
            }
        }
        assertTrue(failures.isEmpty(), failures.size() + " wrong conversions:\n" + String.join("\n", failures));
    }

    @Test
    @DisplayName("fromEvent converts the events as glass sends them on Linux, Windows and macOS")
    void testFromEventPlatformEvents() {
        assertEquals(new KeyStroke(KeyCode.F12), KeyStroke.fromEvent(pressed(KeyCode.F12, "", 0)), "F12, all platforms");
        assertEquals(new KeyStroke(KeyCode.LEFT), KeyStroke.fromEvent(pressed(KeyCode.LEFT, "", 0)), "Left, all platforms");
        assertEquals(new KeyStroke(KeyCode.HOME), KeyStroke.fromEvent(pressed(KeyCode.HOME, "", 0)), "Home, all platforms");
        assertEquals(new KeyStroke(KeyCode.ESCAPE), KeyStroke.fromEvent(pressed(KeyCode.ESCAPE, "", 0)), "Esc, Windows and macOS");
        assertEquals(new KeyStroke(KeyCode.BACK_SPACE), KeyStroke.fromEvent(pressed(KeyCode.BACK_SPACE, "", 0)), "Backspace, Windows and macOS");
        assertEquals(new KeyStroke(KeyCode.DELETE), KeyStroke.fromEvent(pressed(KeyCode.DELETE, "", 0)), "Delete, macOS");
        assertEquals(new KeyStroke(KeyCode.A, KeyModifier.CONTROL), KeyStroke.fromEvent(pressed(KeyCode.A, "\u0001", 2)), "Ctrl+A, Linux");
        assertEquals(new KeyStroke(KeyCode.F12, KeyModifier.SHIFT), KeyStroke.fromEvent(pressed(KeyCode.F12, "", 1)), "Shift+F12, all platforms");
        assertNull(KeyStroke.fromEvent(pressed(KeyCode.SHIFT, "", 1)), "Shift alone");
        assertNull(KeyStroke.fromEvent(pressed(KeyCode.CONTROL, "", 2)), "Ctrl alone");
    }

    @Test
    @DisplayName("fromString parses every valid key, with any modifiers")
    void testFromStringValidKeys() {
        List<String> failures = new ArrayList<>();
        for (KeyCode code : KeyCode.values()) {
            if (!KeyCodeUtils.isValidShortcutKey(code)) continue;
            for (int mask = 0; mask < MODIFIERS_COMBINATIONS; mask++) {
                EnumSet<KeyModifier> modifiers = modifiers(mask);
                KeyStroke expected = new KeyStroke(code, modifiers.toArray(KeyModifier[]::new));
                String s = combo(code, mask);
                try {
                    KeyStroke ks = KeyStroke.fromString(s);
                    if (!expected.equals(ks) || !modifiers.equals(ks.modifiers()))
                        failures.add("'" + s + "' -> " + ks);
                } catch (IllegalArgumentException ex) {
                    failures.add("'" + s + "' -> " + ex.getMessage());
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.size() + " wrong parses:\n" + String.join("\n", failures));
    }

    @Test
    @DisplayName("fromString parses the + keys, with or without spaces")
    void testFromStringPlusKeys() {
        assertEquals(new KeyStroke(KeyCode.PLUS), KeyStroke.fromString("+"));
        assertEquals(new KeyStroke(KeyCode.PLUS, KeyModifier.CONTROL), KeyStroke.fromString("Ctrl++"));
        assertEquals(new KeyStroke(KeyCode.PLUS, KeyModifier.CONTROL), KeyStroke.fromString("Ctrl + +"));
        assertEquals(new KeyStroke(KeyCode.ADD), KeyStroke.fromString("Num +"));
        assertEquals(new KeyStroke(KeyCode.ADD, KeyModifier.CONTROL, KeyModifier.SHIFT), KeyStroke.fromString("Ctrl+Shift+Num +"));
        assertEquals(new KeyStroke(KeyCode.ADD, KeyModifier.CONTROL), KeyStroke.fromString("Ctrl + Num +"));
    }

    @Test
    @DisplayName("fromString rejects unknown tokens, multiple keys and missing keys")
    void testFromStringInvalid() {
        for (String s : List.of("Ctrl+Shfit+S", "A+B", "Ctrl++A", "S+Foo", "Ctrl+", "Ctrl+Shift", "", "  ")) {
            assertThrows(IllegalArgumentException.class, () -> KeyStroke.fromString(s), "'" + s + "'");
        }
        assertThrows(IllegalArgumentException.class, () -> KeyStroke.fromString(null), "null");
    }

    @Test
    @DisplayName("keyStroke builds every valid key, with any modifiers")
    void testKeyStrokeValidKeys() {
        List<String> failures = new ArrayList<>();
        for (KeyCode code : KeyCode.values()) {
            if (!KeyCodeUtils.isValidShortcutKey(code)) continue;
            for (int mask = 0; mask < MODIFIERS_COMBINATIONS; mask++) {
                EnumSet<KeyModifier> modifiers = modifiers(mask);
                KeyStroke expected = new KeyStroke(code, modifiers.toArray(KeyModifier[]::new));
                KeyCode[] keys = new KeyCode[modifiers.size() + 1];
                int i = 0;
                for (KeyModifier modifier : modifiers) keys[i++] = modifier.keyCode();
                keys[i] = code;
                try {
                    KeyStroke ks = KeyStroke.keyStroke(keys);
                    if (!expected.equals(ks) || !modifiers.equals(ks.modifiers()))
                        failures.add(Arrays.toString(keys) + " -> " + ks);
                } catch (IllegalArgumentException ex) {
                    failures.add(Arrays.toString(keys) + " -> " + ex.getMessage());
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.size() + " wrong builds:\n" + String.join("\n", failures));

        KeyStroke shortcut = KeyStroke.keyStroke(KeyCode.SHORTCUT, KeyCode.S);
        assertEquals(new KeyStroke(KeyCode.S, KeyModifier.SHORTCUT), shortcut);
        assertEquals(EnumSet.of(KeyModifier.SHORTCUT), shortcut.modifiers());
    }

    @Test
    @DisplayName("keyStroke rejects invalid keys, non-modifiers used as modifiers and empty input")
    void testKeyStrokeInvalid() {
        List<String> failures = new ArrayList<>();
        for (KeyCode code : KeyCode.values()) {
            if (KeyCodeUtils.isValidShortcutKey(code)) continue;
            for (KeyCode[] keys : List.of(new KeyCode[]{code}, new KeyCode[]{KeyCode.CONTROL, code})) {
                try {
                    failures.add(Arrays.toString(keys) + " -> " + KeyStroke.keyStroke(keys));
                } catch (IllegalArgumentException _) {
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.size() + " accepted:\n" + String.join("\n", failures));

        assertThrows(IllegalArgumentException.class, () -> KeyStroke.keyStroke(), "no keys");
        assertThrows(IllegalArgumentException.class, () -> KeyStroke.keyStroke((KeyCode[]) null), "null");
        assertThrows(IllegalArgumentException.class, () -> KeyStroke.keyStroke(KeyCode.A, KeyCode.S), "A as modifier");
    }

    //================================================================================
    // Utils
    //================================================================================

    private static KeyEvent pressed(KeyCode code, String text, int mask) {
        return new KeyEvent(
            KeyEvent.KEY_PRESSED, KeyEvent.CHAR_UNDEFINED, text, code,
            (mask & 1) != 0, (mask & 2) != 0, (mask & 4) != 0, (mask & 8) != 0
        );
    }

    private static EnumSet<KeyModifier> modifiers(int mask) {
        EnumSet<KeyModifier> modifiers = EnumSet.noneOf(KeyModifier.class);
        for (int i = 0; i < MODIFIERS.length; i++) {
            if ((mask & (1 << i)) != 0) modifiers.add(MODIFIERS[i]);
        }
        return modifiers;
    }

    private static String combo(KeyCode code, int mask) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < MODIFIERS.length; i++) {
            if ((mask & (1 << i)) != 0) sb.append(MODIFIERS_NAMES[i]).append('+');
        }
        return sb.append(KeyCodeUtils.toDisplayString(code)).toString();
    }

    private static String describe(KeyCode code, Set<KeyModifier> modifiers, String text) {
        return code + " " + modifiers + " text='" + text + "'";
    }
}
