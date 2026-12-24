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
package com.immersivequesting.kit.hd;

import com.immersivequesting.kit.core.Motion;
import com.immersivequesting.kit.paint.Colours;
import com.immersivequesting.kit.paint.Fades;
import com.immersivequesting.kit.paint.HdPainter;
import com.immersivequesting.kit.paint.ParticlePainter;
import com.immersivequesting.kit.paint.Ramp;
import com.immersivequesting.kit.paint.Shapes;
import com.immersivequesting.kit.particles.Particle;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;

/**
 * WHAT: How each HD kind is drawn.
 * FUNCTION: ground() draws a particle's ground pass (its shadow, ring or glow) and air() the thing itself at its
 * screen spot, each picked by kind. Sizes in pixels are scaled by the HD painter's scaleAt(), so they follow the
 * camera's zoom; sizes in the world are measured with the shared painter's pixels().
 * WHY: The approved preview's drawing, number for number, on the kit's painters.
 * PRE: Client thread, while rendering; g in plain screen pixels.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable.
 */
final class HdDraw
{
	/** Pure white. */
	static final int WHITE_RGB = 0xFFFFFF;
	/** Pure black, for shadows. */
	static final int BLACK_RGB = 0x000000;
	/** How many seconds before its end a resting thing starts to fade. */
	static final double REST_FADE_SECONDS = 0.5;
	/** How much a flash grows over its life, as a share of its size. */
	static final double FLASH_GROWTH = 0.6;
	/** How far back a spark's trail reaches when its look doesn't say, in seconds. */
	static final double SPARK_TAIL = 0.05;
	/** How thick a spark's trail is when its look doesn't say, in pixels at a scale of 1. */
	static final double SPARK_LINE = 1.4;
	/** How much of its life an ember takes to fade in. */
	static final double EMBER_FADE_IN = 0.1;
	/** Where in its life an ember starts to fade out. */
	static final double EMBER_FADE_OUT_FROM = 0.5;
	/** An ember's strength at the bottom of its flicker. */
	static final double EMBER_FLICKER_BASE = 0.55;
	/** How much an ember's flicker adds at its top. */
	static final double EMBER_FLICKER_SWING = 0.45;
	/** How thick an ember's trail is, in pixels at a scale of 1. */
	static final double EMBER_TRAIL_WIDTH = 1.1;
	/** How strong an ember's trail is, as a share of the ember. */
	static final double EMBER_TRAIL_ALPHA = 0.55;
	/** The smallest radius a puff is drawn at, in pixels. */
	static final double MIN_PUFF_RADIUS = 2;
	/** How far left of a puff's middle its lit top sits, as a share of its radius. */
	static final double LIT_TOP_LEFT = 0.18;
	/** How far above a puff's middle its lit top sits, as a share of its radius. */
	static final double LIT_TOP_UP = 0.26;
	/** The radius of a puff's lit top, as a share of its radius. */
	static final double LIT_TOP_SIZE = 0.62;
	/** How strong a lit top is, as a share of the puff. */
	static final double LIT_TOP_ALPHA = 0.5;
	/** The colours a flame passes through as it rises. */
	static final Ramp FLAME_RAMP = new Ramp(0xFFF1B8).then(0.28, 0xFFB444).then(0.65, 0xF0621C).then(1, 0x8E2210);
	/** How much of its life a flame takes to fade in. */
	static final double FLAME_FADE_IN = 0.12;
	/** Where in its life a flame starts to fade out. */
	static final double FLAME_FADE_OUT_FROM = 0.5;
	/** The smallest size a flame is drawn at, in pixels. */
	static final double FLAME_MIN_SIZE = 1.5;
	/** The size a flame shrinks to by the end of its life, in local units. */
	static final double FLAME_END_SIZE = 3;
	/** The speed along x that leans a flame by a full share of its height, in local units per second. */
	static final double FLAME_LEAN_SPEED = 300;
	/** The furthest a flame leans, as a share of its height. */
	static final double FLAME_MAX_LEAN = 0.35;
	/** A flame's half-width at birth, as a share of its size. */
	static final double FLAME_HALF = 0.55;
	/** How much a flame's half-width narrows over its life, as a share of its size. */
	static final double FLAME_HALF_SHRINK = 0.2;
	/** A flame's height at birth, as a multiple of its size. */
	static final double FLAME_HEIGHT = 2.6;
	/** How much a flame's height grows over its life, as a multiple of its size. */
	static final double FLAME_HEIGHT_GROWTH = 1.1;
	/** How far up a flame its glow sits, as a share of its height. */
	static final double FLAME_GLOW_LIFT = 0.35;
	/** The half-width of a flame's glow, as a multiple of its size. */
	static final double FLAME_GLOW_WIDTH = 1.9;
	/** The half-height of a flame's glow, as a multiple of its height. */
	static final double FLAME_GLOW_HEIGHT = 1.1;
	/** How strong a flame's glow is, as a share of the flame. */
	static final double FLAME_GLOW_ALPHA = 0.12;
	/** How strong a flame's body is, as a share of its strength. */
	static final double FLAME_BODY_ALPHA = 0.85;
	/** The colour of a flame's hot core. */
	static final int FLAME_CORE_RGB = 0xFFF3C8;
	/** Until this share of its life a flame shows its hot core. */
	static final double FLAME_CORE_UNTIL = 0.6;
	/** How far below a flame's base its core sits, as a share of its half-width. */
	static final double FLAME_CORE_DROP = 0.15;
	/** The half-width of a flame's core, as a share of the flame's. */
	static final double FLAME_CORE_HALF = 0.5;
	/** The height of a flame's core, as a share of the flame's. */
	static final double FLAME_CORE_HEIGHT = 0.55;
	/** How strong a flame's core is at birth, as a share of the flame. */
	static final double FLAME_CORE_ALPHA = 0.75;
	/** How high off the ground a shadow has faded away, in local units. */
	static final double SHADOW_FADE_HEIGHT = 260;
	/** How strong a shadow stays once its thing has landed, as a share. */
	static final double SHADOW_RESTING_SHARE = 0.45;
	/** A dust grain's radius, as a share of its size. */
	static final double GRAIN_SHARE = 0.55;
	/** How strong dust is. */
	static final double DUST_ALPHA = 0.85;
	/** How much of its life dust takes to fade in. */
	static final double DUST_FADE_IN = 0.05;
	/** Where in its life dust starts to fade out. */
	static final double DUST_FADE_OUT_FROM = 0.6;
	/** How much of its life glitter takes to fade in. */
	static final double GLITTER_FADE_IN = 0.1;
	/** Where in its life glitter starts to fade out. */
	static final double GLITTER_FADE_OUT_FROM = 0.4;
	/** How fast glitter twinkles, in radians per second. */
	static final double GLITTER_TWINKLE = 25;
	/** Glitter's strength at the bottom of its twinkle. */
	static final double GLITTER_BASE = 0.6;
	/** How much glitter's twinkle adds at its top. */
	static final double GLITTER_SWING = 0.4;
	/** The radius of glitter's halo, in pixels at a scale of 1. */
	static final double GLITTER_HALO = 2.4;
	/** How strong glitter's halo is, as a share. */
	static final double GLITTER_HALO_ALPHA = 0.5;
	/** The radius of glitter's core, in pixels at a scale of 1. */
	static final double GLITTER_CORE = 0.8;
	/** How much glitter's core is mixed toward white. */
	static final double GLITTER_CORE_WHITE = 0.4;
	/** The narrowest a leaf or petal is drawn when edge-on, as a share of its width. */
	static final double LEAF_MIN_ACROSS = 0.15;
	/** How far a falling leaf rocks either way, in radians. */
	static final double LEAF_ROCK = 0.8;
	/** The pale green the underside of a leaf leans toward. */
	static final int LEAF_UNDERSIDE_RGB = 0xC8D890;
	/** How far the underside of a leaf leans toward its pale green. */
	static final double LEAF_UNDERSIDE_SHARE = 0.3;
	/** How dark a leaf is when edge-on. */
	static final double LEAF_SHADE_BASE = 0.72;
	/** How much lighter a leaf gets as it turns face-on. */
	static final double LEAF_SHADE_GAIN = 0.32;
	/** How dark a leaf's base is in its gradient, as a share of its shade. */
	static final double LEAF_BASE_SHADE = 0.85;
	/** The yellow-green a leaf's tip leans toward. */
	static final int LEAF_TIP_RGB = 0xD8E070;
	/** How far a leaf's tip leans toward its yellow-green. */
	static final double LEAF_TIP_SHARE = 0.25;
	/** How bright a leaf's tip is in its gradient, as a share of its shade. */
	static final double LEAF_TIP_SHADE = 1.05;
	/** Where a leaf's midrib starts, along its length (past the base, as a stalk). */
	static final double LEAF_RIB_START = -1.3;
	/** Where a leaf's midrib ends, along its length. */
	static final double LEAF_RIB_END = 0.9;
	/** Where a leaf's first pair of veins leaves the midrib. */
	static final double LEAF_VEIN_FIRST = -0.5;
	/** Where a leaf's second pair of veins leaves the midrib. */
	static final double LEAF_VEIN_SECOND = 0;
	/** Where a leaf's third pair of veins leaves the midrib. */
	static final double LEAF_VEIN_THIRD = 0.45;
	/** How far toward the tip a leaf's veins reach from the midrib. */
	static final double LEAF_VEIN_ALONG = 0.25;
	/** How far out to each side a leaf's veins reach. */
	static final double LEAF_VEIN_OUT = 0.28;
	/** How dark a leaf's veins are. */
	static final double LEAF_VEIN_SHADE = 0.62;
	/** How strong a leaf's veins are. */
	static final double LEAF_VEIN_ALPHA = 0.85;
	/** How far the underside of a petal leans toward white. */
	static final double PETAL_UNDERSIDE_WHITE = 0.35;
	/** How dark a petal is when edge-on. */
	static final double PETAL_SHADE_BASE = 0.78;
	/** How much lighter a petal gets as it turns face-on. */
	static final double PETAL_SHADE_GAIN = 0.28;
	/** How dark a petal's base is in its gradient, as a share of its shade. */
	static final double PETAL_BASE_SHADE = 0.82;
	/** How far a petal's tip leans toward white. */
	static final double PETAL_TIP_WHITE = 0.4;
	/** Where a petal's crease starts, along its length. */
	static final double PETAL_CREASE_START = -0.9;
	/** How far a petal's crease bows to one side, at its middle. */
	static final double PETAL_CREASE_BOW = 0.06;
	/** Where a petal's crease ends, along its length. */
	static final double PETAL_CREASE_END = 0.7;
	/** How thick a petal's crease is, in pixels. */
	static final double PETAL_CREASE_LINE = 0.7;
	/** How dark a petal's crease is. */
	static final double PETAL_CREASE_SHADE = 0.8;
	/** How strong a petal's crease is. */
	static final double PETAL_CREASE_ALPHA = 0.5;
	/** A feather's half-length, as a share of its size. */
	static final double FEATHER_HALF = 0.5;
	/** The narrowest a feather is drawn when edge-on, as a share of its width. */
	static final double FEATHER_MIN_ACROSS = 0.55;
	/** How far a falling feather rocks either way, in radians. */
	static final double FEATHER_ROCK = 0.75;
	/** How dark a feather is when edge-on. */
	static final double FEATHER_SHADE_BASE = 0.8;
	/** How much lighter a feather gets as it turns face-on. */
	static final double FEATHER_SHADE_GAIN = 0.22;
	/** The grey-brown a feather's tip leans toward. */
	static final int FEATHER_TIP_RGB = 0xB8B2A6;
	/** How far a feather's tip leans toward its grey-brown. */
	static final double FEATHER_TIP_SHARE = 0.35;
	/** Where a feather's quill starts, past its base. */
	static final double QUILL_START = -1.15;
	/** Where a feather's quill ends, at its tip. */
	static final double QUILL_END = 1;
	/** How far off the middle line a feather's quill sits at its base. */
	static final double QUILL_BASE_OFFSET = 0.01;
	/** How far off the middle line a feather's quill sits at its tip. */
	static final double QUILL_TIP_OFFSET = 0.02;
	/** How thick a feather's quill is, in pixels. */
	static final double QUILL_LINE = 1.2;
	/** The colour of a feather's quill. */
	static final int QUILL_RGB = 0x8f897e;
	/** How strong a feather's quill is. */
	static final double QUILL_ALPHA = 0.9;
	/** How many barbs a feather has along each side. */
	static final int BARB_COUNT = 6;
	/** Where a feather's first barb would sit, one step before the first drawn. */
	static final double BARB_FIRST = -0.75;
	/** How far apart a feather's barbs are along it. */
	static final double BARB_STEP = 0.24;
	/** How far back toward the base a barb on the broad side slants. */
	static final double BARB_BROAD_BACK = 0.16;
	/** How far out a barb on the broad side reaches. */
	static final double BARB_BROAD_OUT = 0.32;
	/** How far back toward the base a barb on the narrow side slants. */
	static final double BARB_NARROW_BACK = 0.14;
	/** How far out a barb on the narrow side reaches. */
	static final double BARB_NARROW_OUT = 0.24;
	/** How thick a feather's barbs are, in pixels. */
	static final double BARB_LINE = 0.7;
	/** The colour of a feather's barbs. */
	static final int BARB_RGB = 0xcfc8bb;
	/** How strong a feather's barbs are. */
	static final double BARB_ALPHA = 0.75;
	/** Where the tuft of down at a feather's base sits, along its length. */
	static final double DOWN_AT = -0.92;
	/** How long the tuft of down at a feather's base is, either side of its middle. */
	static final double DOWN_ALONG = 0.16;
	/** How wide the tuft of down at a feather's base is, either side of its middle. */
	static final double DOWN_ACROSS = 0.2;
	/** How strong the tuft of down is. */
	static final double DOWN_ALPHA = 0.7;
	/** How thick a ground ring is when its look doesn't say, in pixels. */
	static final double RING_LINE = 1.5;
	/** How steeply rings fade: their strength is (1 - age) to this power. */
	static final double RING_FADE_POWER = 1.3;
	/** The radius of a thick ring's inner echo, as a share of the ring. */
	static final double RING_ECHO_SIZE = 0.95;
	/** How strong a thick ring's inner echo is, as a share of the ring. */
	static final double RING_ECHO_ALPHA = 0.35;
	/** How much of its life a mote takes to fade in. */
	static final double MOTE_FADE_IN = 0.15;
	/** Where in its life a mote starts to fade out. */
	static final double MOTE_FADE_OUT_FROM = 0.85;
	/** How thick a mote's trail is, in pixels at a scale of 1. */
	static final double MOTE_LINE = 1.4;
	/** How strong a mote's curving trail is, as a share of the mote. */
	static final double MOTE_TRACE_ALPHA = 0.8;
	/** How far back a mote's straight trail reaches when its look doesn't say, in seconds. */
	static final double MOTE_TAIL = 0.09;
	/** The radius of a mote's halo, as a multiple of its size. */
	static final double MOTE_HALO = 2.6;
	/** How strong a mote's halo is, as a share of the mote. */
	static final double MOTE_HALO_ALPHA = 0.22;
	/**
	 * How many steps a ramp's colour moves through over a life. The baked-picture cache keeps one picture per colour,
	 * so a smooth ramp would bake a new one nearly every frame; at this many steps the change is too quick to see.
	 */
	static final int RAMP_STEPS = 16;
	/** How long a firefly takes to fade in after it's made, in seconds. */
	static final double FIREFLY_FADE_IN_SECONDS = 0.8;
	/** How strong a firefly's light on the ground is at its brightest. */
	static final double FIREFLY_GROUND_ALPHA = 0.18;
	/** How high off the ground a firefly's light on it has faded away, in local units. */
	static final double FIREFLY_GROUND_HEIGHT = 400;
	/** The radius of a firefly's light on the ground, in local units. */
	static final double FIREFLY_GROUND_RADIUS = 50;
	/** The colour of a firefly's light on the ground. */
	static final int FIREFLY_GROUND_RGB = 0xC8F060;
	/** How bright a firefly must be to show its trail. */
	static final double FIREFLY_TRAIL_FROM = 0.05;
	/** How thick a firefly's trail is, in pixels at a scale of 1. */
	static final double FIREFLY_TRAIL = 1.6;
	/** The colour of a firefly's trail. */
	static final int FIREFLY_TRAIL_RGB = 0xD8FF70;
	/** How strong a firefly's trail is at its brightest. */
	static final double FIREFLY_TRAIL_ALPHA = 0.35;
	/** The radius of a firefly's halo, in pixels at a scale of 1. */
	static final double FIREFLY_HALO = 13;
	/** The colour of a firefly's halo. */
	static final int FIREFLY_HALO_RGB = 0xB8F050;
	/** How strong a firefly's halo is at its brightest. */
	static final double FIREFLY_HALO_ALPHA = 0.24;
	/** The radius of a firefly's light, in pixels at a scale of 1. */
	static final double FIREFLY_LIGHT = 3.4;
	/** The colour of a firefly's light. */
	static final int FIREFLY_LIGHT_RGB = 0xE2FF7A;
	/** How strong a firefly's light is while dark, so it never quite vanishes. */
	static final double FIREFLY_DIM = 0.12;

