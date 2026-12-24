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

import com.immersivequesting.kit.core.Motion;
import com.immersivequesting.kit.paint.HdPainter;
import java.awt.Graphics2D;

/** A spark of the last firework: it flies out, stops in the shape of the story's star, hangs there and falls. */
final class ShapeLight extends TrailedLight
{
	/** How long it lasts, in seconds. */
	static final double SPARK_SECONDS = 2.05;
	/** How long it takes to fly out, in seconds. */
	static final double FLY_SECONDS = 0.55;
	/** When it starts to fall, in seconds. */
	static final double HANG_SECONDS = 1.35;
	/** How fast it falls. */
	static final double FALL_RATE = 60;
	/** How much its size changes as it glows. */
	static final double PULSE_SIZE = 0.3;
	/** How fast it glows. */
	static final double PULSE_RATE = 9;

	/** Knows which way the camera looks. */
	private final HdBits bits;
	/** Where the firework burst. */
	private final Vec middle;
	/** Its place in the shape, to the right. */
	private final double right;
	/** Its place in the shape, up. */
	private final double up;
	/** Where in its glow it starts. */
	private final double phase;

	/** Sets up a spark. */
	ShapeLight(HdBits bits, Vec middle, double right, double up, double phase, int rgb)
	{
		super(SPARK_SECONDS, rgb, new Style(2.3, 1.4, 5, 0.7, 0.01, 0.95));
		this.bits = bits;
		this.middle = middle;
		this.right = right;
		this.up = up;
		this.phase = phase;
	}

	/** Flies out, hangs and falls. */
	@Override
	void place(double dt)
	{
		double out = Motion.easeOut(age() / FLY_SECONDS);
		double falling = Math.max(0, age() - HANG_SECONDS);
		Vec at = bits.facing(middle.x, middle.y, middle.z, right * out, up * out);
		x = at.x;
		y = at.y;
		z = at.z - FALL_RATE * falling * falling;
	}

	/** Bright until it falls. */
	@Override
	double strength()
	{
		return 1 - Motion.smooth((age() - HANG_SECONDS) / (life() - HANG_SECONDS));
	}

	/** Draws it a little bigger and smaller as it glows. */
	@Override
	void drawAt(Graphics2D g, HdPainter painter, double atX, double atY, double scale, double strength)
	{
		super.drawAt(g, painter, atX, atY, scale * (1 + PULSE_SIZE * Math.sin(age() * PULSE_RATE + phase)), strength);
	}
}
