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

package io.github.palexdev.mfxcore.input;

import java.util.*;
import java.util.function.Supplier;

import io.github.palexdev.mfxcore.observables.When;
import io.github.palexdev.mfxcore.popups.menu.MFXMenu;
import io.github.palexdev.mfxcore.popups.menu.MFXMenuItem;
import javafx.scene.Node;
import javafx.scene.Scene;

import static io.github.palexdev.mfxcore.observables.When.onChanged;

/// A manager for keyboard shortcuts at the [Scene] level. Tries to mimic what JavaFX does with
/// `ControlAcceleratorSupport`, but in a more generic and transparent way, integrating with [KeyStroke] and [KeyMap].
///
/// Shortcuts are managed through [Action] objects which pair a [KeyStroke] with a [Runnable]. Each scene gets a single
/// [KeyMap], installed as an event handler, with one entry per combination that hands the event to the dispatcher
/// described below.
///
/// #### Installation Modes
///
/// 1) [#installOn(Scene, Action...)] - Installs shortcuts directly on a scene.<br >
/// This is the recommended approach when you have a reference to the scene.
///
/// 2) [#installOn(Node, Action...)] - Installs shortcuts on a node's scene, the node becomes their owner.<br >
/// When the node's scene changes, shortcuts are automatically migrated.
/// Shortcuts live in the node's properties, so they are garbage collected along with it.
/// Shortcuts don't fire while the node is disabled.
///
/// 3) [#installFor(MFXMenu)] - Convenience method to install shortcuts for all [MFXMenuItem]s that have a shortcut.<br >
/// (the system is similar to JavaFX's menu items with the `accelerator` property)
/// The menu's owner becomes the owner of the shortcuts, so they don't fire while it's disabled. Disabled items don't
/// fire either.
///
/// #### Dispatch
///
/// The same [KeyStroke] can be installed by more than one owner. When it's pressed, at most one action runs, chosen as
/// follows:
/// 1) The [KeyMap] is a handler on the scene, so the focused node and its ancestors see the key first. If any of them
///    consumes the event (a text field does with Ctrl+C), the shortcut does not fire.
/// 2) Only actions whose owner is not disabled and whose [condition][Action#condition()] is `true` are candidates.
///    Actions installed directly on the scene have no owner, so only their condition counts.
/// 3) If there is only one candidate, it runs no matter where the focus is.
/// 4) With more candidates, the first level that contains at least one of them decides: the owner closest to the
///    focused node (walking up from it), then the actions installed on the scene, then every other owner.
/// 5) If that level holds a single action, it runs. Otherwise the shortcut is ambiguous: nothing runs, a warning is
///    printed on [System#err], and the search does not move to the next level.
///
/// The event is never consumed.
///
/// **Usage Example**
///
/// ```java
/// ShortcutManager.installOn(scene,
///     Action.action("Ctrl+S", () -> save()),
///     Action.action("Ctrl+Z", () -> undo())
/// );
/// ```
public class ShortcutManager {

    //================================================================================
    // Properties
    //================================================================================

    private static final String SCENE_STATE_KEY = "ShortcutManager.SceneState";
    private static final String OWNER_STATE_KEY = "ShortcutManager.OwnerState";

    //================================================================================
    // Constructors
    //================================================================================

    private ShortcutManager() {}

    //================================================================================
    // Methods
    //================================================================================

    /// Installs the given [Action]s on the specified [Scene].
    ///
    /// These shortcuts have no owner, so they never depend on a node's state. If owners on the focus path install the
    /// same combination, those win, see the class docs. To make the shortcuts depend on the root's state, use
    /// `installOn(scene.getRoot(), ...)` instead, see [#installOn(Node, Action...)].
    public static void installOn(Scene scene, Action... actions) {
        Objects.requireNonNull(scene);
        for (Action action : actions) register(scene, null, action);
    }

    /// Installs shortcuts for all [MFXMenuItems][MFXMenuItem] in the given [MFXMenu] that have a [shortcut][KeyStroke].
    ///
    /// This is a convenience method that extracts actions from menu items and installs them on the menu's owner with
    /// [#installOn(Node, Action...)]. Each [Action] calls [MFXMenuItem.MFXMenuItemBehavior#runAction()], and its
    /// [condition][Action#condition()] keeps it out of the candidates while the item is disabled.
    ///
    /// @throws IllegalArgumentException if the menu is not a root menu
    /// @throws IllegalStateException if the menu is not installed yet
    public static void installFor(MFXMenu menu) {
        if (!menu.isRootMenu()) throw new IllegalArgumentException("Menu is not a root menu!");
        if (!menu.isInstalled()) throw new IllegalStateException("Menu is not installed yet, therefore owner is null!");
        Action[] actions = menu.getAllItems()
            .filter(it -> it.getShortcut() != null)
            .map(it -> new Action(
                it.getShortcut(),
                () -> ((MFXMenuItem.MFXMenuItemBehavior) it.getBehavior()).runAction(),
                () -> !it.isDisabled()
            ))
            .toArray(Action[]::new);
        installOn(menu.getOwner(), actions);
    }

