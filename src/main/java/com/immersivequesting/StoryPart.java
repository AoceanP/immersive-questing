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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One of the game's own models in a story, as stories.txt writes it: "n4626~808:-28:-18*50@-0.3". */
final class StoryPart
{
	/** What kind of model it is. */
	enum Kind
	{
		/** A person or a creature. */
		NPC,
		/** Scenery. */
		SCENERY,
		/** An item. */
		ITEM
	}

	/** Kind and id, then what can be left out: ~how it stands, :across:up the page, *how tall, @how far it turns. */
	private static final Pattern PART_PATTERN = Pattern.compile(
		"([noi])(\\d+)(?:~(\\d+))?(?::(-?\\d+):(-?\\d+))?(?:\\*([\\d.]+))?(?:@(-?[\\d.]+))?");
	/** Where the pattern has the kind. */
	private static final int KIND_GROUP = 1;
	/** Where it has the id. */
	private static final int ID_GROUP = 2;
	/** Where it has how it stands. */
	private static final int POSE_GROUP = 3;
	/** Where it has how far across the pages it is. */
	private static final int ACROSS_GROUP = 4;
	/** Where it has how far up the pages it is. */
	private static final int UP_GROUP = 5;
	/** Where it has how tall it is. */
	private static final int TALL_GROUP = 6;
	/** Where it has how far it's turned. */
	private static final int TURN_GROUP = 7;
	/** Means the game's model stands still. */
	static final int NO_POSE = -1;

	/** What kind of model it is. */
	final Kind kind;
	/** Its number in the game. */
	final int id;
	/** The animation it stands in, or NO_POSE. */
	final int pose;
	/** Whether its place on the pages is given. */
	final boolean placed;
	/** How far across the pages it stands, when that's given. */
	final double across;
	/** How far up the pages it stands, when that's given. */
	final double up;
	/** How tall it stands, or null to work it out. */
	final Double tall;
	/** How far it's turned, in radians, or null to work it out. */
	final Double turn;

	/** Reads one from its text. */
	private StoryPart(Matcher found)
	{
		char letter = found.group(KIND_GROUP).charAt(0);
		kind = letter == 'n' ? Kind.NPC : letter == 'o' ? Kind.SCENERY : Kind.ITEM;
		id = Integer.parseInt(found.group(ID_GROUP));
		pose = found.group(POSE_GROUP) == null ? NO_POSE : Integer.parseInt(found.group(POSE_GROUP));
		placed = found.group(ACROSS_GROUP) != null;
		across = placed ? Integer.parseInt(found.group(ACROSS_GROUP)) : 0;
		up = placed ? Integer.parseInt(found.group(UP_GROUP)) : 0;
		tall = number(found.group(TALL_GROUP));
		turn = number(found.group(TURN_GROUP));
	}

	/** Reads a part from its text. */
	static StoryPart read(String text)
	{
		Matcher found = PART_PATTERN.matcher(Checks.notNull(text, "text"));
		if (!found.matches())
		{
			throw new IllegalArgumentException("Not a story part: " + text);
		}
		return new StoryPart(found);
	}

	/** A number, or null when it's left out. */
	private static Double number(String text)
	{
		return text == null ? null : Double.valueOf(text);
	}

	/** The name its model is kept under. */
	String key()
	{
		return kind + " " + id;
	}
}
