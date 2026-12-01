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

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.client.util.Text;

/**
 * WHAT: The quest point milestones, and reading the game's "quest complete" chat line.
 * FUNCTION: crossed() takes your quest points before and after a change and returns a chat line for every
 * milestone you just passed. completedQuest() pulls the quest's name out of the game's own message, like
 * "Congratulations, you've completed a quest: Cook's Assistant".
 * WHY: Kept apart from the plugin as plain logic, so it can all be tested without a game client.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Milestones
{
	/** Quest points that open something new in the game, and what they open. */
	static final int CHAMPIONS_GUILD_POINTS = 32;
	static final int HEROES_QUEST_POINTS = 55;
	static final int LEGENDS_QUEST_POINTS = 107;
	/** Every this many quest points is a round-number milestone. */
	static final int ROUND_STEP = 50;

	/** How big the ceremony is for a small (1 point), normal (2 to 3), big (4) and huge (5 or more) quest, and the Quest cape. */
	static final double SMALL_QUEST_SCALE = 0.7;
	static final double NORMAL_QUEST_SCALE = 1.0;
	static final double BIG_QUEST_SCALE = 1.3;
	static final double HUGE_QUEST_SCALE = 1.6;
	static final double QUEST_CAPE_SCALE = 2.2;
	/** Quest points at or above which a quest counts as big, and as huge. */
	static final int BIG_QUEST_POINTS = 4;
	static final int HUGE_QUEST_POINTS = 5;

	/** The game's message when you finish a quest or miniquest; group 1 is the name, with colour tags still on. */
	private static final Pattern COMPLETE_PATTERN = Pattern.compile("completed a (?:mini)?quest: (.+?)\\.?$");

	/**
	 * WHAT: A private constructor, so nobody makes a Milestones object.
	 * FUNCTION: It's empty on purpose; the class only has static helpers.
	 * WHY: There's nothing to create.
	 * PRE: None.
	 * POST: Nothing changes; this is never called.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private Milestones()
	{
	}

	/**
	 * WHAT: The chat lines for every milestone between your old and new quest points.
	 * FUNCTION: The loop goes through every quest point from before + 1 up to after, and message(points) gives a
	 * line for any that's a milestone. Finishing a big quest can jump several points at once, so more than one
	 * line can come back. On top of that, if total is known (more than 0) and you just reached it, there's a
	 * line for having every quest point.
	 * WHY: The plugin posts each one in chat, so you know the moment you unlock something.
	 * PRE: before and after are your quest points; total is the most there are, or 0 if unknown.
	 * POST: Nothing changes.
	 * RETURN: the lines, in order; empty when nothing was passed or points went down
	 * THROWS: Nothing.
	 */
	static List<String> crossed(int before, int after, int total)
	{
		List<String> lines = new ArrayList<>();
		for (int points = before + 1; points <= after; points++)
		{
			String line = message(points);
			if (line != null)
			{
				lines.add(line);
			}
		}
		if (total > 0 && before < total && after >= total)
		{
			lines.add("You have every quest point there is. Time to claim your Quest cape!");
		}
		return lines;
	}

	/**
	 * WHAT: The chat line for one quest point total, if it's a milestone.
	 * FUNCTION: A switch gives the unlock lines: CHAMPIONS_GUILD_POINTS opens the Champions' Guild and Dragon
	 * Slayer I, HEROES_QUEST_POINTS lets you start Heroes' Quest, and LEGENDS_QUEST_POINTS lets you start Legends'
	 * Quest. Otherwise, points % ROUND_STEP == 0 makes every 50th point a round-number milestone.
	 * WHY: Unlocks get a specific line; round numbers get a simple congratulations.
	 * PRE: points is more than 0.
	 * POST: Nothing changes.
	 * RETURN: the line, or null when this total isn't a milestone
	 * THROWS: Nothing.
	 */
	static String message(int points)
	{
		switch (points)
		{
			case CHAMPIONS_GUILD_POINTS:
				return "32 quest points! The Champions' Guild and Dragon Slayer I are now open to you.";
			case HEROES_QUEST_POINTS:
				return "55 quest points! You can now start Heroes' Quest.";
			case LEGENDS_QUEST_POINTS:
				return "107 quest points! You can now start Legends' Quest.";
			default:
				return points > 0 && points % ROUND_STEP == 0 ? "You've reached " + points + " quest points!" : null;
		}
	}

	/**
	 * WHAT: How big the ceremony should be for a quest, from the quest points it gave.
	 * FUNCTION: reachedAll means you just got every quest point, so it's QUEST_CAPE_SCALE, the biggest. Otherwise one
	 * point is SMALL_QUEST_SCALE, BIG_QUEST_POINTS is BIG_QUEST_SCALE, HUGE_QUEST_POINTS or more is HUGE_QUEST_SCALE,
	 * and anything in between is NORMAL_QUEST_SCALE.
	 * WHY: Cook's Assistant and Dragon Slayer shouldn't feel the same.
	 * PRE: gained is the quest points the quest gave.
	 * POST: Nothing changes.
	 * RETURN: the size multiplier, 1.0 being normal
	 * THROWS: Nothing.
	 */
	static double ceremonyScale(int gained, boolean reachedAll)
	{
		if (reachedAll)
		{
			return QUEST_CAPE_SCALE;
		}
		if (gained >= HUGE_QUEST_POINTS)
		{
			return HUGE_QUEST_SCALE;
		}
		if (gained >= BIG_QUEST_POINTS)
		{
			return BIG_QUEST_SCALE;
		}
		return gained <= 1 ? SMALL_QUEST_SCALE : NORMAL_QUEST_SCALE;
	}

	/**
	 * WHAT: Whether the game's "complete" message was for a miniquest.
	 * FUNCTION: It checks the message for "completed a miniquest".
	 * WHY: Miniquests give no quest points, so they get the small ceremony.
	 * PRE: message may be null.
	 * POST: Nothing changes.
	 * RETURN: true for a miniquest
	 * THROWS: Nothing.
	 */
	static boolean isMiniquest(String message)
	{
		return message != null && message.contains("completed a miniquest");
	}

	/**
	 * WHAT: The quest's name from the game's "quest complete" message.
	 * FUNCTION: COMPLETE_PATTERN looks for "completed a quest: " (or "miniquest: ") and grabs what comes after,
	 * dropping a full stop at the end. Text.removeTags() then strips the game's colour tags, so
	 * "<col=ef1020>Cook's Assistant</col>" becomes "Cook's Assistant".
	 * WHY: The ceremony shows the name of the quest you just finished.
	 * PRE: message may be null.
	 * POST: Nothing changes.
	 * RETURN: the quest's name, or null when it isn't that message
	 * THROWS: Nothing.
	 */
	static String completedQuest(String message)
	{
		if (message == null)
		{
			return null;
		}
		Matcher m = COMPLETE_PATTERN.matcher(message);
		if (!m.find())
		{
			return null;
		}
		String name = Text.removeTags(m.group(1)).trim();
		return name.isEmpty() ? null : name;
	}
}
