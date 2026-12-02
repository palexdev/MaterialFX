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

package interactive;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.ref.WeakReference;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import io.github.palexdev.mfxcore.input.KeyModifier;
import io.github.palexdev.mfxcore.input.ShortcutManager;
import io.github.palexdev.mfxcore.popups.MFXPopups;
import io.github.palexdev.mfxcore.popups.menu.MFXMenu;
import javafx.event.Event;
import javafx.event.EventTarget;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import static io.github.palexdev.mfxcore.input.KeyStroke.keyStroke;
import static io.github.palexdev.mfxcore.input.ShortcutManager.Action.action;
import static io.github.palexdev.mfxcore.popups.menu.MFXMenuItem.menuItem;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
public class ShortcutManagerTest {

    private static final String SCENE_STATE_KEY = "ShortcutManager.SceneState";

    private Stage stage;
    private Scene scene;
    private StackPane root;

    @Start
    void start(Stage stage) {
        this.stage = stage;
        root = new StackPane();
        scene = new Scene(root, 400, 300);
        stage.setScene(scene);
        stage.show();
    }

    @AfterEach
    void tearDown() {
        ShortcutManager.uninstallFrom(scene);
    }

    //================================================================================
    // Install(scene)
    //================================================================================

    @Test
    @DisplayName("installOn(Scene): null scene throws NPE")
    void installOnScene_nullThrows() {
        assertThrows(NullPointerException.class,
            () -> ShortcutManager.installOn((Scene) null, action("A", () -> {})));
    }

    @Test
    @DisplayName("installOn(Scene): fires on matching key")
    void installOnScene_fires() {
        AtomicInteger c = new AtomicInteger();
        ShortcutManager.installOn(scene, action("A", c::incrementAndGet));
        fire(scene, KeyCode.A);
        assertEquals(1, c.get());
    }

    @Test
    @DisplayName("installOn(Scene): fires every time the shortcut is pressed")
    void installOnScene_firesRepeatedly() {
        AtomicInteger c = new AtomicInteger();
        ShortcutManager.installOn(scene, action("A", c::incrementAndGet));

        fire(scene, KeyCode.A);
        fire(scene, KeyCode.A);
        fire(scene, KeyCode.A);
        assertEquals(3, c.get());
    }

    @Test
    @DisplayName("installOn(Scene): wrong key does not fire")
    void installOnScene_wrongKey() {
        AtomicInteger c = new AtomicInteger();
        ShortcutManager.installOn(scene, action("A", c::incrementAndGet));

        fire(scene, KeyCode.B);
        assertEquals(0, c.get());
    }

    @Test
    @DisplayName("installOn(Scene): missing modifier does not fire")
    void installOnScene_missingModifier() {
        AtomicInteger c = new AtomicInteger();
        ShortcutManager.installOn(scene, action("Ctrl+S", c::incrementAndGet));

        fire(scene, KeyCode.S);
        assertEquals(0, c.get());
    }

    @Test
    @DisplayName("installOn(Scene): correct modifier fires")
    void installOnScene_correctModifier() {
        AtomicInteger c = new AtomicInteger();
        ShortcutManager.installOn(scene, action("Ctrl+S", c::incrementAndGet));

        fire(scene, KeyCode.S, KeyCode.CONTROL);
        assertEquals(1, c.get());
    }

    @Test
    @DisplayName("installOn(Scene): extra modifier does not fire")
    void installOnScene_extraModifier() {
        AtomicInteger c = new AtomicInteger();
        ShortcutManager.installOn(scene, action("Ctrl+S", c::incrementAndGet));

        fire(scene, KeyCode.S, KeyCode.CONTROL, KeyCode.SHIFT);
        assertEquals(0, c.get());
    }

    @Test
    @DisplayName("installOn(Scene): Shortcut modifier check")
    void installOnScene_shortcutModifier() {
        AtomicInteger c = new AtomicInteger();
        ShortcutManager.installOn(scene, action(keyStroke(KeyCode.SHORTCUT, KeyCode.A), c::incrementAndGet));

        fire(scene, KeyCode.A, KeyModifier.SHORTCUT.keyCode());
        assertEquals(1, c.get());
    }

