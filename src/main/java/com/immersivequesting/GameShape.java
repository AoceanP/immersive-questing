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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** One of the game's models as triangles: x right, y away from you, z up. It stands on 0, with its middle at 0. */
final class GameShape
{
	/** How many corners a triangle has. */
	static final int FACE_CORNERS = 3;
	/** Colours whose red, green and blue add up to less than this are a creature's own shadow. */
	static final int SHADOW_TOTAL = 40;
	/** A shadow lies within this share of the height from the floor. */
	static final double SHADOW_SHARE = 0.06;
	/** Or within this many units. */
	static final double SHADOW_HEIGHT = 3;
	/** Scenery's faces below this lie on the floor. The game hides them: they only mark where you can click. */
	static final double MARK_HEIGHT = 1;
	/** The share of the height a mouth is above. */
	static final double MOUTH_HEIGHT = 0.4;
	/** How far to the side a mouth can be, as a share of the height. */
	static final double MOUTH_SIDE = 0.25;
	/** How many corners of the model a mouth is the middle of. */
	static final int MOUTH_CORNERS = 12;

	/** One triangle. */
	static final class Face
	{
		/** Its corners. */
		final Vec[] corners;
		/** Its colour. */
		final int rgb;
		/** How solid it is: 1 can't be seen through. */
		final double solid;
		/** Which way it faces, as a direction of length 1. */
		Vec normal;

		/** Holds a triangle. */
		Face(Vec a, Vec b, Vec c, int rgb, double solid)
		{
			corners = new Vec[FACE_CORNERS];
			corners[0] = a;
			corners[1] = b;
			corners[2] = c;
			this.rgb = rgb;
			this.solid = solid;
			Vec n = cross(minus(b, a), minus(c, a));
			double length = Math.sqrt(dot(n, n));
			normal = length > 0 ? new Vec(n.x / length, n.y / length, n.z / length) : n;
		}

		/** Moves it. */
		private void move(double x, double y, double z)
		{
			for (int i = 0; i < FACE_CORNERS; i++)
			{
				corners[i] = new Vec(corners[i].x + x, corners[i].y + y, corners[i].z + z);
			}
		}

		/** Its highest corner. */
		private double top()
		{
			return Math.max(corners[0].z, Math.max(corners[1].z, corners[2].z));
		}
	}

	/** The room some triangles take up. */
	private static final class Box
	{
		/** The lowest x, y and z. */
		private final double[] low = new double[FACE_CORNERS];
		/** The highest x, y and z. */
		private final double[] most = new double[FACE_CORNERS];

		/** Measures them. */
		private Box(List<Face> faces)
		{
			Arrays.fill(low, Double.MAX_VALUE);
			Arrays.fill(most, -Double.MAX_VALUE);
			for (Face face : faces)
			{
				for (Vec corner : face.corners)
				{
					stretch(0, corner.x);
					stretch(1, corner.y);
					stretch(2, corner.z);
				}
			}
		}

		/** Makes room for one number. */
		private void stretch(int way, double number)
		{
			low[way] = Math.min(low[way], number);
			most[way] = Math.max(most[way], number);
		}
	}

	/** Its triangles. */
	final List<Face> faces;
	/** How wide it is. */
	final double wide;
	/** How deep it is. */
	final double deep;
	/** How high it is. */
	final double high;
	/** How far it reaches from its middle. */
	final double reach;

	/** Tidies up some triangles: they're put on the ground, and flat marks and black shadows go. */
	GameShape(List<Face> all, StoryPart.Kind kind)
	{
		Checks.atLeast(all.size(), 1, "faces");
		Box box = new Box(all);
		double volume = 0;
		for (Face face : all)
		{
			face.move(-(box.low[0] + box.most[0]) / 2, -(box.low[1] + box.most[1]) / 2, -box.low[2]);
			volume += dot(face.corners[0], cross(minus(face.corners[1], face.corners[0]),
				minus(face.corners[2], face.corners[0])));
		}
		double shadowTop = Math.max(SHADOW_HEIGHT, (box.most[2] - box.low[2]) * SHADOW_SHARE);
		List<Face> kept = new ArrayList<>();
		for (Face face : all)
		{
			boolean mark = kind == StoryPart.Kind.SCENERY && face.top() < MARK_HEIGHT;
			boolean shadow = kind == StoryPart.Kind.NPC && isBlack(face.rgb) && face.top() < shadowTop;
			if (!mark && !shadow)
			{
				kept.add(face);
			}
		}
		faces = kept.isEmpty() ? all : kept;
		Box left = new Box(faces);
		double far = 0;
		for (Face face : faces)
		{
			face.move(0, 0, -left.low[2]);
			if (volume < 0)
			{
				face.normal = new Vec(-face.normal.x, -face.normal.y, -face.normal.z);
			}
			for (Vec corner : face.corners)
			{
				far = Math.max(far, Math.hypot(corner.x, corner.y));
			}
		}
		wide = left.most[0] - left.low[0];
		deep = left.most[1] - left.low[1];
		high = Math.max(1, left.most[2] - left.low[2]);
		reach = far;
	}

	/** Whether a colour is as dark as a creature's own shadow. */
	private static boolean isBlack(int rgb)
	{
		return (rgb >> 16 & 255) + (rgb >> 8 & 255) + (rgb & 255) < SHADOW_TOTAL;
	}

	/** The way from one spot to another. */
	private static Vec minus(Vec to, Vec from)
	{
		return new Vec(to.x - from.x, to.y - from.y, to.z - from.z);
	}

	/** The direction at right angles to two others. */
	private static Vec cross(Vec a, Vec b)
	{
		return new Vec(a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x);
	}

	/** How much two directions agree. */
	private static double dot(Vec a, Vec b)
	{
		return a.x * b.x + a.y * b.y + a.z * b.z;
	}

	/** How high it looks on the pages, in its own units. Its depth counts a little. */
	double looksHigh()
	{
		return high * Figure.LOOK_COS + reach * Figure.LOOK_SIN * Figure.DEPTH_SHARE;
	}

	/** A monster's mouth: the part of its upper half that sticks out furthest to the front. */
	Vec mouth()
	{
		List<Vec> front = new ArrayList<>();
		for (Face face : faces)
		{
			for (Vec corner : face.corners)
			{
				if (corner.z > high * MOUTH_HEIGHT && Math.abs(corner.x) < high * MOUTH_SIDE)
				{
					front.add(corner);
				}
			}
		}
		front.sort((a, b) -> Double.compare(a.y, b.y));
		int count = Math.min(MOUTH_CORNERS, front.size());
		double x = 0;
		double y = 0;
		double z = 0;
		for (Vec corner : front.subList(0, count))
		{
			x += corner.x / count;
			y += corner.y / count;
			z += corner.z / count;
		}
		return count == 0 ? new Vec(0, 0, high) : new Vec(x, y, z);
	}
}
