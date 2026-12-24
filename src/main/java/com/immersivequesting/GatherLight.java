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

/** A light that spirals in to where the book opens. */
final class GatherLight extends TrailedLight
{
	/** How it looks. */
	private static final Style LIGHT_STYLE = new Style(2.4, 1.5, 10, 0.8, 0.2, 0.92);
	/** How far round it goes on its way in, in radians. */
	static final double SPIRAL_TURN = 3.4;
	/** How far it rises on the way. */
	static final double RISE_HEIGHT = 18;

	/** Where it ends. */
	private final Vec middle;
	/** Where it starts, as an angle. */
	private final double startAngle;
	/** How far out it starts. */
	private final double startRadius;
	/** How high it starts. */
	private final double startHeight;

	/** Sets up the light. */
	GatherLight(Vec middle, double startAngle, double startRadius, double startHeight, double life, int rgb)
	{
		super(life, rgb, LIGHT_STYLE);
		this.middle = middle;
		this.startAngle = startAngle;
		this.startRadius = startRadius;
		this.startHeight = startHeight;
	}

	/** Winds in, faster and faster. */
	@Override
	void place(double dt)
	{
		double u = easeIn(progress());
		double radius = startRadius * (1 - u);
		double angle = startAngle + u * SPIRAL_TURN;
		x = middle.x + Math.cos(angle) * radius;
		y = middle.y + Math.sin(angle) * radius;
		z = Motion.lerp(startHeight, middle.z, u) + Math.sin(u * Math.PI) * RISE_HEIGHT;
	}
}
