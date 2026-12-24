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

import com.immersivequesting.kit.paint.HdPainter;
import com.immersivequesting.kit.props.PropPath;
import com.immersivequesting.kit.props.PropPose;
import java.awt.Graphics2D;

/** The ribbon of light your reward rides on. */
final class RideLight extends TrailedLight
{
	/** How wide the bright middle is. */
	static final double MIDDLE_WIDTH = 2;
	/** How white the middle is. */
	static final double MIDDLE_WHITE = 0.6;
	/** How many glitters it leaves a second. */
	static final double GLITTER_RATE = 26;
	/** How far the glitters scatter. */
	private static final Range GLITTER_SCATTER = Range.around(6);
	/** How fast the glitters sink. */
	static final double GLITTER_SINK = 18;

	/** Makes the glitter. */
	private final HdBits bits;
	/** The reward's own path. */
	private final PropPath ride;
	/** When on that path the ribbon starts, in seconds. */
	private final double startsAt;
	/** Where on the path it is now. */
	private final PropPose pose = new PropPose();

	/** Sets up the ribbon. */
	RideLight(HdBits bits, PropPath ride, double startsAt, double life, int rgb)
	{
		super(life, rgb, new Style(0, 5, 24, 0.75, 0.05, 0.75));
		this.bits = bits;
		this.ride = ride;
		this.startsAt = startsAt;
	}

	/** Follows the reward. */
	@Override
	void place(double dt)
	{
		ride.at(startsAt + age(), pose);
		x = pose.x;
		y = pose.y;
		z = pose.z;
		for (int i = due(GLITTER_RATE, dt); i > 0; i--)
		{
			bits.glitter(new Vec(x + bits.any(GLITTER_SCATTER), y + bits.any(GLITTER_SCATTER),
				z + bits.any(GLITTER_SCATTER)), new Vec(0, 0, -GLITTER_SINK), rgb);
		}
	}

	/** Draws the ribbon and its bright middle. */
	@Override
	void drawAt(Graphics2D g, HdPainter painter, double atX, double atY, double scale, double strength)
	{
		super.drawAt(g, painter, atX, atY, scale, strength);
		painter.trace(g, path, atX, atY, MIDDLE_WIDTH * scale, HdBits.paler(rgb, MIDDLE_WHITE), strength);
	}
}
