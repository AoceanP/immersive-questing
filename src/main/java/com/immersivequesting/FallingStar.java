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

/** A falling star: a slanted streak that slows down and lands on the ground, or on the book. */
final class FallingStar extends TrailedLight
{
	/** How fast it appears, in seconds. */
	static final double FADE_SECONDS = 0.2;
	/** How it slows down. */
	static final double SLOWING_POWER = 1.7;
	/** How high it stops. */
	static final double LANDING_HEIGHT = 2;
	/** The share of its life at which it has landed. */
	static final double LANDED_AT = 0.97;
	/** The size round which it twinkles. */
	static final double TWINKLE_BASE = 0.8;
	/** How much it twinkles. */
	static final double TWINKLE_SWING = 0.2;
	/** How fast it twinkles. */
	static final double TWINKLE_RATE = 14;
	/** How white it is. */
	static final double STAR_WHITE = 0.55;
	/** How fast it turns. */
	static final double TURN_RATE = 0.7;
	/** The ring where it lands: how small it starts. */
	static final double RING_START = 2;
	/** How big the ring gets. */
	static final double RING_END = 26;
	/** How long the ring lasts, in seconds. */
	static final double RING_SECONDS = 0.8;
	/** How strong the ring is. */
	static final double RING_STRENGTH = 0.7;
	/** How thick the ring is. */
	static final double RING_LINE = 1.3;
	/** How far the glow where it lands reaches. */
	static final double GLOW_RADIUS = 30;
	/** How long that glow lasts, in seconds. */
	static final double GLOW_SECONDS = 0.9;
	/** How strong that glow is. */
	static final double GLOW_STRENGTH = 0.6;
	/** How high the glint where it lands is. */
	static final double GLINT_HEIGHT = 5;
	/** How long the glint lasts, in seconds. */
	static final double GLINT_SECONDS = 0.45;
	/** How big the glint is. */
	static final double GLINT_SIZE = 9;

	/** Makes the ring, the glow and the glint. */
	private final HdBits bits;
	/** Where it starts. */
	private final Vec from;
	/** Where it lands. */
	private final Vec land;
	/** Whether it leaves a ring and a glow where it lands. */
	private final boolean ripples;
	/** How big it is. */
	private final double size;
	/** Whether it has landed. */
	private boolean landed;

	/** One that lands on the ground. */
	static FallingStar toGround(HdBits bits, Vec from, double landX, double landY, double life, double size, int rgb)
	{
		return new FallingStar(bits, from, new Vec(landX, landY, LANDING_HEIGHT), true, life, size, rgb);
	}

	/** One that lands on the book. */
	static FallingStar toBook(HdBits bits, Vec from, Vec land, double life, double size, int rgb)
	{
		return new FallingStar(bits, from, land, false, life, size, rgb);
	}

	/** Sets up a star. */
	private FallingStar(HdBits bits, Vec from, Vec land, boolean ripples, double life, double size, int rgb)
	{
		super(life, rgb, new Style(0, 1.8, 14, 0.85, 0.01, 0.99));
		this.bits = bits;
		this.from = from;
		this.land = land;
		this.ripples = ripples;
		this.size = size;
	}

	/** Falls and lands. */
	@Override
	void place(double dt)
	{
		double u = 1 - Math.pow(1 - progress(), SLOWING_POWER);
		x = Motion.lerp(from.x, land.x, u);
		y = Motion.lerp(from.y, land.y, u);
		z = Motion.lerp(from.z, land.z, u);
		if (ripples && progress() > LANDED_AT && !landed)
		{
			landed = true;
			bits.ring(land.x, land.y, RING_START, RING_END, RING_SECONDS, RING_STRENGTH, RING_LINE, rgb);
			bits.glow(land.x, land.y, GLOW_RADIUS, GLOW_SECONDS, GLOW_STRENGTH, PoolLight.Shape.FALL, rgb);
			bits.glint(new Vec(land.x, land.y, GLINT_HEIGHT), GLINT_SECONDS, GLINT_SIZE, 0,
				HdBits.paler(rgb, HdBits.GLINT_WHITE));
		}
	}

	/** Appears quickly and stays bright. */
	@Override
	double strength()
	{
		return Motion.clamp(age() / FADE_SECONDS);
	}

	/** Over once it lands. */
	@Override
	boolean isOver()
	{
		return landed || super.isOver();
	}

	/** Draws the streak and the star. */
	@Override
	void drawAt(Graphics2D g, HdPainter painter, double atX, double atY, double scale, double strength)
	{
		super.drawAt(g, painter, atX, atY, scale, strength);
		painter.star(g, atX, atY, size * scale, strength * (TWINKLE_BASE + TWINKLE_SWING * Math.sin(age()
			* TWINKLE_RATE)), HdBits.paler(rgb, STAR_WHITE), age() * TURN_RATE);
	}
}