	/** The engine whose particles these are. */
	private final HdEffects effects;
	/** The HD painter. */
	private final HdPainter painter;

	/**
	 * WHAT: The drawing for one HD engine.
	 * FUNCTION: Keeps the engine and its painter.
	 * WHY: Everything is drawn with that painter.
	 * PRE: effects is not null.
	 * POST: Ready.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	HdDraw(HdEffects effects)
	{
		this.effects = effects;
		painter = effects.getPainter();
	}

	/**
	 * WHAT: Draws one particle's ground pass.
	 * FUNCTION: Picks it by kind: shadows under flat pieces, rings, and a firefly's light on the ground.
	 * WHY: HdEffects.drawGround().
	 * PRE: Client thread, while rendering.
	 * POST: It may be drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	void ground(Graphics2D g, Particle<HdKind> p)
	{
		HdLook look = HdEffects.look(p);
		switch (p.kind)
		{
			case LEAF:
			case PETAL:
			case FEATHER:
				flatShadow(g, p, look);
				break;
			case RING:
				ring(g, p, look);
				break;
			case FIREFLY:
				painter.groundGlow(g, p.x, p.y, 0, FIREFLY_GROUND_RADIUS, FIREFLY_GROUND_RGB, FIREFLY_GROUND_ALPHA
					* look.bright * Motion.clamp(p.age / FIREFLY_FADE_IN_SECONDS)
					* (1 - Motion.clamp(p.z / FIREFLY_GROUND_HEIGHT)));
				break;
			default:
				break;
		}
	}

	/**
	 * WHAT: Draws one particle's air pass, at its screen spot.
	 * FUNCTION: Picks it by kind.
	 * WHY: HdEffects.drawAir().
	 * PRE: Client thread, while rendering; (x, y) is its screen spot.
	 * POST: It may be drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	void air(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		HdLook look = HdEffects.look(p);
		switch (p.kind)
		{
			case FLASH:
				flash(g, p, look, x, y);
				break;
			case SPARK:
				spark(g, p, look, x, y);
				break;
			case EMBER:
				ember(g, p, look, x, y);
				break;
			case SMOKE:
				smoke(g, p, look, x, y);
				break;
			case FLAME:
				flame(g, p, look, x, y);
				break;
			default:
				airMore(g, p, look, x, y);
				break;
		}
	}

	/**
	 * WHAT: The rest of air(): the kinds after the flame.
	 * FUNCTION: Picks them by kind.
	 * WHY: Keeps each switch a readable length.
	 * PRE: As air().
	 * POST: As air().
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	private void airMore(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		switch (p.kind)
		{
			case DUST:
				painter.dot(g, x, y, p.size * scale(p, x, y) * GRAIN_SHARE, p.rgb,
					DUST_ALPHA * fade(p.progress(), DUST_FADE_IN, DUST_FADE_OUT_FROM));
				break;
			case GLITTER:
				glitter(g, p, x, y);
				break;
			case LEAF:
				leaf(g, p, x, y);
				break;
			case PETAL:
				petal(g, p, x, y);
				break;
			case FEATHER:
				feather(g, p, x, y);
				break;
			case GLINT:
				painter.star(g, x, y, p.size * scale(p, x, y), Fades.swell(p.progress()) * look.alpha, p.rgb,
					p.angle);
				break;
			default:
				airRest(g, p, look, x, y);
				break;
		}
	}

	/**
	 * WHAT: The rest of air(): the kinds after the glint.
	 * FUNCTION: Picks them by kind.
	 * WHY: Keeps each switch a readable length.
	 * PRE: As air().
	 * POST: As air().
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	private void airRest(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		switch (p.kind)
		{
			case MOTE:
				mote(g, p, look, x, y);
				break;
			case FIREFLY:
				firefly(g, p, look, x, y);
				break;
			default:
				break;
		}
	}

	/**
	 * WHAT: A flash: a light that swells a little and fades fast.
	 * FUNCTION: Grows by FLASH_GROWTH over its life; its strength falls as the square of what's left.
	 * WHY: The white-hot moment of a hit.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void flash(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double u = p.progress();
		double left = 1 - u;
		painter.light(g, x, y, p.size * scale(p, x, y) * (1 + FLASH_GROWTH * u), p.rgb, left * left * look.alpha);
	}

	/**
	 * WHAT: A spark: a two-layer trail and a light, both cooling along its ramp.
	 * FUNCTION: Its place on the ramp runs from its ramp start to 1 over its life; its strength is 1 minus that place
	 * cubed, so it stays bright, then dies quickly.
	 * WHY: Forge sparks.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void spark(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double k = scale(p, x, y);
		double u = look.rampStart + (1 - look.rampStart) * p.progress();
		int colour = look.ramp != null ? stepped(look.ramp, u) : p.rgb;
		double strength = 1 - u * u * u;
		double tail = look.tail > 0 ? look.tail : SPARK_TAIL;
		double line = look.line > 0 ? look.line : SPARK_LINE;
		painter.trail(g, p, x, y, tail, line * k, colour, strength);
		painter.light(g, x, y, p.size * k, colour, strength);
	}

	/**
	 * WHAT: An ember: a flickering light on a faint curving trail.
	 * FUNCTION: Fades in and out, flickering by its own rate; its path is drawn as a ribbon.
	 * WHY: Embers drifting up from a fire or a forge.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void ember(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double k = scale(p, x, y);
		double strength = fade(p.progress(), EMBER_FADE_IN, EMBER_FADE_OUT_FROM)
			* (EMBER_FLICKER_BASE + EMBER_FLICKER_SWING * Math.sin(p.age * look.flicker + p.phase));
		painter.pathRibbon(g, p.path, x, y, EMBER_TRAIL_WIDTH * k, p.rgb, strength * EMBER_TRAIL_ALPHA);
		painter.light(g, x, y, p.size * k, p.rgb, strength);
	}

	/**
	 * WHAT: A puff of smoke or dust, with a lit top.
	 * FUNCTION: Its radius grows from its start to its end radius (eased out), measured in the world; its colour
	 * follows its ramp if it has one; it fades in and out as its look says. The lit top is a smaller, paler puff up
	 * and to the left.
	 * WHY: Smoke and dust that read as round and lit, not flat.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void smoke(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double u = p.progress();
		int colour = look.ramp != null ? stepped(look.ramp, u) : p.rgb;
		double strength = look.alpha * fade(u, look.fadeIn, look.fadeOutFrom);
		double r = puffRadius(p, look, x, y, u);
		painter.soft(g, x, y, r, colour, strength);
		if (look.litTop)
		{
			painter.soft(g, x - r * LIT_TOP_LEFT, y - r * LIT_TOP_UP, r * LIT_TOP_SIZE,
				Colours.blend(colour, WHITE_RGB, look.shine), strength * LIT_TOP_ALPHA);
		}
	}

	/**
	 * WHAT: A tongue of flame, with a tall soft glow and a hot core.
	 * FUNCTION: Its colour follows FLAME_RAMP. It shrinks toward FLAME_END_SIZE as it rises (eased in), narrows and
	 * grows taller, and leans with its sideways speed. The core shows for the first FLAME_CORE_UNTIL of its life.
	 * WHY: Campfires and furnace licks that read as fire.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void flame(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double u = p.progress();
		int colour = stepped(FLAME_RAMP, u);
		double strength = fade(u, FLAME_FADE_IN, FLAME_FADE_OUT_FROM);
		double units = Motion.lerp(look.startRadius, FLAME_END_SIZE, u * u);
		double r = Math.max(FLAME_MIN_SIZE, painter.getBase().pixels(p.x, p.y, p.z, x, y, units));
		double lean = Math.max(-FLAME_MAX_LEAN, Math.min(FLAME_MAX_LEAN, p.vx / FLAME_LEAN_SPEED));
		double half = r * (FLAME_HALF - FLAME_HALF_SHRINK * u);
		double height = r * (FLAME_HEIGHT + FLAME_HEIGHT_GROWTH * u);
		painter.stretched(g, x, y - height * FLAME_GLOW_LIFT, r * FLAME_GLOW_WIDTH, height * FLAME_GLOW_HEIGHT,
			lean, colour, strength * FLAME_GLOW_ALPHA, false);
		painter.tongue(g, x, y, half, height, lean, colour, strength * FLAME_BODY_ALPHA);
		if (u < FLAME_CORE_UNTIL)
		{
			painter.tongue(g, x, y + half * FLAME_CORE_DROP, half * FLAME_CORE_HALF, height * FLAME_CORE_HEIGHT, lean,
				FLAME_CORE_RGB, strength * FLAME_CORE_ALPHA * (1 - u / FLAME_CORE_UNTIL));
		}
	}

	/**
	 * WHAT: A twinkling speck of glitter: a pale core with a halo.
	 * FUNCTION: Fades in and out and twinkles quickly.
	 * WHY: Gold dust, pollen and sparkle.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void glitter(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		double k = scale(p, x, y);
		double strength = fade(p.progress(), GLITTER_FADE_IN, GLITTER_FADE_OUT_FROM)
			* (GLITTER_BASE + GLITTER_SWING * Math.sin(p.age * GLITTER_TWINKLE + p.phase));
		painter.light(g, x, y, GLITTER_HALO * k, p.rgb, strength * GLITTER_HALO_ALPHA);
		painter.dot(g, x, y, GLITTER_CORE * k, Colours.blend(p.rgb, WHITE_RGB, GLITTER_CORE_WHITE), strength);
	}

	/**
	 * WHAT: A falling leaf, rocking as it sways and shaded as it turns, with veins.
	 * FUNCTION: Sized in the world by its size; rocks by LEAF_ROCK while in the air; its underside is paler. It's
	 * filled with a gradient from base to tip, with a midrib and veins on top.
	 * WHY: Leaves shaken loose by woodcutting or blown from a bush.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void leaf(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		double k = painter.getBase().pixels(p.x, p.y, p.z, x, y, 1) * p.size;
		double strength = restFade(p);
		if (!(k > 0) || !(strength > 0))
		{
			return;
		}
		double turn = Math.cos(p.flip);
		double facing = Math.abs(turn);
		double rock = p.grounded ? 0 : Math.sin(p.age * p.swayRate + p.phase) * LEAF_ROCK;
		int base = turn >= 0 ? p.rgb : Colours.blend(p.rgb, LEAF_UNDERSIDE_RGB, LEAF_UNDERSIDE_SHARE);
		double lit = LEAF_SHADE_BASE + LEAF_SHADE_GAIN * facing;
		Saved saved = new Saved(g);
		place(g, x, y, k, p.angle + rock, Math.max(LEAF_MIN_ACROSS, facing), strength);
		g.setPaint(sideways(Colours.shade(base, lit * LEAF_BASE_SHADE),
			Colours.shade(Colours.blend(base, LEAF_TIP_RGB, LEAF_TIP_SHARE), lit * LEAF_TIP_SHADE)));
		g.fill(Shapes.broadLeaf());
		Path2D veins = new Path2D.Double();
		veins.moveTo(LEAF_RIB_START, 0);
		veins.lineTo(LEAF_RIB_END, 0);
		vein(veins, LEAF_VEIN_FIRST);
		vein(veins, LEAF_VEIN_SECOND);
		vein(veins, LEAF_VEIN_THIRD);
		stroke(g, veins, 1 / k, Colours.shade(p.rgb, LEAF_VEIN_SHADE), LEAF_VEIN_ALPHA);
		saved.restore(g);
	}

	/**
	 * WHAT: A falling petal, shaded as it turns, with a gradient and a crease.
	 * FUNCTION: Sized in the world by its size; its underside is paler. It's filled from base to a paler tip, with a
	 * faint crease on top.
	 * WHY: Petals from a picked flower or a farming patch.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void petal(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		double k = painter.getBase().pixels(p.x, p.y, p.z, x, y, 1) * p.size;
		double strength = restFade(p);
		if (!(k > 0) || !(strength > 0))
		{
			return;
		}
		double turn = Math.cos(p.flip);
		double facing = Math.abs(turn);
		int base = turn >= 0 ? p.rgb : Colours.blend(p.rgb, WHITE_RGB, PETAL_UNDERSIDE_WHITE);
		double lit = PETAL_SHADE_BASE + PETAL_SHADE_GAIN * facing;
		Saved saved = new Saved(g);
		place(g, x, y, k, p.angle, Math.max(LEAF_MIN_ACROSS, facing), strength);
		g.setPaint(sideways(Colours.shade(base, lit * PETAL_BASE_SHADE),
			Colours.shade(Colours.blend(base, WHITE_RGB, PETAL_TIP_WHITE), lit)));
		g.fill(Shapes.petal());
		stroke(g, new QuadCurve2D.Double(PETAL_CREASE_START, 0, 0, PETAL_CREASE_BOW, PETAL_CREASE_END, 0),
			PETAL_CREASE_LINE / k, Colours.shade(p.rgb, PETAL_CREASE_SHADE), PETAL_CREASE_ALPHA);
		saved.restore(g);
	}

	/**
	 * WHAT: A feather rocking down, with a quill, and barbs and a tuft of down.
	 * FUNCTION: Sized in the world by half its size; rocks by FEATHER_ROCK while in the air round its own turn; never
	 * squashes thinner than FEATHER_MIN_ACROSS. It's filled with a gradient toward grey-brown at the tip.
	 * WHY: Feathers from a chicken or a bird snare.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void feather(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		double k = painter.getBase().pixels(p.x, p.y, p.z, x, y, 1) * p.size * FEATHER_HALF;
		double strength = restFade(p);
		if (!(k > 0) || !(strength > 0))
		{
			return;
		}
		double facing = Math.abs(Math.cos(p.flip));
		double rock = p.grounded ? 0 : Math.sin(p.age * p.swayRate + p.phase) * FEATHER_ROCK;
		double lit = FEATHER_SHADE_BASE + FEATHER_SHADE_GAIN * facing;
		Saved saved = new Saved(g);
		place(g, x, y, k, p.angle + rock, Math.max(FEATHER_MIN_ACROSS, facing), strength);
		g.setPaint(sideways(Colours.shade(p.rgb, lit),
			Colours.shade(Colours.blend(p.rgb, FEATHER_TIP_RGB, FEATHER_TIP_SHARE), lit)));
		g.fill(Shapes.feather());
		stroke(g, new Line2D.Double(QUILL_START, QUILL_BASE_OFFSET, QUILL_END, QUILL_TIP_OFFSET), QUILL_LINE / k,
			QUILL_RGB, QUILL_ALPHA);
		Path2D barbs = new Path2D.Double();
		for (int i = 1; i <= BARB_COUNT; i++)
		{
			double at = BARB_FIRST + i * BARB_STEP;
			barbs.moveTo(at, QUILL_TIP_OFFSET);
			barbs.lineTo(at - BARB_BROAD_BACK, BARB_BROAD_OUT);
			barbs.moveTo(at, QUILL_BASE_OFFSET);
			barbs.lineTo(at - BARB_NARROW_BACK, -BARB_NARROW_OUT);
		}
		stroke(g, barbs, BARB_LINE / k, BARB_RGB, BARB_ALPHA);
		g.setColor(Colours.colour(WHITE_RGB, DOWN_ALPHA));
		g.fill(new Ellipse2D.Double(DOWN_AT - DOWN_ALONG, -DOWN_ACROSS, DOWN_ALONG * 2, DOWN_ACROSS * 2));
		saved.restore(g);
	}

	/**
	 * WHAT: A ring on the ground, with an inner echo when it's thick.
	 * FUNCTION: Its radius grows from its start to its end radius (eased out); it fades as (1 - age) to
	 * RING_FADE_POWER. A ring with a line over 1 pixel gets an echo just inside it.
	 * WHY: Shockwaves and ripples.
	 * PRE: As ground().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void ring(Graphics2D g, Particle<HdKind> p, HdLook look)
	{
		double u = p.progress();
		double r = Motion.lerp(look.startRadius, look.endRadius, Motion.easeOut(u));
		double strength = look.alpha * Math.pow(1 - u, RING_FADE_POWER);
		double line = look.line > 0 ? look.line : RING_LINE;
		ParticlePainter base = painter.getBase();
		if (base.groundRing(g, p.x, p.y, p.z, r, (float) line, p.rgb, strength) && line > 1)
		{
			base.groundRing(g, p.x, p.y, p.z, r * RING_ECHO_SIZE, (float) line, p.rgb, strength * RING_ECHO_ALPHA);
		}
	}

	/**
	 * WHAT: A glowing mote on a curving trail (or a straight two-layer one with no path), with a halo.
	 * FUNCTION: Fades in and out.
	 * WHY: Lights that drift, gather and circle.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void mote(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double k = scale(p, x, y);
		double strength = fade(p.progress(), MOTE_FADE_IN, MOTE_FADE_OUT_FROM);
		if (p.path != null)
		{
			painter.trace(g, p.path, x, y, MOTE_LINE * k, p.rgb, strength * MOTE_TRACE_ALPHA);
		}
		else
		{
			painter.trail(g, p, x, y, look.tail > 0 ? look.tail : MOTE_TAIL, MOTE_LINE * k, p.rgb, strength);
		}
		painter.soft(g, x, y, p.size * MOTE_HALO * k, p.rgb, strength * MOTE_HALO_ALPHA);
		painter.light(g, x, y, p.size * k, p.rgb, strength);
	}

	/**
	 * WHAT: A ramp's colour at a point in a life, moved on in RAMP_STEPS steps rather than smoothly.
	 * FUNCTION: Rounds u down to the nearest step (a step of 1 at the end) and asks the ramp for that colour.
	 * WHY: Sparks, smoke and flames draw baked pictures in their ramp colour; stepping keeps the pictures needed to a
	 * few dozen, so several effects at once don't push each other out of the cache.
	 * PRE: ramp isn't null.
	 * POST: Nothing changes.
	 * RETURN: the colour, 0xRRGGBB
	 * THROWS: Nothing.
	 */
	private static int stepped(Ramp ramp, double u)
	{
		return ramp.at(Math.floor(u * RAMP_STEPS) / RAMP_STEPS);
	}

