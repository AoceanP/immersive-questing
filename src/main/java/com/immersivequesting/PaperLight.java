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
import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/** A loose page or a scrap of paper that rocks as it falls. */
final class PaperLight extends Drifter
{
	/** How fast it appears, in seconds. */
	static final double APPEAR_SECONDS = 0.12;
	/** How long it lies on the ground, in seconds. */
	static final double LANDED_SECONDS = 0.9;
	/** How wide a page is for its height. */
	static final double PAGE_SHAPE = 0.8;
	/** How wide a scrap is for its height. */
	static final double SCRAP_SHAPE = 0.7;
	/** How thin it looks when it's almost edge on. */
	static final double THINNEST_SIDE = 0.12;
	/** How it lies on the ground. */
	static final double LYING_SIDE = 0.45;
	/** How fast it rocks. */
	static final double ROCK_RATE = 1.9;
	/** How far it rocks, in radians. */
	static final double ROCK_REACH = 0.5;
	/** How little a page turns, next to a scrap. */
	static final double PAGE_TURN = 0.12;
	/** How bright it is edge on. */
	static final double EDGE_LIGHT = 0.78;
	/** How much brighter it is from the front. */
	static final double FRONT_LIGHT = 0.26;
	/** The colour of the ink. */
	static final int INK_RGB = 0x50341A;
	/** How strong the ink is. */
	static final double INK_STRENGTH = 0.55;
	/** How thick the ink is, next to the page. */
	static final double INK_LINE = 0.09;
	/** The thinnest the ink is, in pixels. */
	static final double THINNEST_INK = 0.55;
	/** How far left of the middle every line of writing starts. */
	static final double WRITING_LEFT = 0.7;
	/** The height over which its shadow fades. */
	static final double SHADOW_HEIGHT = 260;
	/** How strong its shadow is. */
	static final double SHADOW_STRENGTH = 0.2;
	/** How much of the shadow is left under paper that lies still. */
	static final double LYING_SHADOW = 0.45;
	/** The lines of writing on a page: how far down, and where each one ends. */
	private static final double[][] WRITING_LINES =
	{
		{
			-0.6, 0.7
		},
		{
			-0.2, 0.7
		},
		{
			0.2, 0.7
		},
		{
			0.6, 0.2
		}
	};

	/** Whether it's a page with writing on it. */
	private final boolean page;
	/** Half its height. */
	private final double size;
	/** How fast it turns. */
	private final double spinRate;
	/** How fast it flips over. */
	private final double flipRate;
	/** Its colour. */
	private final int rgb;

	/** Lets go of a sheet. */
	PaperLight(boolean page, Vec from, Vec speed, Fall fall, double life, double size, double startAngle,
		double spinRate, double flipRate, int rgb)
	{
		super(life, from, speed, fall, startAngle, LANDED_SECONDS);
		this.page = page;
		this.size = size;
		this.spinRate = spinRate;
		this.flipRate = flipRate;
		this.rgb = rgb;
	}

	/** Draws its shadow. */
	@Override
	void drawGround(Graphics2D g, HdPainter painter)
	{
		painter.groundGlow(g, x, y, 0, size, Colours.BLACK_RGB, SHADOW_STRENGTH * (1 - Motion.clamp(z / SHADOW_HEIGHT))
			* fading() * (hasLanded() ? LYING_SHADOW : 1));
	}

	/** Draws the sheet. */
	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		Point2D at = painter.project(x, y, z);
		if (at == null)
		{
			return;
		}
		double high = size * painter.scaleAt(x, y, z, at.getX(), at.getY());
		double strength = Math.min(1, age() / APPEAR_SECONDS) * fading();
		double seen = hasLanded() ? LYING_SIDE : Math.cos(startAngle + airSeconds() * flipRate);
		double side = Math.max(THINNEST_SIDE, Math.abs(seen));
		double angle = Math.sin(airSeconds() * ROCK_RATE + startAngle) * ROCK_REACH
			+ (startAngle + airSeconds() * spinRate) * (page ? PAGE_TURN : 1);
		double wide = high * (page ? PAGE_SHAPE : SCRAP_SHAPE);
		Path2D sheet = new Path2D.Double();
		spot(sheet, at, angle, -wide, -high * side, true);
		spot(sheet, at, angle, wide, -high * side, false);
		spot(sheet, at, angle, wide, high * side, false);
		spot(sheet, at, angle, -wide, high * side, false);
		sheet.closePath();
		g.setColor(Colours.colour(Colours.shade(rgb, EDGE_LIGHT + FRONT_LIGHT * Math.abs(seen)), strength));
		g.fill(sheet);
		if (!page)
		{
			return;
		}
		for (double[] line : WRITING_LINES)
		{
			spot(sheet, at, angle, -wide * WRITING_LEFT, high * line[0] * side, true);
			spot(sheet, at, angle, wide * line[1], high * line[0] * side, false);
		}
		g.setColor(Colours.colour(INK_RGB, strength * INK_STRENGTH));
		g.setStroke(new BasicStroke((float) Math.max(THINNEST_INK, high * INK_LINE)));
		g.draw(sheet);
	}

	/** Adds a spot of the sheet, turned round its middle. */
	private static void spot(Path2D path, Point2D middle, double angle, double right, double down, boolean first)
	{
		double atX = middle.getX() + Math.cos(angle) * right - Math.sin(angle) * down;
		double atY = middle.getY() + Math.sin(angle) * right + Math.cos(angle) * down;
		if (first)
		{
			path.moveTo(atX, atY);
		}
		else
		{
			path.lineTo(atX, atY);
		}
	}
}