    /// Removes shortcuts for all [MFXMenuItem]s in the given [MFXMenu] that have a shortcut.<br >
    /// Basically the inverse of [#installFor(MFXMenu)].
    ///
    /// @throws IllegalArgumentException if the menu is not a root menu
    /// @throws IllegalStateException if the menu is not installed yet
    public static void uninstallFor(MFXMenu menu) {
        if (!menu.isRootMenu()) throw new IllegalArgumentException("Menu is not a root menu!");
        if (!menu.isInstalled()) throw new IllegalStateException("Menu is not installed yet, therefore owner is null!");
        Action[] actions = menu.getAllItems()
            .filter(it -> it.getShortcut() != null)
            .map(it -> new Action(
                it.getShortcut(),
                null // since we don't include the Runnable in equality checks, we don't need to instantiate them here
            ))
            .toArray(Action[]::new);
        uninstallFrom(menu.getOwner(), actions);
    }

    /// Installs the given [Action]s on the scene of the specified [Node].
    ///
    /// Unlike [#installOn(Scene, Action...)], this method automatically handles scene changes.
    /// When the node's scene changes, shortcuts are removed from the old scene and installed on the new one.
    ///
    /// Shortcuts are automatically disposed when the node is garbage collected.
    ///
    /// Shortcuts don't fire while the node is disabled (see [Node#isDisabled()]).
    public static void installOn(Node owner, Action... actions) {
        OwnerState os = (OwnerState) owner.getProperties().computeIfAbsent(OWNER_STATE_KEY, _ -> new OwnerState(owner));
        Collections.addAll(os.actions, actions);
        Scene scene = owner.getScene();
        if (scene != null) for (Action a : actions) register(scene, owner, a);
    }

    /// Removes every shortcut from the given [Scene], whoever installed it. Owners keep their [Action]s, so they
    /// register them again when their scene changes. Does nothing if the scene is `null`.
    public static void uninstallFrom(Scene scene) {
        if (scene == null) return;
        SceneState ss = (SceneState) scene.getProperties().get(SCENE_STATE_KEY);
        if (ss != null) ss.dispose();
    }

    /// Removes the given [Action]s from the specified owner, the inverse of [#installOn(Node, Action...)].
    ///
    /// Actions are matched by their shortcut, see [Action], and only this owner's shortcuts are affected, even if
    /// others installed the same combinations. When the owner has no shortcuts left, it also stops tracking its scene.
    public static void uninstallFrom(Node owner, Action... actions) {
        OwnerState os = (OwnerState) owner.getProperties().get(OWNER_STATE_KEY);
        if (os == null) return;

        Scene scene = owner.getScene();
        for (Action action : actions) {
            Iterator<Action> it = os.actions.iterator();
            while (it.hasNext()) {
                Action installed = it.next();
                if (installed.equals(action)) {
                    it.remove();
                    if (scene != null) unregister(scene, owner, installed);
                }
            }
        }
        if (os.actions.isEmpty()) os.dispose();
    }

    private static void register(Scene scene, Node owner, Action action) {
        SceneState ss = (SceneState) scene.getProperties().computeIfAbsent(SCENE_STATE_KEY, _ -> new SceneState(scene));
        KeyStroke shortcut = action.shortcut();
        List<Registration> regs = ss.registrations.computeIfAbsent(shortcut, s1 -> {
            ss.keyMap.put(s1, (_, s2) -> dispatch(scene, s2));
            return new ArrayList<>();
        });
        regs.add(new Registration(owner, action));
    }

    private static void unregister(Scene scene, Node owner, Action action) {
        SceneState ss = (SceneState) scene.getProperties().get(SCENE_STATE_KEY);
        if (ss == null) return;
        KeyStroke shortcut = action.shortcut();
        List<Registration> regs = ss.registrations.get(shortcut);
        if (regs == null) return;
        regs.removeIf(reg -> reg.owner == owner && reg.action == action);
        if (regs.isEmpty()) {
            ss.registrations.remove(shortcut);
            ss.keyMap.remove(shortcut);
        }
        if (ss.registrations.isEmpty()) ss.dispose();
    }