	/**
	 * WHAT: A firefly: a halo and a light that blink, and a faint trail while it's lit.
	 * FUNCTION: Fades in over FIREFLY_FADE_IN_SECONDS after it's made; never quite dark (FIREFLY_DIM).
	 * WHY: Night fireflies.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void firefly(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double k = scale(p, x, y);
		double shown = Motion.clamp(p.age / FIREFLY_FADE_IN_SECONDS);
		double bright = look.bright * shown;
		if (bright > FIREFLY_TRAIL_FROM)
		{
			painter.pathRibbon(g, p.path, x, y, FIREFLY_TRAIL * k, FIREFLY_TRAIL_RGB, FIREFLY_TRAIL_ALPHA * bright);
		}
		painter.soft(g, x, y, FIREFLY_HALO * k, FIREFLY_HALO_RGB, FIREFLY_HALO_ALPHA * bright);
		painter.light(g, x, y, FIREFLY_LIGHT * k, FIREFLY_LIGHT_RGB, FIREFLY_DIM * shown + (1 - FIREFLY_DIM) * bright);
	}

	/**
	 * WHAT: The shadow under a flat piece in the air, fainter once it's landed.
	 * FUNCTION: A ground glow in black of its shadow radius, fading with height (gone at SHADOW_FADE_HEIGHT), with its
	 * rest fade, at SHADOW_RESTING_SHARE once landed. Nothing for a shadow radius of 0.
	 * WHY: Shadows put falling pieces in the world.
	 * PRE: As ground().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void flatShadow(Graphics2D g, Particle<HdKind> p, HdLook look)
	{
		if (!(look.shadow > 0))
		{
			return;
		}
		double strength = look.shadowAlpha * (1 - Motion.clamp(p.z / SHADOW_FADE_HEIGHT)) * restFade(p)
			* (p.grounded ? SHADOW_RESTING_SHARE : 1);
		painter.groundGlow(g, p.x, p.y, 0, look.shadow, BLACK_RGB, strength);
	}

	/**
	 * WHAT: The size of a puff on the screen.
	 * FUNCTION: Its start to end radius (eased out) at the age given, measured in the world at its spot;
	 * at least MIN_PUFF_RADIUS.
	 * WHY: Every puff grows the same way.
	 * PRE: (x, y) is its screen spot; u its age as a share of its life.
	 * POST: Nothing changes.
	 * RETURN: the radius in pixels
	 * THROWS: Nothing.
	 */
	private double puffRadius(Particle<HdKind> p, HdLook look, double x, double y, double u)
	{
		double units = Motion.lerp(look.startRadius, look.endRadius, Motion.easeOut(u));
		return Math.max(MIN_PUFF_RADIUS, painter.getBase().pixels(p.x, p.y, p.z, x, y, units));
	}