    @Test
    @DisplayName("installOn(Scene): multiple actions on different shortcuts fire independently")
    void installOnScene_multipleActions() {
        AtomicInteger cA = new AtomicInteger(), cB = new AtomicInteger();
        ShortcutManager.installOn(scene,
            action("A", cA::incrementAndGet),
            action("B", cB::incrementAndGet));

        fire(scene, KeyCode.A);
        fire(scene, KeyCode.B);
        assertEquals(1, cA.get());
        assertEquals(1, cB.get());
    }

    @Test
    @DisplayName("installOn(Scene): two calls on the same scene accumulate actions")
    void installOnScene_accumulatesAcrossCalls() {
        AtomicInteger cA = new AtomicInteger(), cB = new AtomicInteger();
        ShortcutManager.installOn(scene, action("A", cA::incrementAndGet));
        ShortcutManager.installOn(scene, action("B", cB::incrementAndGet));

        fire(scene, KeyCode.A);
        fire(scene, KeyCode.B);
        assertEquals(1, cA.get());
        assertEquals(1, cB.get());
    }

    @Test
    @DisplayName("installOn(Scene): duplicate shortcut does not throw, it is ambiguous and nothing fires")
    void installOnScene_duplicateIsAmbiguous() {
        AtomicInteger c1 = new AtomicInteger(), c2 = new AtomicInteger();
        ShortcutManager.installOn(scene, action("A", c1::incrementAndGet));
        assertDoesNotThrow(() -> ShortcutManager.installOn(scene, action("A", c2::incrementAndGet)));

        String err = captureErr(() -> fire(scene, KeyCode.A));
        assertEquals(0, c1.get());
        assertEquals(0, c2.get());
        assertTrue(err.contains("ambiguous"), "A warning should be printed");
    }

    //================================================================================
    // Install(Node)
    //================================================================================

    @Test
    @DisplayName("installOn(Node): fires when node is already in scene")
    void installOnNode_alreadyInScene() {
        AtomicInteger c = new AtomicInteger();
        ShortcutManager.installOn(root, action("A", c::incrementAndGet));

        fire(scene, KeyCode.A);
        assertEquals(1, c.get());
    }

    @Test
    @DisplayName("installOn(Node): does not fire when node has no scene")
    void installOnNode_noScene() {
        AtomicInteger c = new AtomicInteger();
        ShortcutManager.installOn(new StackPane(), action("A", c::incrementAndGet));

        fire(scene, KeyCode.A);
        assertEquals(0, c.get());
    }

    @Test
    @DisplayName("installOn(Node): registers when node is added to scene after installation")
    void installOnNode_registersOnAdd(FxRobot robot) {
        AtomicInteger c = new AtomicInteger();
        StackPane child = new StackPane();
        ShortcutManager.installOn(child, action("A", c::incrementAndGet));

        robot.interact(() -> root.getChildren().add(child));
        fire(scene, KeyCode.A);
        assertEquals(1, c.get());
    }

    @Test
    @DisplayName("installOn(Node): unregisters when node is removed from scene")
    void installOnNode_unregistersOnRemoval(FxRobot robot) {
        AtomicInteger c = new AtomicInteger();
        StackPane child = new StackPane();
        robot.interact(() -> root.getChildren().add(child));
        ShortcutManager.installOn(child, action("A", c::incrementAndGet));

        robot.interact(() -> root.getChildren().remove(child));
        fire(scene, KeyCode.A);
        assertEquals(0, c.get());
    }

    @Test
    @DisplayName("installOn(Node): re-registers when node is re-added to scene")
    void installOnNode_reRegistersOnReattach(FxRobot robot) {
        AtomicInteger c = new AtomicInteger();
        StackPane child = new StackPane();
        robot.interact(() -> root.getChildren().add(child));
        ShortcutManager.installOn(child, action("A", c::incrementAndGet));

        robot.interact(() -> root.getChildren().remove(child));
        robot.interact(() -> root.getChildren().add(child));
        fire(scene, KeyCode.A);
        assertEquals(1, c.get());
    }

    @Test
    @DisplayName("installOn(Node): removal only affects node's own actions, not other scene-level shortcuts")
    void installOnNode_onlyOwnActionsRemoved(FxRobot robot) {
        AtomicInteger cA = new AtomicInteger(), cB = new AtomicInteger();
        StackPane child = new StackPane();
        robot.interact(() -> root.getChildren().add(child));
        ShortcutManager.installOn(child, action("A", cA::incrementAndGet));
        ShortcutManager.installOn(scene, action("B", cB::incrementAndGet));

        robot.interact(() -> root.getChildren().remove(child));
        fire(scene, KeyCode.A);
        fire(scene, KeyCode.B);
        assertEquals(0, cA.get(), "Node's shortcut should be gone");
        assertEquals(1, cB.get(), "Scene-level shortcut should still fire");
    }

