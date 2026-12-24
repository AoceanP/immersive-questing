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

/** A round glow on the ground. */
final class PoolLight extends Light
{
	/** How a glow comes and goes. */
	enum Shape
	{
		/** Up quickly, steady, then away. */
		STEADY,
		/** Bright at once, then away. */
		FALL
	}

	/** How quickly a steady glow is there: the share of its life, turned over. */
	static final double STEADY_RISE = 6;
	/** The share of its life from which a steady glow fades. */
	static final double STEADY_UNTIL = 0.7;

	/** The middle. */
	private final double x;
	/** The middle. */
	private final double y;
	/** How far it reaches. */
	private final double radius;
	/** How strong it is. */
	private final double strength;
	/** How it comes and goes. */
	private final Shape shape;
	/** Its colour. */
	private final int rgb;

	/** Sets up the glow. */
	PoolLight(double x, double y, double radius, double life, double strength, Shape shape, int rgb)
	{
		super(life);
		this.x = x;
		this.y = y;
		this.radius = radius;
		this.strength = strength;
		this.shape = shape;
		this.rgb = rgb;
	}

	/** How much of it shows now, from 0 to 1. */
	double share()
	{
		double u = progress();
		if (shape == Shape.FALL)
		{
			return (1 - u) * (1 - u);
		}
		return Motion.smooth(u * STEADY_RISE) * (1 - Motion.smooth((u - STEADY_UNTIL) / (1 - STEADY_UNTIL)));
	}

	/** Draws it. */
	@Override
	void drawGround(Graphics2D g, HdPainter painter)
	{
		painter.groundGlow(g, x, y, 0, radius, rgb, strength * share());
	}
}