	/**
	 * WHAT: The zoom scale at a particle's spot.
	 * FUNCTION: The HD painter's scaleAt().
	 * WHY: Every size drawn in pixels follows the camera.
	 * PRE: (x, y) is its screen spot.
	 * POST: Nothing changes.
	 * RETURN: the scale
	 * THROWS: Nothing.
	 */
	private double scale(Particle<HdKind> p, double x, double y)
	{
		return painter.scaleAt(p.x, p.y, p.z, x, y);
	}

	/**
	 * WHAT: How a resting thing fades near the end of its life.
	 * FUNCTION: Its remaining life over REST_FADE_SECONDS, kept to 0..1.
	 * WHY: Leaves, petals and feathers lie a while, then melt away.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0 to 1
	 * THROWS: Nothing.
	 */
	private static double restFade(Particle<HdKind> p)
	{
		return Motion.clamp((p.life - p.age) / REST_FADE_SECONDS);
	}

	/**
	 * WHAT: A fade in and out, safe with any numbers.
	 * FUNCTION: Rises to 1 over fadeIn (at once if fadeIn isn't above 0), and falls to 0 from fadeOutFrom to the end
	 * (not at all if fadeOutFrom isn't below 1); kept to 0..1.
	 * WHY: The same curve as Fades.fade(), but a plugin's odd look can't make drawing throw.
	 * PRE: u is the age as a share of the life.
	 * POST: Nothing changes.
	 * RETURN: 0 to 1
	 * THROWS: Nothing.
	 */
	private static double fade(double u, double fadeIn, double fadeOutFrom)
	{
		double rise = fadeIn > 0 ? Math.min(1, u / fadeIn) : 1;
		double fall = u > fadeOutFrom && fadeOutFrom < 1 ? 1 - (u - fadeOutFrom) / (1 - fadeOutFrom) : 1;
		return Motion.clamp(rise * fall);
	}

