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

import java.util.List;

import io.github.palexdev.mfxcomponents.controls.MFXNavigationRail;
import io.github.palexdev.mfxcomponents.controls.MFXNavigationRail.MFXNavigationRailItem;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.VPos;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.util.WaitForAsyncUtils;

import static io.github.palexdev.mfxcomponents.controls.MFXNavigationRail.FILL_SPACE;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
@TestMethodOrder(MethodOrderer.DisplayName.class)
class MFXNavigationRailLayoutTest {
    private static final double ITEM_HEIGHT = 50.0;
    private static final double SPACING = 10.0;
    private static final double RAIL_WIDTH = 96.0;

    private MFXNavigationRail rail;
    private List<MFXNavigationRailItem> items;

    @BeforeEach
    void setUp() {
        // FIXME will be fixed in next LibreFX release (27.4)
        Application.setUserAgentStylesheet(Application.STYLESHEET_MODENA);
        WaitForAsyncUtils.waitForFxEvents();
        rail = new MFXNavigationRail(item("A"), item("B"), item("C"), item("D"));
        rail.setPadding(Insets.EMPTY);
        rail.setSpacing(SPACING);
        items = rail.getItems();
        new Scene(new Group(rail));
        rail.applyCss();
    }

    @Test
    @DisplayName("01. Without gaps the items are separated by the spacing")
    void noGaps() {
        layout(400.0);
        assertYs(0, 60, 120, 180);
    }

    @Test
    @DisplayName("02. A fixed gap replaces the spacing before its item only")
    void fixedGap() {
        MFXNavigationRail.setGapBefore(items.get(2), 30.0);
        layout(400.0);
        assertYs(0, 60, 140, 200);
    }

    @Test
    @DisplayName("03. A gap on the first item has no effect")
    void firstItemGap() {
        MFXNavigationRail.setGapBefore(items.getFirst(), 30.0);
        layout(400.0);
        assertYs(0, 60, 120, 180);
    }

    @Test
    @DisplayName("04. FILL_SPACE on the last item pushes it to the bottom")
    void fillLast() {
        MFXNavigationRail.setGapBefore(items.getLast(), FILL_SPACE);
        layout(400.0);
        assertYs(0, 60, 120, 350);
    }

    @Test
    @DisplayName("05. Several FILL_SPACE gaps share the free height equally")
    void fillShared() {
        MFXNavigationRail.setGapBefore(items.get(1), FILL_SPACE);
        MFXNavigationRail.setGapBefore(items.get(3), FILL_SPACE);
        layout(400.0);
        assertYs(0, 145, 205, 350);
    }

    @Test
    @DisplayName("06. With FILL_SPACE the alignment has no effect")
    void fillIgnoresAlignment() {
        MFXNavigationRail.setGapBefore(items.getLast(), FILL_SPACE);
        for (VPos pos : VPos.values()) {
            rail.setAlignment(pos);
            layout(400.0);
            assertYs(0, 60, 120, 350);
        }
    }

    @Test
    @DisplayName("07. On a rail too short for its items, FILL_SPACE falls back to the spacing")
    void fillTooShort() {
        MFXNavigationRail.setGapBefore(items.getLast(), FILL_SPACE);
        layout(150.0);
        assertYs(0, 60, 120, 180);
    }

    @Test
    @DisplayName("08. The pref height counts fixed gaps, and FILL_SPACE as the spacing")
    void prefHeight() {
        MFXNavigationRail.setGapBefore(items.get(2), 30.0);
        MFXNavigationRail.setGapBefore(items.get(3), FILL_SPACE);
        assertEquals(250.0, rail.prefHeight(-1));
    }

    @Test
    @DisplayName("09. With a header, the free height is measured below the header gap")
    void fillWithHeader() {
        Region header = new Region();
        header.setPrefHeight(40.0);
        rail.setHeader(header);
        rail.setHeaderGap(20.0);
        rail.applyCss();
        MFXNavigationRail.setGapBefore(items.getLast(), FILL_SPACE);
        layout(400.0);
        assertYs(60, 120, 180, 350);
    }

    @Test
    @DisplayName("10. Setting a gap on a laid out rail requests a new layout")
    void gapRequestsLayout() {
        layout(400.0);
        MFXNavigationRail.setGapBefore(items.getLast(), FILL_SPACE);
        assertTrue(rail.isNeedsLayout());
        rail.layout();
        assertYs(0, 60, 120, 350);
    }

    @Test
    @DisplayName("11. Fractional portions keep the items on whole pixels and the last one at the bottom")
    void fillRounding() {
        MFXNavigationRail.setGapBefore(items.get(1), FILL_SPACE);
        MFXNavigationRail.setGapBefore(items.get(2), FILL_SPACE);
        MFXNavigationRail.setGapBefore(items.get(3), FILL_SPACE);
        layout(331.0);
        for (MFXNavigationRailItem item : items) {
            assertEquals(Math.rint(item.getLayoutY()), item.getLayoutY());
        }
        MFXNavigationRailItem last = items.getLast();
        assertEquals(331.0, last.getLayoutY() + last.getHeight(), 0.5);
    }

    private static MFXNavigationRailItem item(String text) {
        MFXNavigationRailItem item = new MFXNavigationRailItem(text);
        item.setPrefHeight(ITEM_HEIGHT);
        return item;
    }

    private void layout(double height) {
        rail.resize(RAIL_WIDTH, height);
        rail.requestLayout();
        rail.layout();
    }

    private void assertYs(double... expected) {
        double[] actual = items.stream().mapToDouble(MFXNavigationRailItem::getLayoutY).toArray();
        assertArrayEquals(expected, actual);
    }
}