    @Test
    @DisplayName("installOn(Node): action migrates to new scene when node is moved")
    void installOnNode_migratesOnSceneChange(FxRobot robot) {
        AtomicInteger c = new AtomicInteger();
        StackPane child = new StackPane();
        robot.interact(() -> root.getChildren().add(child));
        Scene scene2 = new Scene(new StackPane(), 400, 300);
        ShortcutManager.installOn(child, action("A", c::incrementAndGet));

        robot.interact(() -> {
            root.getChildren().remove(child);
            ((StackPane) scene2.getRoot()).getChildren().add(child);
        });

        fire(scene, KeyCode.A);
        assertEquals(0, c.get(), "Should not fire on old scene");

        fire(scene2, KeyCode.A);
        assertEquals(1, c.get(), "Should fire on new scene");
    }

    @Test
    @DisplayName("installOn(Node): multiple nodes can own distinct shortcuts on the same scene")
    void installOnNode_multipleNodesDistinctShortcuts(FxRobot robot) {
        AtomicInteger cA = new AtomicInteger(), cB = new AtomicInteger();
        StackPane c1 = new StackPane(), c2 = new StackPane();
        robot.interact(() -> root.getChildren().addAll(c1, c2));
        ShortcutManager.installOn(c1, action("A", cA::incrementAndGet));
        ShortcutManager.installOn(c2, action("B", cB::incrementAndGet));

        fire(scene, KeyCode.A);
        fire(scene, KeyCode.B);
        assertEquals(1, cA.get());
        assertEquals(1, cB.get());
    }

    @Test
    @DisplayName("installOn(Node): two calls on the same node accumulate actions without duplicates")
    void installOnNode_twiceSameOwner(FxRobot robot) {
        AtomicInteger cA = new AtomicInteger(), cB = new AtomicInteger();
        StackPane child = new StackPane();
        robot.interact(() -> root.getChildren().add(child));
        ShortcutManager.installOn(child, action("A", cA::incrementAndGet));
        ShortcutManager.installOn(child, action("B", cB::incrementAndGet));

        fire(scene, KeyCode.A);
        fire(scene, KeyCode.B);
        assertEquals(1, cA.get());
        assertEquals(1, cB.get());

        robot.interact(() -> root.getChildren().remove(child));
        robot.interact(() -> root.getChildren().add(child));
        fire(scene, KeyCode.A);
        fire(scene, KeyCode.B);
        assertEquals(2, cA.get(), "Both actions should still fire once after a scene change");
        assertEquals(2, cB.get(), "Both actions should still fire once after a scene change");
    }

    //================================================================================
    // Dispatch
    //================================================================================

    @Test
    @DisplayName("dispatch: the owner nearest to the focus wins")
    void dispatch_nearestOwnerWins(FxRobot robot) {
        AtomicInteger cOuter = new AtomicInteger(), cInner = new AtomicInteger();
        StackPane outer = new StackPane(), inner = new StackPane(), leaf = new StackPane();
        robot.interact(() -> {
            inner.getChildren().add(leaf);
            outer.getChildren().add(inner);
            root.getChildren().add(outer);
        });
        ShortcutManager.installOn(inner, action("A", cInner::incrementAndGet));
        ShortcutManager.installOn(outer, action("A", cOuter::incrementAndGet));

        robot.interact(leaf::requestFocus);
        fire(scene, KeyCode.A);
        assertEquals(1, cInner.get());
        assertEquals(0, cOuter.get());
    }

    @Test
    @DisplayName("dispatch: an ancestor owner wins when the focus is outside the inner owner")
    void dispatch_ancestorWins(FxRobot robot) {
        AtomicInteger cOuter = new AtomicInteger(), cInner = new AtomicInteger();
        StackPane outer = new StackPane(), inner = new StackPane(), sibling = new StackPane();
        robot.interact(() -> {
            outer.getChildren().addAll(inner, sibling);
            root.getChildren().add(outer);
        });
        ShortcutManager.installOn(outer, action("A", cOuter::incrementAndGet));
        ShortcutManager.installOn(inner, action("A", cInner::incrementAndGet));

        robot.interact(sibling::requestFocus);
        fire(scene, KeyCode.A);
        assertEquals(1, cOuter.get());
        assertEquals(0, cInner.get());
    }