	/**
	 * WHAT: Adds a pair of veins to a leaf, leaving the midrib at a point.
	 * FUNCTION: One line out to each side, slanting toward the tip.
	 * WHY: Splits leaf() up.
	 * PRE: veins is in the leaf's own units.
	 * POST: veins has two more lines.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void vein(Path2D veins, double at)
	{
		veins.moveTo(at, 0);
		veins.lineTo(at + LEAF_VEIN_ALONG, LEAF_VEIN_OUT);
		veins.moveTo(at, 0);
		veins.lineTo(at + LEAF_VEIN_ALONG, -LEAF_VEIN_OUT);
	}

	/**
	 * WHAT: A gradient along a shape's length, from its base at x = -1 to its tip at x = 1.
	 * FUNCTION: A GradientPaint from one colour to the other.
	 * WHY: Leaves, petals and feathers are darker at the base.
	 * PRE: Colours are 0xRRGGBB.
	 * POST: Nothing changes.
	 * RETURN: the paint
	 * THROWS: Nothing.
	 */
	private static Paint sideways(int baseRgb, int tipRgb)
	{
		return new GradientPaint(-1, 0, Colours.colour(baseRgb, 1), 1, 0, Colours.colour(tipRgb, 1));
	}

	/**
	 * WHAT: Moves g onto a flat piece: to its spot, turned, scaled and squashed, and faded.
	 * FUNCTION: Translates to (x, y), rotates by angle, scales by k along its length and k * across across it, and
	 * sets an alpha composite at strength.
	 * WHY: Every flat piece is drawn in its own units this way.
	 * PRE: The caller saved g's settings first and restores them after.
	 * POST: g is moved and faded.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void place(Graphics2D g, double x, double y, double k, double angle, double across,
		double strength)
	{
		g.translate(x, y);
		g.rotate(angle);
		g.scale(k, k * across);
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Motion.clamp(strength)));
	}

	/**
	 * WHAT: Strokes a shape with round ends and joins.
	 * FUNCTION: Sets the stroke and colour and draws it.
	 * WHY: Veins, creases, quills and barbs.
	 * PRE: width in the units g is in now; alpha 0 to 1. The caller restores g's settings after.
	 * POST: Drawn; g's stroke and paint are changed.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void stroke(Graphics2D g, Shape shape, double width, int rgb, double alpha)
	{
		g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(Colours.colour(rgb, alpha));
		g.draw(shape);
	}

	/**
	 * WHAT: g's paint, stroke, composite and transform, saved to put back after drawing.
	 * FUNCTION: The constructor reads them; restore() sets them back.
	 * WHY: Every piece leaves g as it found it.
	 * PRE: Client thread.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Not applicable.
	 */
	private static final class Saved
	{
		/** The paint. */
		private final Paint paint;
		/** The stroke. */
		private final Stroke stroke;
		/** The composite. */
		private final Composite composite;
		/** The transform. */
		private final AffineTransform transform;

		/**
		 * WHAT: Saves g's settings.
		 * FUNCTION: Reads each one.
		 * WHY: See the class.
		 * PRE: g is not null.
		 * POST: They're saved.
		 * RETURN: Not applicable.
		 * THROWS: Nothing.
		 */
		Saved(Graphics2D g)
		{
			paint = g.getPaint();
			stroke = g.getStroke();
			composite = g.getComposite();
			transform = g.getTransform();
		}

		/**
		 * WHAT: Puts g's settings back.
		 * FUNCTION: Sets each one.
		 * WHY: See the class.
		 * PRE: g is the one saved from.
		 * POST: g is as it was.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		void restore(Graphics2D g)
		{
			g.setTransform(transform);
			g.setComposite(composite);
			g.setStroke(stroke);
			g.setPaint(paint);
		}
	}
}
