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
import java.util.stream.Stream;

import io.github.palexdev.mfxcomponents.controls.MFXCheckbox;
import io.github.palexdev.mfxcore.enums.SelectionMode;
import io.github.palexdev.mfxcore.selection.SelectionGroup;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.framework.junit5.ApplicationExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
@TestMethodOrder(MethodOrderer.DisplayName.class)
class MFXCheckboxGroupTest {

    @Test
    @DisplayName("1. SINGLE: selecting another checkbox replaces the selection")
    void single_selectingAnotherReplacesSelection() {
        List<MFXCheckbox> boxes = checkboxes();
        SelectionGroup sg = new SelectionGroup(SelectionMode.SINGLE);
        sg.addAll(boxes);

        boxes.getFirst().toggle();
        assertTrue(boxes.get(0).isSelected());
        assertEquals(List.of(boxes.get(0)), sg.getSelectionList());

        boxes.get(1).toggle();
        assertFalse(boxes.get(0).isSelected());
        assertTrue(boxes.get(1).isSelected());
        assertEquals(List.of(boxes.get(1)), sg.getSelectionList());
    }

    @Test
    @DisplayName("2. SINGLE with atLeastOne: replacement is allowed, deselecting the only selected is blocked")
    void singleAtLeastOne_replacesAndBlocksDeselection() {
        List<MFXCheckbox> boxes = checkboxes();
        SelectionGroup sg = new SelectionGroup(SelectionMode.SINGLE, true);
        sg.addAll(boxes);
        assertTrue(boxes.get(0).isSelected());

        boxes.get(1).toggle();
        assertFalse(boxes.get(0).isSelected());
        assertTrue(boxes.get(1).isSelected());
        assertEquals(List.of(boxes.get(1)), sg.getSelectionList());

        boxes.get(1).toggle();
        assertTrue(boxes.get(1).isSelected());
        assertEquals(List.of(boxes.get(1)), sg.getSelectionList());
    }

    @Test
    @DisplayName("3. MULTIPLE: the group's selection follows the checkboxes")
    void multiple_selectionFollowsCheckboxes() {
        List<MFXCheckbox> boxes = checkboxes();
        SelectionGroup sg = new SelectionGroup(SelectionMode.MULTIPLE);
        sg.addAll(boxes);

        boxes.get(0).toggle();
        boxes.get(2).setSelected(true);
        assertEquals(2, sg.selectionSize());
        assertEquals(List.of(boxes.get(0), boxes.get(2)), sg.getSelectionList());

        boxes.get(0).toggle();
        assertFalse(boxes.get(0).isSelected());
        assertEquals(1, sg.selectionSize());
        assertEquals(List.of(boxes.get(2)), sg.getSelectionList());
    }

    private static List<MFXCheckbox> checkboxes() {
        return Stream.of("A", "B", "C").map(MFXCheckbox::new).toList();
    }
}
