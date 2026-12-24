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
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.runelite.api.Client;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Makes stories ready a little every frame, so nothing ever stutters, and keeps the last few. */
final class StoryStore
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(StoryStore.class);
	/** The most stories to keep: the Quest cape needs five at once. */
	static final int MOST_CASTS = 6;
	/** How long each frame may be spent on this, in nanoseconds. At least one job is always done. */
	static final long FRAME_NANOS = 4_000_000;

	/** Every quest's story. */
	private final Stories stories = new Stories();
	/** Reads the game's models. */
	private final StoryModels models;
	/** What's left to do, first things first. */
	private final Deque<Runnable> jobs = new ArrayDeque<>();
	/** The stories kept, by name. When it's full, the one used longest ago goes. */
	private final Map<String, Cast> casts = new LinkedHashMap<>(16, 0.75f, true)
	{
		/** Drops the story used longest ago once there are too many. */
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Cast> eldest)
		{
			return size() > MOST_CASTS;
		}
	};

	/** Reads the tables. */
	StoryStore(Client client)
	{
		models = new StoryModels(Checks.notNull(client, "client"), stories);
	}

	/** Every quest's story. */
	Stories getStories()
	{
		return stories;
	}

	/** The first models of a story. They're made ready over the next frames if they aren't yet. */
	Cast cast(Story story, int most)
	{
		String name = story.name + " " + most;
		Cast kept = casts.get(name);
		if (kept != null)
		{
			return kept;
		}
		Cast cast = new Cast(story);
		casts.put(name, cast);
		Map<StoryPart, GameShape> shapes = new HashMap<>();
		int count = Math.min(most, story.parts.size());
		for (StoryPart part : story.parts.subList(0, count))
		{
			jobs.add(() -> shapes.put(part, models.load(part)));
		}
		jobs.add(() -> cast.setPieces(StoryLayout.lay(story, most, shapes::get)));
		for (int i = 0; i < count; i++)
		{
			int turn = i;
			jobs.add(() -> paint(cast, turn));
		}
		jobs.add(() -> keepWhole(name, cast, count));
		return cast;
	}

	/** Paints one piece. */
	private static void paint(Cast cast, int turn)
	{
		if (turn < cast.getPieces().size())
		{
			cast.getPieces().get(turn).paint();
		}
	}

	/** Forgets a story with a model missing, so the next time tries again. */
	private void keepWhole(String name, Cast cast, int count)
	{
		if (cast.getPieces().size() < count)
		{
			casts.remove(name, cast);
		}
	}

	/** Turns the star of a story to light once it's painted. */
	void light(Cast cast, int rgb)
	{
		jobs.add(() -> cast.light(rgb));
	}

	/** Does a little of what's left. */
	void step()
	{
		long start = System.nanoTime();
		while (!jobs.isEmpty())
		{
			try
			{
				jobs.remove().run();
			}
			catch (RuntimeException e)
			{
				LOG.debug("Could not make a part of a story ready", e);
			}
			if (System.nanoTime() - start > FRAME_NANOS)
			{
				return;
			}
		}
	}

	/** Forgets every story. */
	void clear()
	{
		jobs.clear();
		casts.clear();
	}
}
