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

/** A light that circles the Quest cape's book. */
final class HaloLight extends TrailedLight
{
	/** How far every other circle is tilted the other way, in radians. */
	static final double OTHER_LEAN = 2.4;
	/** How fast it circles, in radians a second. */
	static final double CIRCLE_RATE = 2.9;
	/** How far the tilt lifts it. */
	static final double TILT_HEIGHT = 15;
	/** How fast it bobs. */
	static final double BOB_RATE = 2.6;
	/** How far it bobs. */
	static final double BOB_HEIGHT = 5;

	/** What it circles. */
	private final You middle;
	/** How high the circle is. */
	private final double height;
	/** Where it starts, as an angle. */
	private final double startAngle;
	/** Which way the circle is tilted. */
	private final double lean;
	/** How far out it is. */
	private final double radius;

	/** Sets up the light. */
	HaloLight(You middle, double height, double startAngle, double lean, double radius, double life, int rgb)
	{
		super(life, rgb, new Style(3.4, 1.7, 20, 0.8, 0.12, 0.8));
		this.middle = Checks.notNull(middle, "middle");
		this.height = height;
		this.startAngle = startAngle;
		this.lean = lean;
		this.radius = radius;
	}

	/** Goes round. */
	@Override
	void place(double dt)
	{
		double angle = startAngle + age() * CIRCLE_RATE;
		x = middle.getX() + Math.cos(angle) * radius;
		y = middle.getY() + Math.sin(angle) * radius;
		z = height + Math.sin(angle + lean) * TILT_HEIGHT + Math.sin(age() * BOB_RATE) * BOB_HEIGHT;
	}
}