    @Test
    @DisplayName("dispatch: an owner on the focus path beats a scene-level action")
    void dispatch_focusPathBeatsScene(FxRobot robot) {
        AtomicInteger cNode = new AtomicInteger(), cScene = new AtomicInteger();
        StackPane owner = new StackPane(), leaf = new StackPane();
        robot.interact(() -> {
            owner.getChildren().add(leaf);
            root.getChildren().add(owner);
        });
        ShortcutManager.installOn(owner, action("A", cNode::incrementAndGet));
        ShortcutManager.installOn(scene, action("A", cScene::incrementAndGet));

        robot.interact(leaf::requestFocus);
        fire(scene, KeyCode.A);
        assertEquals(1, cNode.get());
        assertEquals(0, cScene.get());
    }

    @Test
    @DisplayName("dispatch: a scene-level action beats an owner outside the focus path")
    void dispatch_sceneBeatsUnrelatedOwner(FxRobot robot) {
        AtomicInteger cNode = new AtomicInteger(), cScene = new AtomicInteger();
        StackPane owner = new StackPane(), other = new StackPane();
        robot.interact(() -> root.getChildren().addAll(owner, other));
        ShortcutManager.installOn(scene, action("A", cScene::incrementAndGet));
        ShortcutManager.installOn(owner, action("A", cNode::incrementAndGet));

        robot.interact(other::requestFocus);
        fire(scene, KeyCode.A);
        assertEquals(1, cScene.get());
        assertEquals(0, cNode.get());
    }

    @Test
    @DisplayName("dispatch: a single eligible action fires even if its owner is outside the focus path")
    void dispatch_singleOwnerOutsideFocus(FxRobot robot) {
        AtomicInteger c = new AtomicInteger();
        StackPane owner = new StackPane(), other = new StackPane();
        robot.interact(() -> root.getChildren().addAll(owner, other));
        ShortcutManager.installOn(owner, action("A", c::incrementAndGet));

        robot.interact(other::requestFocus);
        fire(scene, KeyCode.A);
        assertEquals(1, c.get());
    }

    @Test
    @DisplayName("dispatch: two owners outside the focus path are ambiguous, nothing fires")
    void dispatch_ambiguousOutsideFocus(FxRobot robot) {
        AtomicInteger c1 = new AtomicInteger(), c2 = new AtomicInteger();
        StackPane o1 = new StackPane(), o2 = new StackPane(), other = new StackPane();
        robot.interact(() -> root.getChildren().addAll(o1, o2, other));
        ShortcutManager.installOn(o1, action("A", c1::incrementAndGet));
        ShortcutManager.installOn(o2, action("A", c2::incrementAndGet));

        robot.interact(other::requestFocus);
        String err = captureErr(() -> fire(scene, KeyCode.A));
        assertEquals(0, c1.get());
        assertEquals(0, c2.get());
        assertTrue(err.contains("ambiguous"), "A warning should be printed");
    }

    @Test
    @DisplayName("dispatch: actions whose condition is false are not candidates, so they cause no ambiguity")
    void dispatch_falseConditionNotCandidate(FxRobot robot) {
        AtomicInteger cDisabled = new AtomicInteger(), cEnabled = new AtomicInteger();
        StackPane o1 = new StackPane(), o2 = new StackPane(), other = new StackPane();
        robot.interact(() -> root.getChildren().addAll(o1, o2, other));
        ShortcutManager.installOn(o1, new ShortcutManager.Action(keyStroke(KeyCode.A), cDisabled::incrementAndGet, () -> false));
        ShortcutManager.installOn(o2, action("A", cEnabled::incrementAndGet));

        robot.interact(other::requestFocus);
        String err = captureErr(() -> fire(scene, KeyCode.A));
        assertEquals(0, cDisabled.get());
        assertEquals(1, cEnabled.get());
        assertTrue(err.isEmpty(), "No warning should be printed");
    }