    private static void dispatch(Scene scene, KeyStroke shortcut) {
        SceneState ss = (SceneState) scene.getProperties().get(SCENE_STATE_KEY);
        if (ss == null) return;

        // 1. Find registrations that can run
        List<Registration> candidates = new ArrayList<>();
        for (Registration reg : ss.registrations.getOrDefault(shortcut, Collections.emptyList())) {
            if ((reg.owner == null || !reg.owner.isDisabled()) && reg.action.condition().get()) candidates.add(reg);
        }
        if (candidates.isEmpty()) return;
        if (candidates.size() == 1) {
            candidates.getFirst().action.run();
            return;
        }

        // 2. Walk up from focused node and find the first owner node
        List<Registration> level = null;
        for (Node node = scene.getFocusOwner(); node != null && level == null; node = node.getParent()) {
            level = ownedBy(candidates, node);
        }

        // 3. No owner found on focus path, fallback to scene
        if (level == null) level = ownedBy(candidates, null);

        // 4. No registrations on the scene either, all the owners outside the focus path compete
        if (level == null) level = candidates;

        if (level.size() == 1) {
            level.getFirst().action.run();
            return;
        }
        List<String> owners = level.stream()
            .map(reg -> reg.owner == null ? "Scene" : reg.owner.toString())
            .toList();
        System.err.println("ShortcutManager: ambiguous shortcut " + shortcut + ", no action was run. Owners: " + owners);
    }

    private static List<Registration> ownedBy(List<Registration> candidates, Node owner) {
        List<Registration> owned = null;
        for (Registration reg : candidates) {
            if (reg.owner != owner) continue;
            if (owned == null) owned = new ArrayList<>();
            owned.add(reg);
        }
        return owned;
    }

    //================================================================================
    // Inner Classes
    //================================================================================

    /// A record that pairs a [KeyStroke] with a [Runnable] action, used by [ShortcutManager] to define keyboard shortcuts.
    ///
    /// _Note: only the shortcut takes part in equality checks and hashCode, the action and the condition are excluded_
    ///
    /// @param shortcut the key combination that triggers the action
    /// @param action   the code to run when the shortcut fires
    /// @param condition while this returns `false` the action is not a candidate: it neither runs nor counts towards
    ///                  an ambiguity, see the "Dispatch" section of [ShortcutManager]
    public record Action(KeyStroke shortcut, Runnable action, Supplier<Boolean> condition) {

        /// Creates an action whose condition is always `true`.
        public Action(KeyStroke shortcut, Runnable action) {
            this(shortcut, action, () -> true);
        }

        public static Action action(KeyStroke shortcut, Runnable action) {return new Action(shortcut, action);}

        /// Uses [KeyStroke#fromString(String)] to resolve from a string.
        public static Action action(String shortcut, Runnable action) {
            return action(KeyStroke.fromString(shortcut), action);
        }

        /// Runs the action without checking the condition. Checking it is up to the dispatcher.
        public void run() {action.run();}

        @Override
        public boolean equals(Object o) {
            if (o == null || getClass() != o.getClass()) return false;
            Action action = (Action) o;
            return Objects.equals(shortcut(), action.shortcut());
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(shortcut());
        }
    }

    record Registration(Node owner, Action action) {}

    static final class SceneState {
        final Scene scene;
        final KeyMap keyMap = new KeyMap();
        final Map<KeyStroke, List<Registration>> registrations = new LinkedHashMap<>();

        SceneState(Scene scene) {
            this.scene = scene;
            keyMap.install(scene, false);
        }

        void dispose() {
            keyMap.dispose();
            registrations.clear();
            scene.getProperties().remove(SCENE_STATE_KEY);
        }
    }

    static final class OwnerState {
        final Node owner;
        final List<Action> actions = new ArrayList<>();
        final When<Scene> sceneListener;

        OwnerState(Node owner) {
            this.owner = owner;
            sceneListener = onChanged(owner.sceneProperty())
                .then((o, n) -> {
                    if (o != null) for (Action a : actions) unregister(o, owner, a);
                    if (n != null) for (Action a : actions) register(n, owner, a);
                }).listen();
        }

        void dispose() {
            sceneListener.dispose();
            actions.clear();
            owner.getProperties().remove(OWNER_STATE_KEY);
        }
    }
}
