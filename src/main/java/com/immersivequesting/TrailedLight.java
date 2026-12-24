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
import com.immersivequesting.kit.paint.Fades;
import com.immersivequesting.kit.paint.HdPainter;
import com.immersivequesting.kit.particles.PathMemory;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/** A light that moves along its own path and leaves a glowing trail. */
abstract class TrailedLight extends Light
{
	/** How it looks: its head, its trail and when it fades. */
	static final class Style
	{
		/** The head's size. 0 draws only the trail. */
		private final double size;
		/** How wide the trail is. */
		private final double line;
		/** How many spots the trail remembers. */
		private final int spots;
		/** How strong the trail is. */
		private final double trailStrength;
		/** The share of its life by which it's fully there. */
		private final double fadeInBy;
		/** The share of its life from which it fades. */
		private final double fadeOutFrom;

		/** Holds the look. */
		Style(double size, double line, int spots, double trailStrength, double fadeInBy, double fadeOutFrom)
		{
			this.size = Checks.notNegative(size, "size");
			this.line = Checks.notNegative(line, "line");
			this.spots = spots;
			this.trailStrength = trailStrength;
			this.fadeInBy = fadeInBy;
			this.fadeOutFrom = fadeOutFrom;
		}
	}

	/** How far east it is. */
	protected double x;
	/** How far north it is. */
	protected double y;
	/** How high it is. */
	protected double z;
	/** Its colour. */
	protected final int rgb;
	/** Where it has been. */
	protected final PathMemory path;
	/** How it looks. */
	private final Style style;

	/** Sets up a light with a trail. */
	TrailedLight(double life, int rgb, Style style)
	{
		super(life);
		this.rgb = rgb;
		this.style = Checks.notNull(style, "style");
		this.path = new PathMemory(style.spots);
	}

	/** Puts x, y and z where the light is now. */
	abstract void place(double dt);

	/** Moves it and remembers the spot. */
	@Override
	final void move(double dt)
	{
		place(dt);
		path.record(x, y, z, age());
	}

	/** How strong it is now. */
	double strength()
	{
		return Fades.fade(progress(), style.fadeInBy, style.fadeOutFrom);
	}

	/** Draws the trail and the head. */
	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		Point2D at = painter.project(x, y, z);
		if (at == null)
		{
			return;
		}
		drawAt(g, painter, at.getX(), at.getY(), painter.scaleAt(x, y, z, at.getX(), at.getY()), strength());
	}

	/** Draws it at a spot on the screen. */
	void drawAt(Graphics2D g, HdPainter painter, double atX, double atY, double scale, double strength)
	{
		painter.trace(g, path, atX, atY, style.line * scale, rgb, strength * style.trailStrength);
		if (style.size > 0)
		{
			painter.light(g, atX, atY, style.size * scale, rgb, strength);
		}
	}
}
