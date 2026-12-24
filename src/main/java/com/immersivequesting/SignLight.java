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
import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/** The star of the story drawn in the sky in golden light. It hangs there, then sinks to the pages. */
final class SignLight extends Light
{
	/** How long it takes to grow, in seconds. */
	static final double GROW_SECONDS = 0.55;
	/** How much bigger it is than the sparks round it. */
	static final double PICTURE_SHARE = 1.12;
	/** How long it takes to appear, in seconds. */
	static final double FADE_SECONDS = 0.3;
	/** How big its glow is. */
	static final double GLOW_SIZE = 0.5;
	/** How strong its glow is. */
	static final double GLOW_STRENGTH = 0.3;
	/** How bright it is at least as it shimmers. */
	static final double SHIMMER_BASE = 0.88;
	/** How much it shimmers. */
	static final double SHIMMER_SWING = 0.12;
	/** How fast it shimmers. */
	static final double SHIMMER_RATE = 22;

	/** The star in light. */
	private final GoldenFigure figure;
	/** Where its middle is. */
	private final Vec middle;
	/** Half its size. */
	private final double radius;
	/** The colour of its glow. */
	private final int rgb;

	/** Hangs it up. */
	SignLight(GoldenFigure figure, Vec middle, double radius, int rgb)
	{
		super(ShapeLight.SPARK_SECONDS);
		this.figure = Checks.notNull(figure, "figure");
		this.middle = Checks.notNull(middle, "middle");
		this.radius = radius;
		this.rgb = rgb;
	}

	/** Draws it. */
	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		double falling = Math.max(0, age() - ShapeLight.HANG_SECONDS);
		double height = middle.z - ShapeLight.FALL_RATE * falling * falling;
		Point2D at = painter.project(middle.x, middle.y, height);
		if (at == null)
		{
			return;
		}
		double grown = Motion.easeOut(age() / GROW_SECONDS);
		double reach = radius * painter.scaleAt(middle.x, middle.y, height, at.getX(), at.getY()) * grown;
		double strength = Motion.clamp(age() / FADE_SECONDS)
			* (1 - Motion.smooth(falling / (life() - ShapeLight.HANG_SECONDS)));
		painter.light(g, at.getX(), at.getY(), reach * GLOW_SIZE, rgb, strength * GLOW_STRENGTH);
		double scale = PICTURE_SHARE * reach / figure.span;
		Composite saved = g.getComposite();
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Motion.clamp(strength
			* (SHIMMER_BASE + SHIMMER_SWING * Math.sin(age() * SHIMMER_RATE)))));
		figure.picture.draw(g, at.getX() - figure.middleX * scale, at.getY() - figure.middleY * scale,
			figure.picture.full().getWidth() * scale, figure.picture.full().getHeight() * scale);
		g.setComposite(saved);
	}
}
