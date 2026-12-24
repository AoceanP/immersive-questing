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
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Every quest's story, and how the scenery in them is built. Both come from small tables in the plugin's jar. */
final class Stories
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(Stories.class);
	/** The story for every quest point there is. */
	static final String CAPE_NAME = "Quest cape";
	/** A line of stories.txt: name|quest points|little show|parts. */
	private static final int POINTS_FIELD = 1;
	private static final int EFFECT_FIELD = 2;
	private static final int PARTS_FIELD = 3;
	/** The shortest name that may be found inside a longer one. */
	static final int SHORTEST_INSIDE = 8;
	/** What stands between a quest's name and the name of one of its parts. */
	private static final String PART_MARK = " - ";
	/** The number of a later quest in a series, which has a story of its own. */
	private static final Pattern SEQUEL_NUMBER = Pattern.compile("[ivx]+|[0-9]+");

	/** The stories, by simple name. */
	private final Map<String, Story> stories = new LinkedHashMap<>();
	/** How scenery is built, by its number in the game. */
	private final Map<Integer, SceneryBuild> scenery = new HashMap<>();

	/** Reads both tables. A line that can't be read is left out. */
	Stories()
	{
		for (String line : lines("stories.txt"))
		{
			skipping(line, () ->
			{
				Story story = story(line);
				stories.put(simple(story.name), story);
			});
		}
		for (String line : lines("scenery.txt"))
		{
			skipping(line, () ->
			{
				SceneryBuild build = SceneryBuild.read(line);
				scenery.put(build.id, build);
			});
		}
	}

	/** Reads one line, or leaves it out if it's broken. */
	private static void skipping(String line, Runnable job)
	{
		try
		{
			job.run();
		}
		catch (RuntimeException e)
		{
			LOG.debug("Left out a broken line: {}", line, e);
		}
	}

	/** Reads one story. */
	private static Story story(String line)
	{
		String[] fields = line.split("\\|");
		List<StoryPart> parts = new ArrayList<>();
		for (String part : fields[PARTS_FIELD].split(" "))
		{
			parts.add(StoryPart.read(part));
		}
		return new Story(fields[0], Integer.parseInt(fields[POINTS_FIELD]),
			StoryEffect.valueOf(fields[EFFECT_FIELD].toUpperCase(Locale.ROOT)), parts);
	}

	/** The lines of a table in the jar, or none if it can't be read. */
	private static List<String> lines(String table)
	{
		List<String> lines = new ArrayList<>();
		try (InputStream in = Stories.class.getResourceAsStream(table))
		{
			if (in == null)
			{
				LOG.debug("There is no {}", table);
				return lines;
			}
			BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
			for (String line = reader.readLine(); line != null; line = reader.readLine())
			{
				lines.add(line);
			}
		}
		catch (IOException e)
		{
			LOG.debug("Could not read {}", table, e);
		}
		return lines;
	}

	/** A name with only its letters and digits, so spelling details never matter. */
	static String simple(String name)
	{
		return name == null ? "" : name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
	}

	/**
	 * A quest's story. If the name isn't in the table, the part after " - " counts too, such as "Pirate Pete" for
	 * "Recipe for Disaster - Pirate Pete". Then the longest name it starts with, and at last a plain book.
	 */
	Story find(String quest)
	{
		String wanted = simple(quest);
		Story exact = stories.get(wanted);
		if (exact != null)
		{
			return exact;
		}
		Story best = Story.PLAIN_BOOK;
		int longest = SHORTEST_INSIDE - 1;
		for (Map.Entry<String, Story> entry : stories.entrySet())
		{
			String full = entry.getValue().name;
			int dash = full.indexOf(PART_MARK);
			if (dash > 0 && wanted.contains(simple(full.substring(dash))))
			{
				return entry.getValue();
			}
			String name = entry.getKey();
			if (name.length() > longest && wanted.startsWith(name)
				&& !SEQUEL_NUMBER.matcher(wanted.substring(name.length())).matches())
			{
				best = entry.getValue();
				longest = name.length();
			}
		}
		return best;
	}

	/** Every story there is. */
	Collection<Story> all()
	{
		return Collections.unmodifiableCollection(stories.values());
	}

	/** How a piece of scenery is built, or null if the table doesn't have it. */
	SceneryBuild scenery(int id)
	{
		return scenery.get(Checks.atLeast(id, 0, "id"));
	}
}
