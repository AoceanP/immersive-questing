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
import java.util.List;
import java.util.function.Function;

/** Puts a story's models on the pages: the star in the middle, the others round it. */
final class StoryLayout
{
	/** Places for people: across, then up the page. The best comes first. */
	private static final double[][] SIDE_SPOTS =
	{
		{
			-35, -4
		},
		{
			35, -4
		},
		{
			-57, 15
		},
		{
			57, 15
		},
		{
			-24, 33
		},
		{
			24, 33
		},
		{
			0, 37
		}
	};
	/** Places for scenery. */
	private static final double[][] BACK_SPOTS =
	{
		{
			-34, 32
		},
		{
			34, 32
		},
		{
			0, 37
		},
		{
			-58, 16
		},
		{
			58, 16
		}
	};
	/** Two pieces are never closer than this. */
	static final double CLOSEST_SPOTS = 16;
	/** How far up the page the small things in front are. */
	static final double FRONT_ROW = -36;
	/** How far apart small things are at most. */
	static final double ITEM_GAP = 27;
	/** How wide the row of small things is at most. */
	static final double ITEM_ROW = 104;
	/** How far things are turned, so they don't look flat. */
	static final double SMALL_TURN = 0.35;
	/** With more small things than this, they're a bit smaller. */
	static final int FEW_ITEMS = 3;
	/** How tall a small thing is. */
	static final double ITEM_HEIGHT = 19;
	/** How tall it is when there are many. */
	static final double CROWDED_HEIGHT = 17;
	/** How much wider than tall a small thing may be. */
	static final double ITEM_EXTRA = 5;
	/** How tall an item is as the star. */
	static final double STAR_ITEM_HEIGHT = 40;
	/** How wide it is at most. */
	static final double STAR_ITEM_WIDTH = 52;
	/** How far up the page it is. */
	static final double STAR_ITEM_UP = -2;
	/** How tall a person of the usual size stands. */
	static final double PERSON_HEIGHT = 56;
	/** How high the model of that person is in the game. */
	static final double PERSON_MODEL = 190;
	/** The shortest and the tallest a creature stands. */
	private static final Range PERSON_HEIGHTS = new Range(24, 82);
	/** How wide someone beside the star is at most. */
	static final double PERSON_WIDTH = 46;
	/** How tall scenery of the usual size stands. */
	static final double SCENERY_HEIGHT = 66;
	/** How high the model of that scenery is in the game. */
	static final double SCENERY_MODEL = 256;
	/** How much of a difference in size is left, so a tower fits beside a pot. */
	static final double SCENERY_POWER = 0.45;
	/** The shortest and the tallest scenery stands. */
	private static final Range SCENERY_HEIGHTS = new Range(22, 84);
	/** How wide scenery is at most. */
	static final double SCENERY_WIDTH = 56;
	/** How much taller the star is than it would be beside one. */
	static final double STAR_SCALE = 1.18;
	/** The shortest and the tallest the star stands. */
	private static final Range STAR_HEIGHTS = new Range(44, 90);
	/** How wide the star is at most. */
	static final double STAR_WIDTH = 104;
	/** A star this much wider than high stands further back. */
	static final double BROAD_SHAPE = 1.3;
	/** How far back that is. */
	static final double BROAD_STAR_UP = 6;
	/** How far a long star is turned, such as a dragon. */
	static final double LONG_STAR_TURN = -0.8;
	/** How far something long beside the star is turned. */
	static final double LONG_SIDE_TURN = 0.95;
	/** Further out than this counts as the edge of the page. */
	static final double PAGE_EDGE = 50;
	/** How much of their height people keep at the edge. */
	static final double EDGE_SHARE = 0.92;
	/** How much of it they keep nearer to the star. */
	static final double NEAR_SHARE = 0.96;
	/** A model this much deeper than wide is long. */
	static final double LONG_BY_WIDTH = 1.35;
	/** It's also this much deeper than high. */
	static final double LONG_BY_HEIGHT = 1.1;
	/** How much of its depth you see across the page when it's turned. */
	static final double DEPTH_ACROSS = 0.8;
	/** How much of its depth you see as height, because you look down on it. */
	static final double DEPTH_AS_HEIGHT = 0.4;

	/** The story's small things, apart from the star. */
	private final List<StoryPart> small = new ArrayList<>();
	/** The places that are taken. */
	private final List<double[]> taken = new ArrayList<>();
	/** The story. */
	private final Story story;

