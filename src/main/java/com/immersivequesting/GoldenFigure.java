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

import com.immersivequesting.kit.core.Checks;
import com.immersivequesting.kit.paint.Colours;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The star of a story turned to light, for the last firework: its picture, and spots along its edge for sparks. */
final class GoldenFigure
{
	/** How many sparks draw its edge. */
	static final int SPARK_COUNT = 80;
	/** Pixels more solid than this belong to the model. */
	static final int SOLID_ALPHA = 100;
	/** For a see-through model, such as a ghost, it's this share of its usual pixel instead. */
	static final double GHOST_SHARE = 0.5;
	/** How solid a pixel can be. */
	static final int FULL_ALPHA = 255;
	/** Where a pixel keeps how solid it is. */
	private static final int ALPHA_SHIFT = 24;
	/** How much red and green count for brightness. Blue counts for the rest. */
	static final double WARM_SHARE = 0.4;
	/** How much blue counts for brightness. */
	static final double BLUE_SHARE = 0.2;
	/** Darker than this it glows in a deeper shade, brighter than this it turns white. */
	static final double MIDDLE_TONE = 0.45;
	/** How deep the darkest shade is. */
	static final double DEEP_SHADE = 0.5;
	/** How fast the brightest parts turn white. */
	static final double WHITE_RATE = 1.5;

	/** The picture in light. */
	final Picture picture;
	/** The middle of the model in the picture, in pixels. */
	final double middleX;
	/** The middle of the model in the picture, in pixels. */
	final double middleY;
	/** The model's longest side in the picture, in pixels. */
	final double span;
	/** Spots on its edge, from -1 to 1 across and up. */
	final List<Vec> edge = new ArrayList<>();

	/** Turns a picture to light. */
	GoldenFigure(Figure figure, int rgb)
	{
		BufferedImage from = Checks.notNull(figure, "figure").picture.full();
		int wide = from.getWidth();
		int high = from.getHeight();
		int[] pixels = from.getRGB(0, 0, wide, high, null, 0, wide);
		int usual = usualAlpha(pixels);
		int least = (int) Math.min(SOLID_ALPHA, usual * GHOST_SHARE);
		int left = wide;
		int right = 0;
		int top = high;
		int bottom = 0;
		double brightest = 1;
		List<int[]> outline = new ArrayList<>();
		for (int i = 0; i < pixels.length; i++)
		{
			int x = i % wide;
			int y = i / wide;
			if (!solid(pixels, wide, least, x, y))
			{
				continue;
			}
			left = Math.min(left, x);
			right = Math.max(right, x);
			top = Math.min(top, y);
			bottom = Math.max(bottom, y);
			brightest = Math.max(brightest, brightness(pixels[i]));
			if (!(solid(pixels, wide, least, x - 1, y) && solid(pixels, wide, least, x + 1, y)
				&& solid(pixels, wide, least, x, y - 1) && solid(pixels, wide, least, x, y + 1)))
			{
				outline.add(spot(x, y));
			}
		}
		for (int i = 0; i < pixels.length; i++)
		{
			int alpha = Math.min(FULL_ALPHA, (pixels[i] >>> ALPHA_SHIFT) * FULL_ALPHA / usual);
			pixels[i] = alpha << ALPHA_SHIFT | tone(brightness(pixels[i]) / brightest, rgb);
		}
		BufferedImage lit = new BufferedImage(wide, high, BufferedImage.TYPE_INT_ARGB);
		lit.setRGB(0, 0, wide, high, pixels, 0, wide);
		picture = new Picture(lit);
		middleX = (left + right) / 2.0;
		middleY = (top + bottom) / 2.0;
		span = Math.max(1, Math.max(right - left, bottom - top));
		for (int i = 0; i < SPARK_COUNT && !outline.isEmpty(); i++)
		{
			int[] at = outline.get(i * outline.size() / SPARK_COUNT);
			edge.add(new Vec((at[0] - middleX) * 2 / span, 0, (middleY - at[1]) * 2 / span));
		}
	}

	/** How solid the middle one of the painted pixels is, or full if nothing is painted. */
	static int usualAlpha(int[] pixels)
	{
		int[] painted = Arrays.stream(pixels).map(pixel -> pixel >>> ALPHA_SHIFT).filter(alpha -> alpha > 0).sorted()
			.toArray();
		return painted.length == 0 ? FULL_ALPHA : painted[painted.length / 2];
	}

	/** Whether there's anything to see. */
	boolean isPainted()
	{
		return !edge.isEmpty();
	}

	/** A pixel's place. */
	private static int[] spot(int x, int y)
	{
		int[] spot = new int[2];
		spot[0] = x;
		spot[1] = y;
		return spot;
	}

	/** Whether a pixel belongs to the model. */
	private static boolean solid(int[] pixels, int wide, int least, int x, int y)
	{
		int at = y * wide + x;
		return x >= 0 && y >= 0 && x < wide && at < pixels.length && pixels[at] >>> ALPHA_SHIFT > least;
	}

	/** How bright a pixel is. */
	private static double brightness(int pixel)
	{
		return ((pixel >> 16 & 255) + (pixel >> 8 & 255)) * WARM_SHARE + (pixel & 255) * BLUE_SHARE;
	}

	/** The light a pixel of some brightness turns into. */
	private static int tone(double bright, int rgb)
	{
		int tone = bright < MIDDLE_TONE ? Colours.blend(Colours.shade(rgb, DEEP_SHADE), rgb, bright / MIDDLE_TONE)
			: Colours.blend(rgb, Colours.WHITE_RGB, Math.min(1, (bright - MIDDLE_TONE) * WHITE_RATE));
		return tone & Colours.WHITE_RGB;
	}
}
