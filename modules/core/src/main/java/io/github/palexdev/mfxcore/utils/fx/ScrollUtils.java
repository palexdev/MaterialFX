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

package io.github.palexdev.mfxcore.utils.fx;

import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

import javafx.animation.*;
import javafx.animation.Animation.Status;
import javafx.event.EventHandler;
import javafx.geometry.Bounds;
import javafx.scene.control.Control;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.util.Duration;

/// Utility class for JavaFX's ScrollPanes.
public class ScrollUtils {
    private static final Interpolator INTERPOLATOR_V1 = Interpolator.SPLINE(0.25, 0.1, 0.25, 1);

    public enum ScrollDirection {
        UP(-1), RIGHT(1), DOWN(1), LEFT(-1);

        final int intDirection;

        ScrollDirection(int intDirection) {
            this.intDirection = intDirection;
        }

        public int intDirection() {
            return intDirection;
        }
    }

    private static final double GESTURE_PIXELS_PER_STEP = 10;

    private ScrollUtils() {
    }

    /// Determines if the given ScrollEvent comes from a trackpad.
    ///
    /// JavaFX doesn't say which device produced a scroll, but some platforms deliver trackpad scrolls as touch gestures.
    /// Such events have touch points, or are the inertia that follows them, and unlike the ones of a touch screen they
    /// are not direct. Only macOS does this. Windows and Linux deliver touchpad scrolls like mouse wheel scrolls, so there
    /// this method returns `false`.
    ///
    /// @see ScrollEvent#getTouchCount()
    /// @see ScrollEvent#isInertia()
    /// @see ScrollEvent#isDirect()
    public static boolean isTrackPad(ScrollEvent event) {
        return isGesture(event) && !event.isDirect();
    }

    /// Determines the scroll direction of the given ScrollEvent.
    ///
    /// Although this method works fine, it is not very accurate.
    /// In JavaFX there's no concept of scroll direction, if you try to scroll with a trackpad
    /// you'll notice that you can scroll in both directions at the same time, both deltaX and deltaY won't be 0.
    ///
    /// For this method to work we assume that this behavior is not possible.
    ///
    /// If deltaY is 0 we return LEFT or RIGHT depending on deltaX (respectively if lesser or greater than 0).
    ///
    /// Else we return DOWN or UP depending on deltaY (respectively if lesser or greater than 0).
    ///
    /// @see ScrollEvent#getDeltaX()
    /// @see ScrollEvent#getDeltaY()
    public static ScrollDirection determineScrollDirection(ScrollEvent event) {
        double deltaX = event.getDeltaX();
        double deltaY = event.getDeltaY();

        if (deltaY == 0.0) {
            return deltaX < 0 ? ScrollDirection.LEFT : ScrollDirection.RIGHT;
        } else {
            return deltaY < 0 ? ScrollDirection.DOWN : ScrollDirection.UP;
        }
    }

    //================================================================================
    // ScrollPanes
    //================================================================================

    /// Adds a smooth scrolling effect to the given scroll pane, calls [#addSmoothScrolling(ScrollPane,double)] with a
    /// default speed value of 1.
    public static void addSmoothScrolling(ScrollPane scrollPane) {
        addSmoothScrolling(scrollPane, 1);
    }

    /// Adds a smooth scrolling effect to the given scroll pane with the given scroll speed.
    /// Calls [#addSmoothScrolling(ScrollPane,double,double)] with a default `trackPadAdjustment` of 7.
    public static void addSmoothScrolling(ScrollPane scrollPane, double speed) {
        addSmoothScrolling(scrollPane, speed, 7);
    }

    /// Adds a smooth scrolling effect to the given scroll pane with the given scroll speed and the given `trackPadAdjustment`.
    ///
    /// The trackPadAdjustment is a value used to slow down the scrolling if a trackpad is used.
    /// This is kind of a workaround and it's not perfect, but at least it's way better than before.
    /// The default value is 7, tested up to 10, further values can cause scrolling misbehavior.
    public static void addSmoothScrolling(ScrollPane scrollPane, double speed, double trackPadAdjustment) {
        smoothScroll(scrollPane, speed, trackPadAdjustment);
    }