	/** Starts on a story. */
	private StoryLayout(Story story)
	{
		this.story = Checks.notNull(story, "story");
		for (int i = 1; i < story.parts.size(); i++)
		{
			if (story.parts.get(i).kind == StoryPart.Kind.ITEM)
			{
				small.add(story.parts.get(i));
			}
		}
	}

	/** Puts the first models of a story on the pages. A model that couldn't be loaded is left out. */
	static List<StoryPiece> lay(Story story, int most, Function<StoryPart, GameShape> shapes)
	{
		StoryLayout layout = new StoryLayout(story);
		List<StoryPiece> pieces = new ArrayList<>();
		for (StoryPart part : story.parts.subList(0, Math.min(most, story.parts.size())))
		{
			GameShape shape = shapes.apply(part);
			if (shape != null)
			{
				pieces.add(layout.place(part, shape));
			}
		}
		return pieces;
	}

	/** Finds a place for one model. */
	private StoryPiece place(StoryPart part, GameShape shape)
	{
		if (part.placed)
		{
			return piece(part, shape, part.across, part.up, 0, 0);
		}
		boolean star = part == story.parts.get(0);
		if (part.kind == StoryPart.Kind.ITEM)
		{
			if (star)
			{
				return piece(part, shape, 0, STAR_ITEM_UP, fit(shape, STAR_ITEM_HEIGHT, STAR_ITEM_WIDTH), SMALL_TURN);
			}
			double gap = Math.min(ITEM_GAP, ITEM_ROW / Math.max(1, small.size() - 1));
			double tall = small.size() > FEW_ITEMS ? CROWDED_HEIGHT : ITEM_HEIGHT;
			return piece(part, shape, (small.indexOf(part) - (small.size() - 1) / 2.0) * gap, FRONT_ROW,
				fit(shape, tall, tall + ITEM_EXTRA), SMALL_TURN);
		}
		boolean person = part.kind == StoryPart.Kind.NPC;
		double tall = person ? PERSON_HEIGHTS.keep(PERSON_HEIGHT * Math.sqrt(shape.high / PERSON_MODEL))
			: SCENERY_HEIGHTS.keep(SCENERY_HEIGHT * Math.pow(shape.high / SCENERY_MODEL, SCENERY_POWER));
		if (star)
		{
			boolean broad = shape.wide > shape.high * BROAD_SHAPE || isLong(shape);
			return piece(part, shape, 0, broad ? BROAD_STAR_UP : 0,
				fit(shape, STAR_HEIGHTS.keep(tall * STAR_SCALE), STAR_WIDTH), isLong(shape) ? LONG_STAR_TURN : 0);
		}
		double[] spot = free(person ? SIDE_SPOTS : BACK_SPOTS);
		double side = Math.signum(spot[0]);
		double share = Math.abs(spot[0]) > PAGE_EDGE ? EDGE_SHARE : NEAR_SHARE;
		double height = person ? fit(shape, tall * share, PERSON_WIDTH) : fit(shape, tall, SCENERY_WIDTH);
		return piece(part, shape, spot[0], spot[1], height,
			isLong(shape) ? (side == 0 ? 1 : side) * LONG_SIDE_TURN : side * SMALL_TURN);
	}

	/** Makes the piece. What the story says itself comes first. */
	private static StoryPiece piece(StoryPart part, GameShape shape, double across, double up, double tall, double turn)
	{
		return new StoryPiece(part, shape, across, up, part.tall == null ? tall : part.tall,
			part.turn == null ? turn : part.turn);
	}

	/** Whether a model is much longer than it's wide and high, such as a dragon. */
	private static boolean isLong(GameShape shape)
	{
		return shape.deep > shape.wide * LONG_BY_WIDTH && shape.deep > shape.high * LONG_BY_HEIGHT;
	}

	/** The height at which a model is no wider than this. */
	private static double fit(GameShape shape, double tall, double wide)
	{
		double broad = isLong(shape) ? shape.deep * DEPTH_ACROSS : shape.wide;
		double seen = Math.max(shape.high, shape.deep * DEPTH_AS_HEIGHT);
		return Math.min(tall, tall * wide / Math.max(1, broad * tall / seen));
	}

	/** The best place that's free, or the last one if none are. */
	private double[] free(double[][] spots)
	{
		double[] found = spots[spots.length - 1];
		for (double[] spot : spots)
		{
			if (taken.stream().noneMatch(other -> Math.hypot(other[0] - spot[0], other[1] - spot[1]) < CLOSEST_SPOTS))
			{
				found = spot;
				break;
			}
		}
		taken.add(found);
		return found;
	}
}
