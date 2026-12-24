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
import com.immersivequesting.kit.core.Motion;
import com.immersivequesting.kit.paint.HdPainter;
import com.immersivequesting.kit.particles.Particles;
import java.awt.Graphics2D;

/** A curl of golden smoke that winds out of a lamp and round you. */
final class GenieLight extends TrailedLight
{
	/** How long it lasts, in seconds. */
	static final double CURL_SECONDS = 1.55;
	/** How many times it goes round you. */
	static final double TURN_COUNT = 1.9;
	/** Where it starts. */
	static final double START_HEIGHT = 50;
	/** Where it ends. */
	static final double END_HEIGHT = 262;
	/** How wide its bright middle is. */
	static final double MIDDLE_WIDTH = 3.4;
	/** How white the middle is. */
	static final double MIDDLE_WHITE = 0.4;
	/** How strong the middle is. */
	static final double MIDDLE_STRENGTH = 0.85;

	/** Who it winds round. */
	private final You you;
	/** Where it starts, as an angle. */
	private final double startAngle;
	/** How far out it winds. */
	private final double reach;

	/** Lets it out. */
	GenieLight(You you, double startAngle, double reach, int rgb)
	{
		super(CURL_SECONDS, rgb, new Style(5, 10, 34, 0.3, 0.08, 0.75));
		this.you = Checks.notNull(you, "you");
		this.startAngle = startAngle;
		this.reach = reach;
	}

	/** Winds up round you. */
	@Override
	void place(double dt)
	{
		double u = Motion.smooth(progress());
		double angle = startAngle + u * Particles.FULL_CIRCLE * TURN_COUNT;
		double out = reach * Math.sin(Math.PI * (0.08 + 0.92 * u)) + 2;
		x = you.getX() + Math.cos(angle) * out;
		y = you.getY() + Math.sin(angle) * out;
		z = Motion.lerp(START_HEIGHT, END_HEIGHT, u);
	}

	/** Draws the smoke and its bright middle. */
	@Override
	void drawAt(Graphics2D g, HdPainter painter, double atX, double atY, double scale, double strength)
	{
		super.drawAt(g, painter, atX, atY, scale, strength);
		painter.trace(g, path, atX, atY, MIDDLE_WIDTH * scale, HdBits.paler(rgb, MIDDLE_WHITE),
			strength * MIDDLE_STRENGTH);
	}
}