    private static void smoothScroll(ScrollPane scrollPane, double speed, double trackPadAdjustment) {
        final double[] frictions = {0.99, 0.1, 0.05, 0.04, 0.03, 0.02, 0.01, 0.04, 0.01, 0.008, 0.008, 0.008, 0.008, 0.0006, 0.0005, 0.00003, 0.00001};
        final double[] derivatives = new double[frictions.length];
        AtomicReference<Double> atomicSpeed = new AtomicReference<>(speed);

        Timeline timeline = new Timeline();
        AtomicReference<ScrollDirection> scrollDirection = new AtomicReference<>();
        final EventHandler<MouseEvent> mouseHandler = event -> timeline.stop();
        final EventHandler<ScrollEvent> scrollHandler = event -> {
            if (event.getEventType() == ScrollEvent.SCROLL) {
                scrollDirection.set(determineScrollDirection(event));
                boolean gesture = isGesture(event);
                if (gesture) {
                    atomicSpeed.set(speed / trackPadAdjustment);
                } else {
                    atomicSpeed.set(speed);
                }
                derivatives[0] += scrollDirection.get().intDirection * atomicSpeed.get() * scrollSteps(event, scrollDirection.get(), gesture);
                if (timeline.getStatus() == Status.STOPPED) {
                    timeline.play();
                }
                event.consume();
            }
        };
        if (scrollPane.getContent().getParent() != null) {
            scrollPane.getContent().getParent().addEventHandler(MouseEvent.MOUSE_PRESSED, mouseHandler);
            scrollPane.getContent().getParent().addEventHandler(ScrollEvent.ANY, scrollHandler);
        }
        scrollPane.getContent().parentProperty().addListener((observable, oldValue, newValue) -> {
            if (oldValue != null) {
                oldValue.removeEventHandler(MouseEvent.MOUSE_PRESSED, mouseHandler);
                oldValue.removeEventHandler(ScrollEvent.ANY, scrollHandler);
            }
            if (newValue != null) {
                newValue.addEventHandler(MouseEvent.MOUSE_PRESSED, mouseHandler);
                newValue.addEventHandler(ScrollEvent.ANY, scrollHandler);
            }
        });

        timeline.getKeyFrames().add(new KeyFrame(Duration.millis(3), event -> {
            for (int i = 0; i < derivatives.length; i++) {
                derivatives[i] *= frictions[i];
            }
            for (int i = 1; i < derivatives.length; i++) {
                derivatives[i] += derivatives[i - 1];
            }

            double dy = derivatives[derivatives.length - 1];
            Function<Bounds, Double> sizeFunction = (scrollDirection.get() == ScrollDirection.UP || scrollDirection.get() == ScrollDirection.DOWN) ? Bounds::getHeight : Bounds::getWidth;
            double size = sizeFunction.apply(scrollPane.getContent().getLayoutBounds());
            double value;
            switch (scrollDirection.get()) {
                case LEFT:
                case RIGHT:
                    value = Math.min(Math.max(scrollPane.hvalueProperty().get() + dy / size, 0), 1);
                    scrollPane.hvalueProperty().set(value);
                    break;
                case UP:
                case DOWN:
                    value = Math.min(Math.max(scrollPane.vvalueProperty().get() + dy / size, 0), 1);
                    scrollPane.vvalueProperty().set(value);
                    break;
            }

            if (Math.abs(dy) < 0.001) {
                timeline.stop();
            }
        }));
        timeline.setCycleCount(Animation.INDEFINITE);
    }

    private static boolean isGesture(ScrollEvent event) {
        return event.getTouchCount() > 0 || event.isInertia();
    }

    private static double scrollSteps(ScrollEvent event, ScrollDirection direction, boolean gesture) {
        boolean vertical = direction == ScrollDirection.UP || direction == ScrollDirection.DOWN;
        double delta = Math.abs(vertical ? event.getDeltaY() : event.getDeltaX());
        if (gesture) return delta / GESTURE_PIXELS_PER_STEP;
        double multiplier = vertical ? event.getMultiplierY() : event.getMultiplierX();
        return (multiplier > 0) ? delta / multiplier : 1;
    }

    /// Adds a fade in and out effect to the given scroll pane's scroll bars, calls [#animateScrollBars(ScrollPane,double)]
    /// with a default fadeSpeedMillis value of 500.
    public static void animateScrollBars(ScrollPane scrollPane) {
        animateScrollBars(scrollPane, 500);
    }

    /// Adds a fade in and out effect to the given scroll pane's scroll bars, calls [#animateScrollBars(ScrollPane,double,double)]
    /// with a default fadeSpeedMillis value of 500 and a default hideAfterMillis value of 800.
    public static void animateScrollBars(ScrollPane scrollPane, double fadeSpeedMillis) {
        animateScrollBars(scrollPane, fadeSpeedMillis, 800);
    }

    /// Adds a fade in and out effect to the given scroll pane's scroll bar with the given fadeSpeedMillis and hideAfterMillis values.
    ///
    /// @see NodeUtils#waitForSkin(Control, Runnable, boolean, boolean)
    public static void animateScrollBars(ScrollPane scrollPane, double fadeSpeedMillis, double hideAfterMillis) {
        NodeUtils.waitForSkin(scrollPane, () -> {
            Set<ScrollBar> scrollBars = scrollPane.lookupAll(".scroll-bar").stream()
                .filter(node -> node instanceof ScrollBar)
                .map(node -> (ScrollBar) node)
                .collect(Collectors.toSet());
            scrollBars.forEach(scrollBar -> {
                scrollBar.setOpacity(0.0);
                scrollPane.hoverProperty().addListener((observable, oldValue, newValue) -> {
                    if (!scrollBar.isVisible()) {
                        return;
                    }

                    if (newValue) {
                        Timeline t = new Timeline(
                            new KeyFrame(Duration.ZERO, new KeyValue(scrollBar.opacityProperty(), 0, INTERPOLATOR_V1)),
                            new KeyFrame(Duration.millis(fadeSpeedMillis), new KeyValue(scrollBar.opacityProperty(), 1.0, INTERPOLATOR_V1))
                        );
                        t.play();
                    } else {
                        Timeline t = new Timeline(
                            new KeyFrame(Duration.ZERO, new KeyValue(scrollBar.opacityProperty(), 1.0, INTERPOLATOR_V1)),
                            new KeyFrame(Duration.millis(fadeSpeedMillis), new KeyValue(scrollBar.opacityProperty(), 0.0, INTERPOLATOR_V1))
                        );
                        PauseTransition pt = new PauseTransition(Duration.millis(hideAfterMillis));
                        pt.setOnFinished(e -> t.play());
                        pt.play();
                    }
                });
            });
        }, true, true);
    }
}
