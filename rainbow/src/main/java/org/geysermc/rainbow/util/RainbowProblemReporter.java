/*
 * Copyright (c) 2026 GeyserMC. https://geysermc.org
 *
 * This file is part of Rainbow.
 *
 * Rainbow is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, either
 * version 3 of the License, or (at your option) any later version.
 *
 * Rainbow is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR
 * PURPOSE. See the GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License along with
 * Rainbow. If not, see <https://www.gnu.org/licenses/>.
 */

package org.geysermc.rainbow.util;

import net.minecraft.util.ProblemReporter;
import org.jspecify.annotations.Nullable;

public interface RainbowProblemReporter {

    default void rainbow$reportInfo(final Problem.Info info) {}

    interface Problem {

        /// @return {@code null} for vanilla problems
        @Nullable Type rainbow$type();

        enum Type {
            INFO,
            WARNING,
            ERROR
        }

        @FunctionalInterface
        interface Info extends ProblemReporter.Problem, Problem {

            @Override
            default Type rainbow$type() {
                return Type.INFO;
            }

            @Override
            default boolean isError() {
                return false;
            }
        }
    }
}
