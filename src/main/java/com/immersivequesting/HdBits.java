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
import com.immersivequesting.kit.hd.HdEffects;
import com.immersivequesting.kit.hd.HdKind;
import com.immersivequesting.kit.hd.HdLook;
import com.immersivequesting.kit.paint.Colours;
import com.immersivequesting.kit.paint.HdPainter;
import com.immersivequesting.kit.particles.Particles;
import java.util.function.IntConsumer;

/** The small building blocks every show is made of. */
final class HdBits
{
	/** How white a glint is. */
	static final double GLINT_WHITE = 0.6;
	/** How far each cue may be late, next to the gap between two. */
	static final double CUE_JITTER = 0.9;
	/** How long a glitter lasts. */
	private static final Range GLITTER_LIFE = new Range(0.4, 0.8);
	/** How much the air slows glitter. */
	static final double GLITTER_DRAG = 2;
	/** How white glitter is. */
	static final double GLITTER_WHITE = 0.4;
	/** How fast an ember flickers. */
	private static final Range EMBER_FLICKER = new Range(14, 24);
	/** How fast a leaf flips over. */
	private static final Range LEAF_FLIP = new Range(2, 5);
	/** How fast a leaf turns. */
	private static final Range LEAF_SPIN = Range.around(2);
	/** How fast a leaf sways. */
	private static final Range LEAF_SWAY = new Range(2, 3.2);
	/** How far a leaf sways. */
	private static final Range LEAF_REACH = new Range(30, 55);
	/** How big a leaf's shadow is, next to the leaf. */
	static final double LEAF_SHADOW = 0.9;
	/** How dark the shadow of a leaf or a feather is. */
	static final double LIGHT_SHADOW = 0.2;

	/** The particles. */
	private final HdEffects hd;
	/** The lights Questing draws itself. */
	private final Lights lights;
	/** What happens a moment from now. */
	private final Cues cues;

	/** Joins the parts together. */
	HdBits(HdEffects hd, Lights lights, Cues cues)
	{
		this.hd = Checks.notNull(hd, "hd");
		this.lights = Checks.notNull(lights, "lights");
		this.cues = Checks.notNull(cues, "cues");
	}

	/** A random number between two others. */
	double between(double low, double high)
	{
		return hd.between(low, high);
	}

	/** A random number from a range. */
	double any(Range range)
	{
		return hd.between(range.low, range.high);
	}

	/** Whether something with this chance happens. */
	boolean chance(double chance)
	{
		return hd.chance(chance);
	}

	/** One of these colours. */
	int pick(int... colours)
	{
		return hd.pick(colours);
	}

	/** Any direction, in radians. */
	double anyAngle()
	{
		return hd.between(0, Particles.FULL_CIRCLE);
	}

	/** A colour made whiter. */
	static int paler(int rgb, double share)
	{
		return Colours.blend(rgb, Colours.WHITE_RGB, share);
	}

	/** Draws a light. */
	void light(Light light)
	{
		lights.add(light);
	}

	/** Does something a moment from now. */
	void after(double delay, Runnable action)
	{
		cues.after(delay, action);
	}

	/** Does something this many times, spread over some seconds. */
	void during(double seconds, double count, IntConsumer action)
	{
		int times = (int) Math.round(count);
		for (int i = 0; i < times; i++)
		{
			int turn = i;
			cues.after((i + between(0, CUE_JITTER)) / times * seconds, () -> action.accept(turn));
		}
	}

	/** A spot to the right of another and above it, as the camera sees it. */
	Vec facing(double x, double y, double height, double right, double up)
	{
		HdPainter painter = hd.getPainter();
		return new Vec(x + painter.getSideX() * right, y + painter.getSideY() * right, height + up);
	}

	/** A spot to the right of another and further from the camera. */
	Vec beside(double x, double y, double height, double right, double deep)
	{
		HdPainter painter = hd.getPainter();
		return new Vec(x + painter.getSideX() * right - painter.getSideY() * deep,
			y + painter.getSideY() * right + painter.getSideX() * deep, height);
	}

	/** Throws one piece. */
	Piece add(HdKind kind, Vec from, Vec speed, double life, double size, int rgb)
	{
		return new Piece(hd, hd.add(kind, from.x, from.y, from.z, speed.x, speed.y, speed.z, 0, life, rgb, size));
	}

	/** A flash of light. */
	void flash(Vec at, double life, double size, double strength, int rgb)
	{
		new Piece(hd, hd.still(HdKind.FLASH, at.x, at.y, at.z, life, rgb, size)).look(look -> look.alpha = strength);
	}

	/** A ring on the ground, unless rings are turned off. */
	void ring(double x, double y, double start, double end, double life, double strength, double line, int rgb)
	{
		if (!hd.getParticles().ringsShown())
		{
			return;
		}
		new Piece(hd, hd.still(HdKind.RING, x, y, 0, life, rgb, 1)).look(look ->
		{
			look.startRadius = start;
			look.endRadius = end;
			look.alpha = strength;
			look.line = line;
		});
	}

	/** A glow on the ground. */
	void glow(double x, double y, double radius, double life, double strength, PoolLight.Shape shape, int rgb)
	{
		lights.add(new PoolLight(x, y, radius, life, strength, shape, rgb));
	}

	/** A star of light. */
	void glint(Vec at, double life, double size, double spin, int rgb)
	{
		add(HdKind.GLINT, at, new Vec(0, 0, 0), life, size, rgb).turning(spin, 0);
	}

	/** A crumb of glitter. */
	void glitter(Vec at, Vec speed, int rgb)
	{
		add(HdKind.GLITTER, at, speed, any(GLITTER_LIFE), 1, paler(rgb, GLITTER_WHITE)).air(0, GLITTER_DRAG);
	}

	/** A point of light with a trail. */
	Piece mote(Vec at, Vec speed, double gravity, double drag, Range life, double size, int rgb, int spots)
	{
		return add(HdKind.MOTE, at, speed, any(life), size, rgb).air(gravity, drag).trail(spots);
	}

	/** A flickering ember with a trail. */
	void ember(Vec at, Vec speed, double gravity, double drag, Range life, double size, int rgb, int spots)
	{
		double flicker = any(EMBER_FLICKER);
		add(HdKind.EMBER, at, speed, any(life), size, rgb).air(gravity, drag).trail(spots)
			.look(look -> look.flicker = flicker);
	}

	/** A puff of smoke, mist or dust. */
	Piece smoke(Vec at, Vec speed, double drag, double life, double start, double end, double strength, int rgb)
	{
		return add(HdKind.SMOKE, at, speed, life, 1, rgb).air(0, drag).look(look ->
		{
			look.startRadius = start;
			look.endRadius = end;
			look.alpha = strength;
			look.litTop = false;
		});
	}

	/** A leaf or a petal that flutters down. */
	Piece leaf(HdKind kind, Vec at, Vec speed, double gravity, double drag, double life, double size, int rgb)
	{
		return add(kind, at, speed, life, size, rgb).air(gravity, drag).turning(any(LEAF_SPIN), any(LEAF_FLIP))
			.sway(any(LEAF_SWAY), any(LEAF_REACH)).look(look -> shadow(look, size * LEAF_SHADOW));
	}

	/** Gives a piece a light shadow. */
	static void shadow(HdLook look, double size)
	{
		look.shadow = size;
		look.shadowAlpha = LIGHT_SHADOW;
	}
}
