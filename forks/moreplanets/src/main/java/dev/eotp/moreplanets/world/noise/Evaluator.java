/*
 * Copyright (c) 2023 Team Galacticraft
 *
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package dev.eotp.moreplanets.world.noise;

public interface Evaluator
{

    double evalNoise(double x);

    double evalNoise(double x, double y);

    double evalNoise(double x, double y, double z);
}