    @Test
    @DisplayName("installFor: disabled items in two menus are neither run nor ambiguous")
    void installFor_disabledItemsNotAmbiguous(FxRobot robot) {
        AtomicInteger c1 = new AtomicInteger(), c2 = new AtomicInteger();
        StackPane o1 = new StackPane(), o2 = new StackPane(), other = new StackPane();
        robot.interact(() -> {
            root.getChildren().addAll(o1, o2, other);
            MFXPopups.menu()
                .addItems(menuItem("Paste").shortcut("A").action(c1::incrementAndGet).config(it -> it.setDisable(true)))
                .get()
                .install(o1);
            MFXPopups.menu()
                .addItems(menuItem("Paste").shortcut("A").action(c2::incrementAndGet).config(it -> it.setDisable(true)))
                .get()
                .install(o2);
        });

        robot.interact(other::requestFocus);
        String err = captureErr(() -> fire(scene, KeyCode.A));
        assertEquals(0, c1.get());
        assertEquals(0, c2.get());
        assertTrue(err.isEmpty(), "No warning should be printed");
    }

    @Test
    @DisplayName("dispatch: two actions of the same owner on the focus path are ambiguous, nothing fires")
    void dispatch_ambiguousSameOwner(FxRobot robot) {
        AtomicInteger c1 = new AtomicInteger(), c2 = new AtomicInteger();
        StackPane owner = new StackPane(), leaf = new StackPane();
        robot.interact(() -> {
            owner.getChildren().add(leaf);
            root.getChildren().add(owner);
        });
        ShortcutManager.installOn(owner, action("A", c1::incrementAndGet));
        ShortcutManager.installOn(owner, action("A", c2::incrementAndGet));

        robot.interact(leaf::requestFocus);
        fire(scene, KeyCode.A);
        assertEquals(0, c1.get());
        assertEquals(0, c2.get());
    }

    @Test
    @DisplayName("dispatch: an ambiguity near the focus does not fall back to a farther owner")
    void dispatch_ambiguityStopsSearch(FxRobot robot) {
        AtomicInteger cInner1 = new AtomicInteger(), cInner2 = new AtomicInteger(), cOuter = new AtomicInteger();
        StackPane outer = new StackPane(), inner = new StackPane(), leaf = new StackPane();
        robot.interact(() -> {
            inner.getChildren().add(leaf);
            outer.getChildren().add(inner);
            root.getChildren().add(outer);
        });
        ShortcutManager.installOn(outer, action("A", cOuter::incrementAndGet));
        ShortcutManager.installOn(inner, action("A", cInner1::incrementAndGet));
        ShortcutManager.installOn(inner, action("A", cInner2::incrementAndGet));

        robot.interact(leaf::requestFocus);
        fire(scene, KeyCode.A);
        assertEquals(0, cInner1.get());
        assertEquals(0, cInner2.get());
        assertEquals(0, cOuter.get());
    }

    @Test
    @DisplayName("dispatch: disabled owners are skipped")
    void dispatch_disabledOwnerSkipped(FxRobot robot) {
        AtomicInteger c1 = new AtomicInteger(), c2 = new AtomicInteger();
        StackPane o1 = new StackPane(), o2 = new StackPane();
        robot.interact(() -> root.getChildren().addAll(o1, o2));
        ShortcutManager.installOn(o1, action("A", c1::incrementAndGet));
        ShortcutManager.installOn(o2, action("A", c2::incrementAndGet));

        robot.interact(() -> o2.setDisable(true));
        fire(scene, KeyCode.A);
        assertEquals(1, c1.get());
        assertEquals(0, c2.get());
    }

    @Test
    @DisplayName("dispatch: nothing fires when every owner is disabled")
    void dispatch_allDisabled(FxRobot robot) {
        AtomicInteger c = new AtomicInteger();
        StackPane owner = new StackPane();
        robot.interact(() -> root.getChildren().add(owner));
        ShortcutManager.installOn(owner, action("A", c::incrementAndGet));

        robot.interact(() -> owner.setDisable(true));
        fire(scene, KeyCode.A);
        assertEquals(0, c.get());
    }

