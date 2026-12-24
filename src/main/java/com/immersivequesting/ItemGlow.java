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
import com.immersivequesting.kit.props.PropPath;
import com.immersivequesting.kit.props.PropPose;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/** A soft glow round a reward. */
final class ItemGlow extends Light
{
	/** How big the glow is. */
	static final double GLOW_SIZE = 44;
	/** How strong it is. */
	static final double GLOW_STRENGTH = 0.5;
	/** How far above the item's foot its middle is. */
	static final double MIDDLE_HEIGHT = 14;
	/** How long it takes to appear, in seconds. */
	static final double FADE_IN_SECONDS = 0.4;
	/** How long it takes to go, in seconds. */
	static final double FADE_OUT_SECONDS = 0.3;

	/** The item's path. */
	private final PropPath path;
	/** Where on the path it is now. */
	private final PropPose pose = new PropPose();
	/** Its colour. */
	private final int rgb;

	/** Sets up the glow. */
	ItemGlow(PropPath path, double life, int rgb)
	{
		super(life);
		this.path = path;
		this.rgb = rgb;
	}

	/** Draws it where the item is now. */
	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		path.at(age(), pose);
		double middle = pose.z + MIDDLE_HEIGHT;
		Point2D at = painter.project(pose.x, pose.y, middle);
		if (at == null)
		{
			return;
		}
		double strength = GLOW_STRENGTH * Motion.clamp(age() / FADE_IN_SECONDS)
			* Motion.clamp((life() - age()) / FADE_OUT_SECONDS);
		painter.soft(g, at.getX(), at.getY(), GLOW_SIZE * painter.scaleAt(pose.x, pose.y, middle, at.getX(),
			at.getY()), rgb, strength);
	}
}
