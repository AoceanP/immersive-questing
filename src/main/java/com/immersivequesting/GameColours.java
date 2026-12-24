/*
 * Copyright (c) 2026, AoceanP <https://github.com/AoceanP>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.immersivequesting;

/** Turns the game's own colour numbers into red, green and blue. */
final class GameColours
{
	/** Where the hue starts in the number. */
	static final int HUE_SHIFT = 10;
	/** The biggest hue. */
	static final int HUE_MASK = 63;
	/** Where the saturation starts in the number. */
	static final int SATURATION_SHIFT = 7;
	/** The biggest saturation. */
	static final int SATURATION_MASK = 7;
	/** The biggest lightness. */
	static final int LIGHTNESS_MASK = 127;
	/** The game counts from the middle of each step of hue and saturation. */
	static final double HALF_STEP = 0.5;
	/** How many parts the circle of hues has. */
	static final double HUE_PARTS = 6;
	/** How bright the game's darkest setting but one is. */
	static final double BRIGHTNESS_POWER = 0.8;
	/** How many shades red, green and blue have. */
	static final double SHADE_COUNT = 256;

	/** Not used. */
	private GameColours()
	{
	}

	/** The colour as 0xRRGGBB. */
	static int rgb(int number)
	{
		double hue = ((number >> HUE_SHIFT & HUE_MASK) + HALF_STEP) / (HUE_MASK + 1);
		double saturation = ((number >> SATURATION_SHIFT & SATURATION_MASK) + HALF_STEP) / (SATURATION_MASK + 1);
		double lightness = (number & LIGHTNESS_MASK) / (LIGHTNESS_MASK + 1.0);
		double strength = (1 - Math.abs(2 * lightness - 1)) * saturation;
		double base = lightness - strength / 2;
		int red = shade(base + strength * share(hue));
		int green = shade(base + strength * share(hue - 1.0 / 3));
		int blue = shade(base + strength * share(hue + 1.0 / 3));
		return red << 16 | green << 8 | blue;
	}

	/** How much of a colour is in a hue that's this far from it round the circle. */
	private static double share(double away)
	{
		double part = Math.abs(away - Math.rint(away)) * HUE_PARTS;
		return Math.max(0, Math.min(1, 2 - part));
	}

	/** One of red, green and blue, as bright as the game shows it. */
	private static int shade(double strength)
	{
		double whole = Math.floor(Math.max(0, strength) * SHADE_COUNT) / SHADE_COUNT;
		return (int) Math.min(SHADE_COUNT - 1, Math.pow(whole, BRIGHTNESS_POWER) * SHADE_COUNT);
	}
}