    @Test
    @DisplayName("dispatch: after a node leaves the scene, the remaining shortcuts fire exactly once")
    void dispatch_noOrphanKeyMaps(FxRobot robot) {
        AtomicInteger cA = new AtomicInteger(), cB = new AtomicInteger(), cB3 = new AtomicInteger();
        StackPane o1 = new StackPane(), o2 = new StackPane(), o3 = new StackPane();
        robot.interact(() -> root.getChildren().addAll(o1, o2));
        ShortcutManager.installOn(o1, action("A", cA::incrementAndGet));
        ShortcutManager.installOn(o2, action("B", cB::incrementAndGet));

        robot.interact(() -> root.getChildren().remove(o1));
        robot.interact(() -> root.getChildren().add(o3));
        ShortcutManager.installOn(o3, action("B", cB3::incrementAndGet));

        robot.interact(o3::requestFocus);
        fire(scene, KeyCode.B);
        assertEquals(0, cB.get(), "Only the owner on the focus path should run");
        assertEquals(1, cB3.get(), "B should run exactly once");
    }

    //================================================================================
    // Install(MFXMenu)
    //================================================================================

    @Test
    @DisplayName("installFor: throws when root menu is not installed")
    void installFor_notInstalled(FxRobot robot) {
        AtomicReference<MFXMenu> menu = new AtomicReference<>();
        robot.interact(() -> menu.set(MFXPopups.menu()
            .addItems(menuItem("Item").shortcut("A").action(() -> {}))
            .get()));
        assertThrows(IllegalStateException.class, () -> ShortcutManager.installFor(menu.get()));
    }

    @Test
    @DisplayName("installFor: items without shortcut are silently skipped")
    void installFor_skipsNullShortcutItems(FxRobot robot) {
        StackPane owner = new StackPane();
        robot.interact(() -> {
            root.getChildren().add(owner);
            MFXMenu menu = MFXPopups.menu()
                .addItems(menuItem("Item").action(() -> {}))
                .get();
            assertDoesNotThrow(() -> menu.install(owner));
        });
        assertFalse(hasSceneState(scene));
    }

    @Test
    @DisplayName("installFor: shortcut items fire actions on the owner's scene")
    void installFor_firesShortcutItems(FxRobot robot) {
        AtomicInteger c = new AtomicInteger();
        StackPane owner = new StackPane();
        robot.interact(() -> {
            root.getChildren().add(owner);
            MFXPopups.menu()
                .addItems(menuItem("Item").shortcut("A").action(c::incrementAndGet))
                .get()
                .install(owner);
        });

        fire(scene, KeyCode.A);
        assertEquals(1, c.get());
    }

    @Test
    @DisplayName("installFor: only items with shortcuts are registered")
    void installFor_mixedItems(FxRobot robot) {
        AtomicInteger cA = new AtomicInteger(), cNone = new AtomicInteger();
        StackPane owner = new StackPane();
        robot.interact(() -> {
            root.getChildren().add(owner);
            MFXPopups.menu()
                .addItems(
                    menuItem("With").shortcut("A").action(cA::incrementAndGet),
                    menuItem("Without").action(cNone::incrementAndGet)
                )
                .get()
                .install(owner);
        });

        fire(scene, KeyCode.A);
        fire(scene, KeyCode.B);
        assertEquals(1, cA.get());
        assertEquals(0, cNone.get());
    }

    @Test
    @DisplayName("installFor: menus with installShortcuts(false) register nothing")
    void installFor_installShortcutsFalse(FxRobot robot) {
        AtomicInteger c = new AtomicInteger();
        StackPane owner = new StackPane();
        robot.interact(() -> {
            root.getChildren().add(owner);
            MFXPopups.menu(cfg -> cfg.installShortcuts(false))
                .addItems(menuItem("Item").shortcut("A").action(c::incrementAndGet))
                .get()
                .install(owner);
        });

        fire(scene, KeyCode.A);
        assertEquals(0, c.get());
        assertFalse(hasSceneState(scene));
    }

    @Test
    @DisplayName("installFor: uninstalling the menu removes its shortcuts")
    void installFor_menuUninstall(FxRobot robot) {
        AtomicInteger c = new AtomicInteger();
        StackPane owner = new StackPane();
        AtomicReference<MFXMenu> menu = new AtomicReference<>();
        robot.interact(() -> {
            root.getChildren().add(owner);
            menu.set(MFXPopups.menu()
                .addItems(menuItem("Item").shortcut("A").action(c::incrementAndGet))
                .get());
            menu.get().install(owner);
        });

        robot.interact(() -> menu.get().uninstall());
        fire(scene, KeyCode.A);
        assertEquals(0, c.get());
        assertFalse(hasSceneState(scene));
    }

