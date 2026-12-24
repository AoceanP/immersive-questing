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

/** What's being celebrated: whose story, how big and in which colour. */
final class QuestScene
{
	/** The step for the Quest cape. */
	static final int CAPE_STEP = 4;
	/** The step for a quest with five quest points or more. */
	static final int BIG_STEP = 3;
	/** The step for a quest with four quest points. */
	static final int MIDDLE_STEP = 2;
	/** The step when the size doesn't follow the quest. */
	static final int USUAL_STEP = 1;
	/** How big the light is at each step. */
	private static final double[] LIGHT_SIZES =
	{
		0.86, 1, 1.12, 1.24, 1.42
	};
	/** How much there is of everything at each step. */
	private static final double[] AMOUNT_SHARES =
	{
		0.7, 1, 1.25, 1.6, 2.1
	};
	/** The least and the most the size setting changes how much there is and how fast it flies. */
	private static final Range GENTLE_SIZES = new Range(0.5, 1.5);

	/** The quest's story. */
	final Story story;
	/** From 0 for one quest point to 4 for the Quest cape. */
	final int step;
	/** The size setting, where 1 is normal. */
	final double wide;
	/** The colour of the light. */
	final int rgb;

	/** Holds the facts. */
	QuestScene(Story story, int step, double wide, int rgb)
	{
		this.story = Checks.notNull(story, "story");
		this.step = (int) Checks.inRange(step, 0, CAPE_STEP, "step");
		this.wide = Checks.above(wide, 0, "wide");
		this.rgb = rgb;
	}

	/** The step for some quest points. */
	static int stepOf(int points)
	{
		if (points >= Milestones.BIG_QUEST_POINTS)
		{
			return points >= Milestones.HUGE_QUEST_POINTS ? BIG_STEP : MIDDLE_STEP;
		}
		return points > 1 ? USUAL_STEP : 0;
	}

	/** How far rings and glows on the ground reach. */
	double reach()
	{
		return LIGHT_SIZES[step] * wide;
	}

	/** How hard things are thrown. */
	double push()
	{
		return LIGHT_SIZES[step] * gentle();
	}

	/** How much there is of everything. */
	double amount()
	{
		return AMOUNT_SHARES[step] * Math.sqrt(gentle());
	}

	/** The size setting without its extremes, so the screen is never empty or full. */
	double gentle()
	{
		return Words.inside(wide, GENTLE_SIZES.low, GENTLE_SIZES.high);
	}
}
