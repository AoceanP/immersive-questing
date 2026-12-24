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
import com.immersivequesting.kit.paint.Colours;
import com.immersivequesting.kit.paint.HdPainter;
import com.immersivequesting.kit.particles.Particles;
import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/** A snowflake with six arms. It drifts down, lies on the ground for a moment and melts. */
final class SnowFlake extends Drifter
{
	/** How many arms it has. */
	static final int ARM_COUNT = 6;
	/** How fast it appears, in seconds. */
	static final double FADE_IN_SECONDS = 0.3;
	/** How long it's there after it lands, in seconds. */
	static final double LANDED_SECONDS = 0.8;
	/** How big its soft glow is. */
	static final double GLOW_SIZE = 1.9;
	/** How strong that glow is. */
	static final double GLOW_STRENGTH = 0.32;
	/** How white the arms are. */
	static final double ARM_WHITE = 0.65;
	/** How thick the arms are, as a share of its size. */
	static final double ARM_LINE = 0.2;
	/** The thinnest an arm gets, in pixels. */
	static final double THINNEST_LINE = 0.7;
	/** The smallest flake that gets side twigs, in pixels. */
	static final double TWIG_PIXELS = 3;
	/** Where the twigs start along an arm. */
	static final double TWIG_AT = 0.55;
	/** How long the twigs are. */
	static final double TWIG_LENGTH = 0.32;
	/** How far the twigs turn away, in radians. */
	static final double TWIG_TURN = 0.7;

	/** How big it is. */
	private final double size;
	/** How fast it turns. */
	private final double turnRate;
	/** Its colour. */
	private final int rgb;

	/** Lets go of a flake. */
	SnowFlake(Vec from, Vec speed, Fall fall, double life, double size, double turnRate, double startAngle, int rgb)
	{
		super(life, from, speed, fall, startAngle, LANDED_SECONDS);
		this.size = size;
		this.turnRate = turnRate;
		this.rgb = rgb;
	}

	/** Draws the glow and the arms. */
	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		Point2D at = painter.project(x, y, z);
		if (at == null)
		{
			return;
		}
		double reach = size * painter.scaleAt(x, y, z, at.getX(), at.getY());
		double strength = Motion.clamp(age() / FADE_IN_SECONDS) * fading();
		painter.soft(g, at.getX(), at.getY(), reach * GLOW_SIZE, rgb, strength * GLOW_STRENGTH);
		double turned = startAngle + airSeconds() * turnRate;
		Path2D arms = new Path2D.Double();
		for (int i = 0; i < ARM_COUNT; i++)
		{
			double angle = turned + i * Particles.FULL_CIRCLE / ARM_COUNT;
			branch(arms, at.getX(), at.getY(), angle, reach);
			if (reach > TWIG_PIXELS)
			{
				double fromX = at.getX() + Math.cos(angle) * reach * TWIG_AT;
				double fromY = at.getY() + Math.sin(angle) * reach * TWIG_AT;
				branch(arms, fromX, fromY, angle + TWIG_TURN, reach * TWIG_LENGTH);
				branch(arms, fromX, fromY, angle - TWIG_TURN, reach * TWIG_LENGTH);
			}
		}
		g.setColor(Colours.colour(Colours.blend(rgb, Colours.WHITE_RGB, ARM_WHITE), strength));
		g.setStroke(new BasicStroke((float) Math.max(THINNEST_LINE, reach * ARM_LINE), BasicStroke.CAP_ROUND,
			BasicStroke.JOIN_ROUND));
		g.draw(arms);
	}

	/** Adds one straight branch. */
	private static void branch(Path2D arms, double fromX, double fromY, double angle, double length)
	{
		arms.moveTo(fromX, fromY);
		arms.lineTo(fromX + Math.cos(angle) * length, fromY + Math.sin(angle) * length);
	}
}
