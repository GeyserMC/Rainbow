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

package org.geysermc.rainbow.mixin.util;

import net.minecraft.util.ProblemReporter;
import org.geysermc.rainbow.util.RainbowProblemReporter;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ProblemReporter.class)
public interface ProblemReporterMixin extends RainbowProblemReporter {

    @Shadow
    void report(ProblemReporter.Problem problem);

    @Override
    default void rainbow$reportInfo(final Problem.Info info) {
        report(info);
    }

    @Mixin(ProblemReporter.Problem.class)
    interface ProblemMixin extends RainbowProblemReporter.Problem {

        @Shadow
        String description();

        @Override
        default @Nullable Type rainbow$type() {
            return null;
        }

        @Inject(method = "descriptionWithLevel", at = @At("HEAD"), cancellable = true)
        default void implementInfoLevel(CallbackInfoReturnable<String> callbackInfoReturnable) {
            if (rainbow$type() == Type.INFO) {
                callbackInfoReturnable.setReturnValue("[Info] " + description());
            }
        }
    }
}