    @Test
    @DisplayName("installFor: two menus with the same shortcut, the one nearest to the focus fires")
    void installFor_sameShortcutTwoMenus(FxRobot robot) {
        AtomicInteger cLeft = new AtomicInteger(), cRight = new AtomicInteger();
        StackPane left = new StackPane(), right = new StackPane();
        robot.interact(() -> {
            root.getChildren().addAll(left, right);
            MFXPopups.menu()
                .addItems(menuItem("New").shortcut("Ctrl+N").action(cLeft::incrementAndGet))
                .get()
                .install(left);
            assertDoesNotThrow(() -> MFXPopups.menu()
                .addItems(menuItem("New").shortcut("Ctrl+N").action(cRight::incrementAndGet))
                .get()
                .install(right));
        });

        robot.interact(left::requestFocus);
        fire(scene, KeyCode.N, KeyCode.CONTROL);
        assertEquals(1, cLeft.get());
        assertEquals(0, cRight.get());

        robot.interact(right::requestFocus);
        fire(scene, KeyCode.N, KeyCode.CONTROL);
        assertEquals(1, cLeft.get());
        assertEquals(1, cRight.get());
    }

    //================================================================================
    // Uninstall
    //================================================================================

    @Test
    @DisplayName("uninstall: all actions stop firing")
    void uninstall_stopsActions() {
        AtomicInteger c = new AtomicInteger();
        ShortcutManager.installOn(scene, action("A", c::incrementAndGet));

        ShortcutManager.uninstallFrom(scene);
        fire(scene, KeyCode.A);
        assertEquals(0, c.get());
        assertFalse(hasSceneState(scene));
    }

    @Test
    @DisplayName("uninstall: null scene does not throw")
    void uninstall_null() {
        assertDoesNotThrow(() -> ShortcutManager.uninstallFrom(null));
    }

    @Test
    @DisplayName("uninstall: unknown scene does not throw")
    void uninstall_unknownScene() {
        assertDoesNotThrow(() -> ShortcutManager.uninstallFrom(new Scene(new StackPane())));
    }

    @Test
    @DisplayName("uninstall: can reinstall same shortcut afterwards")
    void uninstall_thenReinstall() {
        AtomicInteger c = new AtomicInteger();
        ShortcutManager.installOn(scene, action("A", c::incrementAndGet));
        ShortcutManager.uninstallFrom(scene);

        ShortcutManager.installOn(scene, action("A", c::incrementAndGet));
        fire(scene, KeyCode.A);
        assertEquals(1, c.get());
    }

    @Test
    @DisplayName("uninstallFrom(Node): an action with the same shortcut but no runnable is enough to remove it")
    void uninstallFromNode_matchesByShortcut(FxRobot robot) {
        AtomicInteger c = new AtomicInteger();
        StackPane owner = new StackPane();
        robot.interact(() -> root.getChildren().add(owner));
        ShortcutManager.installOn(owner, action("A", c::incrementAndGet));

        ShortcutManager.uninstallFrom(owner, action("A", null));
        fire(scene, KeyCode.A);
        assertEquals(0, c.get());
        assertFalse(hasSceneState(scene));
    }

    @Test
    @DisplayName("uninstallFrom(Node): does not remove the same shortcut owned by another node")
    void uninstallFromNode_onlyOwnShortcuts(FxRobot robot) {
        AtomicInteger c1 = new AtomicInteger(), c2 = new AtomicInteger();
        StackPane o1 = new StackPane(), o2 = new StackPane();
        robot.interact(() -> root.getChildren().addAll(o1, o2));
        ShortcutManager.installOn(o2, action("A", c2::incrementAndGet));
        ShortcutManager.installOn(o1, action("A", c1::incrementAndGet));

        ShortcutManager.uninstallFrom(o1, action("A", null));
        fire(scene, KeyCode.A);
        assertEquals(0, c1.get());
        assertEquals(1, c2.get());
    }

    @Test
    @DisplayName("uninstallFrom(Node): shortcuts do not come back when the node changes scene")
    void uninstallFromNode_noReinstallOnReattach(FxRobot robot) {
        AtomicInteger c = new AtomicInteger();
        StackPane owner = new StackPane();
        robot.interact(() -> root.getChildren().add(owner));
        ShortcutManager.installOn(owner, action("A", c::incrementAndGet));
        ShortcutManager.uninstallFrom(owner, action("A", null));

        robot.interact(() -> root.getChildren().remove(owner));
        robot.interact(() -> root.getChildren().add(owner));
        fire(scene, KeyCode.A);
        assertEquals(0, c.get());
    }

