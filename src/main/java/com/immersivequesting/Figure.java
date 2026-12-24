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
import com.immersivequesting.kit.paint.Colours;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** A game model painted once, the way the book shows it, and kept as a picture. */
final class Figure
{
	/** How far down the book is looked at, in radians. */
	static final double LOOK_ANGLE = 0.79;
	/** How up and down look from there. */
	static final double LOOK_COS = Math.cos(LOOK_ANGLE);
	/** How near and far look from there. */
	static final double LOOK_SIN = Math.sin(LOOK_ANGLE);
	/** The longest side of a picture, in pixels. */
	static final double LONGEST_SIDE = 330;
	/** The empty edge round a model, in its own units. */
	static final double EDGE_UNITS = 2;
	/** How bright a side in the shade is. */
	static final double SHADE_LIGHT = 0.78;
	/** How much brighter a side in the light is. */
	static final double SUN_LIGHT = 0.5;
	/** Where the light comes from: the left, the front and above. */
	private static final Vec SUN_SIDE = new Vec(-0.45, -0.55, 0.7);
	/** The thin line that hides the gaps between triangles. */
	private static final BasicStroke SEAM_STROKE = new BasicStroke(0.6f, BasicStroke.CAP_ROUND,
		BasicStroke.JOIN_ROUND);
	/** How much of a model's depth counts for how high it looks. */
	static final double DEPTH_SHARE = 0.6;

	/** One triangle, ready to paint. */
	private static final class Flat
	{
		/** How far away it is. */
		private final double depth;
		/** Its outline. */
		private final Path2D outline;
		/** Its colour in this light. */
		private final Color colour;
		/** How solid it is. */
		private final double solid;

		/** Holds the triangle. */
		private Flat(double depth, Path2D outline, Color colour, double solid)
		{
			this.depth = depth;
			this.outline = outline;
			this.colour = colour;
			this.solid = solid;
		}
	}

	/** The picture. */
	final Picture picture;
	/** How wide the picture is, in the model's units. */
	final double wide;
	/** How high the picture is, in the model's units. */
	final double high;
	/** How far down the picture the model's foot is, in the model's units. */
	final double foot;

	/** Paints a model, turned round by an angle in radians. */
	Figure(GameShape shape, double turn)
	{
		Checks.notNull(shape, "shape");
		double reach = shape.reach;
		wide = reach * 2 + EDGE_UNITS * 2;
		foot = shape.high * LOOK_COS + reach * LOOK_SIN + EDGE_UNITS;
		high = foot + reach * LOOK_SIN + EDGE_UNITS;
		double fine = LONGEST_SIDE / Math.max(wide, high);
		BufferedImage image = new BufferedImage(Math.max(1, (int) Math.ceil(wide * fine)),
			Math.max(1, (int) Math.ceil(high * fine)), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.setStroke(SEAM_STROKE);
		for (Flat flat : seen(shape, turn, fine))
		{
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) flat.solid));
			g.setColor(flat.colour);
			g.fill(flat.outline);
			if (flat.solid == 1)
			{
				g.draw(flat.outline);
			}
		}
		g.dispose();
		picture = new Picture(image);
	}

	/** The triangles that face you, furthest first. */
	private List<Flat> seen(GameShape shape, double turn, double fine)
	{
		double cos = Math.cos(turn);
		double sin = Math.sin(turn);
		List<Flat> list = new ArrayList<>();
		for (GameShape.Face face : shape.faces)
		{
			Vec way = turned(face.normal, cos, sin);
			if (way.z * LOOK_SIN - way.y * LOOK_COS <= 0)
			{
				continue;
			}
			double depth = 0;
			Path2D outline = new Path2D.Double();
			for (int i = 0; i < GameShape.FACE_CORNERS; i++)
			{
				Vec corner = turned(face.corners[i], cos, sin);
				depth += corner.y * LOOK_COS - corner.z * LOOK_SIN;
				double x = (corner.x + wide / 2) * fine;
				double y = (foot - corner.y * LOOK_SIN - corner.z * LOOK_COS) * fine;
				if (i == 0)
				{
					outline.moveTo(x, y);
				}
				else
				{
					outline.lineTo(x, y);
				}
			}
			outline.closePath();
			double sun = Math.max(0, way.x * SUN_SIDE.x + way.y * SUN_SIDE.y + way.z * SUN_SIDE.z);
			list.add(new Flat(depth, outline, Colours.colour(Colours.shade(face.rgb, SHADE_LIGHT + SUN_LIGHT * sun), 1),
				face.solid));
		}
		list.sort((a, b) -> Double.compare(b.depth, a.depth));
		return list;
	}

	/** A spot or a direction, turned round the middle. */
	private static Vec turned(Vec at, double cos, double sin)
	{
		return new Vec(at.x * cos - at.y * sin, at.x * sin + at.y * cos, at.z);
	}
}
