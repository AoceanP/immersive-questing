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

/** How the game builds a piece of scenery, from scenery.txt. RuneLite doesn't tell plugins this. */
final class SceneryBuild
{
	/** Where a line has the id. */
	private static final int ID_FIELD = 0;
	/** Where it has the animation. */
	private static final int POSE_FIELD = 1;
	/** Where it has the models. */
	private static final int MODELS_FIELD = 2;
	/** Where it has the old colours. */
	private static final int OLD_FIELD = 3;
	/** Where it has the new colours. */
	private static final int NEW_FIELD = 4;
	/** Where it has the width, height and depth. */
	private static final int SIZE_FIELD = 5;
	/** How many sizes there are. */
	private static final int SIZE_COUNT = 3;
	/** Means there's nothing in a field. */
	private static final String NOTHING_THERE = "-";

	/** Its number in the game. */
	final int id;
	/** The animation it stands in, or StoryPart.NO_POSE. */
	final int pose;
	/** Its models. */
	final int[] models;
	/** The colours that are changed. */
	final short[] from;
	/** What they're changed to. */
	final short[] to;
	/** Its width, height and depth, where 128 is normal. */
	final int[] size;

	/** Reads one line. */
	private SceneryBuild(String[] fields)
	{
		id = Integer.parseInt(fields[ID_FIELD]);
		pose = Integer.parseInt(fields[POSE_FIELD]);
		models = numbers(fields[MODELS_FIELD]);
		from = shorts(fields[OLD_FIELD]);
		to = shorts(fields[NEW_FIELD]);
		size = numbers(fields[SIZE_FIELD]);
		Checks.inRange(size.length, SIZE_COUNT, SIZE_COUNT, "sizes");
	}

	/** Reads one from its line. */
	static SceneryBuild read(String line)
	{
		return new SceneryBuild(Checks.notNull(line, "line").split(" "));
	}

	/** Whole numbers with commas between them. */
	private static int[] numbers(String text)
	{
		if (NOTHING_THERE.equals(text))
		{
			return new int[0];
		}
		String[] parts = text.split(",");
		int[] numbers = new int[parts.length];
		for (int i = 0; i < parts.length; i++)
		{
			numbers[i] = Integer.parseInt(parts[i]);
		}
		return numbers;
	}

	/** The same, as the game's colours. */
	private static short[] shorts(String text)
	{
		int[] numbers = numbers(text);
		short[] colours = new short[numbers.length];
		for (int i = 0; i < numbers.length; i++)
		{
			colours[i] = (short) numbers[i];
		}
		return colours;
	}
}