    @Test
    @DisplayName("uninstallFrom(Node): works on a node that is not in a scene")
    void uninstallFromNode_detached(FxRobot robot) {
        AtomicInteger c = new AtomicInteger();
        StackPane owner = new StackPane();
        ShortcutManager.installOn(owner, action("A", c::incrementAndGet));
        ShortcutManager.uninstallFrom(owner, action("A", null));

        robot.interact(() -> root.getChildren().add(owner));
        fire(scene, KeyCode.A);
        assertEquals(0, c.get());
    }

    @Test
    @DisplayName("uninstall: the scene state is removed when the last owner leaves")
    void uninstall_lastOwnerLeavesCleansScene(FxRobot robot) {
        StackPane owner = new StackPane();
        robot.interact(() -> root.getChildren().add(owner));
        ShortcutManager.installOn(owner, action("A", () -> {}));
        assertTrue(hasSceneState(scene));

        robot.interact(() -> root.getChildren().remove(owner));
        assertFalse(hasSceneState(scene));
    }

    //================================================================================
    // Memory Management
    //================================================================================

    @Test
    @DisplayName("Memory: a scene with shortcuts can be collected")
    void memory_sceneCollected() throws Exception {
        Scene local = new Scene(new StackPane(), 100, 100);
        ShortcutManager.installOn(local, action("A", () -> {}));
        WeakReference<Scene> ref = new WeakReference<>(local);

        local = null;
        awaitGC(ref);
        assertNull(ref.get(), "The scene should have been collected");
    }

    @Test
    @DisplayName("Memory: node-installed shortcut does not prevent scene from being collected")
    void memory_nodeInstallDoesNotRetainScene() throws Exception {
        StackPane localRoot = new StackPane();
        Scene local = new Scene(localRoot, 100, 100);
        ShortcutManager.installOn(localRoot, action("A", () -> {}));
        WeakReference<Scene> ref = new WeakReference<>(local);

        local.setRoot(new Region());
        local = null;
        localRoot = null;
        awaitGC(ref);
        assertNull(ref.get(), "The scene should have been collected");
    }

    @Test
    @Disabled("JavaFX or TestFX keep the last mouse events targeting the owner")
    @DisplayName("Memory: an owner removed from the scene can be collected")
    void memory_ownerCollected(FxRobot robot) throws Exception {
        AtomicReference<WeakReference<Node>> ref = new AtomicReference<>();
        robot.interact(() -> {
            StackPane owner = new StackPane();
            owner.setMouseTransparent(true);
            root.getChildren().add(owner);
            ShortcutManager.installOn(owner, action("A", () -> {}));
            ref.set(new WeakReference<>(owner));
        });

        robot.interact(() -> root.getChildren().clear());
        awaitGC(ref.get());
        assertNull(ref.get().get(), "The owner should have been collected");
    }

    //================================================================================
    // Helpers
    //================================================================================

    private static void fire(EventTarget target, KeyCode code, KeyCode... modifiers) {
        Set<KeyCode> mods = Set.of(modifiers);
        KeyEvent e = new KeyEvent(
            KeyEvent.KEY_PRESSED,
            code.getName(), code.getName(),
            code,
            mods.contains(KeyCode.SHIFT),
            mods.contains(KeyCode.CONTROL),
            mods.contains(KeyCode.ALT),
            mods.contains(KeyCode.META)
        );
        Event.fireEvent(target, e);
    }

    private static boolean hasSceneState(Scene scene) {
        return scene.getProperties().containsKey(SCENE_STATE_KEY);
    }

    private static String captureErr(Runnable runnable) {
        PrintStream original = System.err;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setErr(new PrintStream(buffer, true));
        try {
            runnable.run();
        } finally {
            System.setErr(original);
        }
        return buffer.toString();
    }

    /// Hints GC in a short loop until the referent is collected or the attempt limit is reached.
    private static void awaitGC(WeakReference<?> ref) throws InterruptedException {
        for (int i = 0; i < 50 && ref.get() != null; i++) {
            System.gc();
            Thread.sleep(100);
        }
    }
}
