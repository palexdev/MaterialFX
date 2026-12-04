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

package io.github.palexdev.mfxcore.base;

import java.util.ArrayList;
import java.util.Collections;

import javafx.scene.Node;

/// Public API for every action that should be disposed once it's not necessary anymore
public interface Disposable {

    /// Disposes this action.
    void dispose();

    /// A convenience class to manage a list of disposables <br >
    /// Disposes everything on clean!
    class Disposables extends ArrayList<Disposable> {
        @Override
        public void clear() {
            forEach(Disposable::dispose);
            super.clear();
        }
    }

    /// A [Disposable] bound to a [Node]: typically, the result of an operation that sets up some behavior on a node and
    /// must be able to tear it down later. It gives access to the node and, when disposed, undoes what was set up.
    interface DisposableNode<N extends Node> extends Disposable {

        N getNode();

        /// Wraps this disposable in a new one that also runs the given action after this has been disposed. The returned
        /// instance is bound to the same node.
        default DisposableNode<N> onDispose(Runnable onDispose) {
            return new DisposableNode<>() {
                @Override
                public N getNode() {
                    return DisposableNode.this.getNode();
                }

                @Override
                public void dispose() {
                    DisposableNode.this.dispose();
                    onDispose.run();
                }
            };
        }

        /// Creates a [DisposableNode] for the given node that, when disposed, disposes all the given disposables, in
        /// order. They are kept in a [Disposables] list.
        ///
        /// If your tear down logic is complex or doesn't involve objects that are [Disposable] you can use [#onDispose(Runnable)].
        static <N extends Node> DisposableNode<N> wrap(N node, Disposable... disposables) {
            return new DisposableNode<>() {
                final Disposables list = new Disposables();

                {
                    Collections.addAll(list, disposables);
                }

                @Override
                public N getNode() {
                    return node;
                }

                @Override
                public void dispose() {
                    list.clear();
                }
            };
        }
    }
}
