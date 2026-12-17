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

package org.geysermc.rainbow;

import net.minecraft.util.ProblemReporter;
import org.geysermc.rainbow.util.RainbowProblemReporter;

public final class ProblemCounter implements ProblemReporter {
    private final ProblemCounter origin;
    private final ProblemReporter delegate;
    private int problemsSeen = 0;

    private ProblemCounter(ProblemCounter origin, ProblemReporter delegate) {
        this.origin = origin;
        this.delegate = delegate;
    }

    public ProblemCounter(ProblemReporter delegate) {
        this.origin = this;
        this.delegate = delegate;
    }

    @Override
    public ProblemCounter forChild(PathElement path) {
        return new ProblemCounter(origin, delegate.forChild(path));
    }

    @Override
    public void report(Problem problem) {
        if (((RainbowProblemReporter.Problem) problem).rainbow$type() != RainbowProblemReporter.Problem.Type.INFO) {
            origin.problemsSeen++;
        }
        delegate.report(problem);
    }

    @Deprecated(forRemoval = true)
    public void reportSuccess(Problem notAProblem) {
        delegate.report(notAProblem);
    }

    public int problemsSeen() {
        return problemsSeen;
    }
}
