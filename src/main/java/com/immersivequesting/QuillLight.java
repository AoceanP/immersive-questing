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
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/** A quill that flies up out of the book and writes a golden line across the sky. */
final class QuillLight extends TrailedLight
{
	/** How far it arcs up on the way. */
	static final double ARC_HEIGHT = 26;
	/** How fast it wiggles, as if it's writing. */
	static final double WIGGLE_RATE = 24;
	/** How far it wiggles. */
	static final double WIGGLE_HEIGHT = 5;
	/** How many glitters it leaves a second. */
	static final double GLITTER_RATE = 50;
	/** How fast the glitters spread. */
	private static final Range GLITTER_SPEED = Range.around(14);
	/** How fast the glitters sink. */
	private static final Range GLITTER_SINK = new Range(-40, -10);
	/** How many remembered spots back it looks to see which way it flies. */
	static final int LOOK_BACK = 3;
	/** How far the feather leans, in radians. */
	static final double FEATHER_LEAN = 0.35;
	/** The feather's colour. */
	private static final Color FEATHER_COLOUR = new Color(0xFBF5E6);
	/** The colour of its outline. */
	private static final Color OUTLINE_COLOUR = new Color(0x2A1C10);
	/** The line round it. */
	private static final BasicStroke OUTLINE_STROKE = new BasicStroke(0.9f, BasicStroke.CAP_ROUND,
		BasicStroke.JOIN_ROUND);
	/** The feather. */
	private static final Path2D FEATHER_SHAPE = new Path2D.Double();
	/** Its shaft. */
	private static final Path2D SHAFT_SHAPE = new Path2D.Double();

	static
	{
		FEATHER_SHAPE.moveTo(0, 0);
		FEATHER_SHAPE.quadTo(-12, -9, -32, -5);
		FEATHER_SHAPE.quadTo(-20, 5, 0, 0);
		SHAFT_SHAPE.moveTo(3, 1);
		SHAFT_SHAPE.lineTo(-26, -4);
	}

	/** Makes the glitter. */
	private final HdBits bits;
	/** Where it starts. */
	private final Vec from;
	/** Where it ends. */
	private final Vec to;
	/** Where in its wiggle it starts. */
	private final double phase;

	/** Sends off a quill. */
	QuillLight(HdBits bits, Vec from, Vec to, double life, int rgb)
	{
		super(life, rgb, new Style(0, 2.6, 20, 0.95, 0.01, 0.99));
		this.bits = bits;
		this.from = from;
		this.to = to;
		phase = bits.anyAngle();
	}

	/** Flies up, slower and slower. */
	@Override
	void place(double dt)
	{
		double u = Motion.easeOut(progress());
		x = Motion.lerp(from.x, to.x, u);
		y = Motion.lerp(from.y, to.y, u);
		z = Motion.lerp(from.z, to.z, u) + Math.sin(u * Math.PI) * ARC_HEIGHT
			+ Math.sin(age() * WIGGLE_RATE + phase) * WIGGLE_HEIGHT * (1 - u);
		for (int i = due(GLITTER_RATE, dt); i > 0; i--)
		{
			bits.glitter(new Vec(x, y, z), new Vec(bits.any(GLITTER_SPEED), bits.any(GLITTER_SPEED),
				bits.any(GLITTER_SINK)), rgb);
		}
	}

	/** Bright all the way. */
	@Override
	double strength()
	{
		return 1;
	}

	/** Draws the line, its light and the feather. */
	@Override
	void drawAt(Graphics2D g, HdPainter painter, double atX, double atY, double scale, double strength)
	{
		super.drawAt(g, painter, atX, atY, scale, strength);
		painter.light(g, atX, atY, 5 * scale, HdBits.paler(rgb, 0.4), 1);
		Point2D before = path.size() < LOOK_BACK ? null : painter.project(path.x(path.size() - LOOK_BACK),
			path.y(path.size() - LOOK_BACK), path.z(path.size() - LOOK_BACK));
		if (before == null)
		{
			return;
		}
		AffineTransform saved = g.getTransform();
		g.translate(atX, atY);
		g.rotate(Math.atan2(atY - before.getY(), atX - before.getX()) + FEATHER_LEAN);
		g.scale(scale, scale);
		g.setColor(FEATHER_COLOUR);
		g.fill(FEATHER_SHAPE);
		g.setColor(OUTLINE_COLOUR);
		g.setStroke(OUTLINE_STROKE);
		g.draw(FEATHER_SHAPE);
		g.draw(SHAFT_SHAPE);
		g.setTransform(saved);
	}
}
