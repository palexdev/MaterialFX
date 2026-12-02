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

package io.github.palexdev.mfxcomponents.behaviors;

import io.github.palexdev.mfxcomponents.controls.MFXSearchBar;
import io.github.palexdev.mfxcore.controls.MFXBehavior;
import io.github.palexdev.mfxeffects.animations.Animations.PauseBuilder;
import javafx.animation.PauseTransition;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.util.Duration;

import static io.github.palexdev.mfxcore.input.WhenEvent.intercept;
import static io.github.palexdev.mfxcore.observables.When.observe;

/// Default behavior for [MFXSearchBar]. Decides when the query is updated, while [MFXSearchBar#search()] does the
/// update itself.
///
/// Every change to the text restarts a [PauseTransition] whose duration is bound to
/// [MFXSearchBar#searchDelayProperty()], and the query is updated when it finishes. With a negative delay the
/// transition is not started at all, so the automatic search is disabled. Pressing Enter updates the query
/// immediately. A pending update that runs after Enter writes the same text again, which doesn't notify anything.
public class MFXSearchBarBehavior extends MFXBehavior<MFXSearchBar> {

    //================================================================================
    // Properties
    //================================================================================

    private final PauseTransition delay;

    //================================================================================
    // Constructors
    //================================================================================

    public MFXSearchBarBehavior(MFXSearchBar bar) {
        super(bar);
        delay = PauseBuilder.build()
            .setOnFinished(_ -> bar.search())
            .getAnimation();
        delay.durationProperty().bind(bar.searchDelayProperty().map(d ->
            Duration.millis(Math.max(0.0, d.doubleValue()))));
    }

    //================================================================================
    // Overridden Methods
    //================================================================================

    @Override
    protected void install() {
        MFXSearchBar bar = getNode();
        listen(
            observe(() -> {
                if (bar.getSearchDelay() >= 0) delay.playFromStart();
            }, bar.textProperty())
        );
        onInput(intercept(bar, KeyEvent.KEY_PRESSED).handle(this::keyPressed));
    }

    @Override
    public void keyPressed(KeyEvent e, Runnable callback) {
        if (e.getCode() == KeyCode.ENTER) getNode().search();
        super.keyPressed(e, callback);
    }

    @Override
    public void dispose() {
        delay.stop();
        delay.durationProperty().unbind();
        super.dispose();
    }
}
