/*
 * Copyright (c) 2023 Team Galacticraft
 *
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package dev.eotp.moreplanets.world.noise;

public abstract class NoiseModule
{

    public double freqX = 1.0D;
    public double freqY = 1.0D;
    public double freqZ = 1.0D;
    public double ampl = 1.0D;

    public void setFrequencyAll(double frequency)
    {
        this.freqX = frequency;
        this.freqY = frequency;
        this.freqZ = frequency;
    }

    @Deprecated
    public float frequencyX = 1;
    @Deprecated
    public float frequencyY = 1;
    @Deprecated
    public float frequencyZ = 1;
    @Deprecated
    public float amplitude = 1;

    @Deprecated
    public float getNoise(float i)
    {
        return i;
    }

    @Deprecated
    public float getNoise(float i, float j)
    {
        return i;
    }

    @Deprecated
    public float getNoise(float i, float j, float k)
    {
        return i;
    }

    @Deprecated
    public void setFrequency(float frequency)
    {
        this.frequencyX = frequency;
        this.frequencyY = frequency;
        this.frequencyZ = frequency;
    }
}
