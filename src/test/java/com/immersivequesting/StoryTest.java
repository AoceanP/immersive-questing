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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;
import net.runelite.api.Quest;
import org.junit.Test;

/** Tests the stories: every one can be read, every one fits its book, and each quest finds its own. */
public class StoryTest
{
	/** How many stories there are: every quest and miniquest, and the Quest cape. */
	private static final int STORY_COUNT = 222;
	/** Each story has at least this many models, so a page is never nearly empty. */
	private static final int FEWEST_PARTS = 3;
	/** How far from the middle of the book a model may stand. */
	private static final double PAGE_REACH = 90;
	/** More frames than any story takes to make ready. */
	private static final int MANY_FRAMES = 500;

	/** The stories from the tables. */
	private final Stories stories = new Stories();

	/** Every line of both tables can be read, and all the scenery in the stories can be built. */
	@Test
	public void everyStoryCanBeRead()
	{
		assertEquals(STORY_COUNT, stories.all().size());
		for (Story story : stories.all())
		{
			assertTrue(story.name + " has too few models", story.parts.size() >= FEWEST_PARTS);
			for (StoryPart part : story.parts)
			{
				if (part.kind == StoryPart.Kind.SCENERY)
				{
					assertNotNull(story.name + " can't build " + part.key(), stories.scenery(part.id));
				}
			}
		}
	}

	/** Every model of every story gets a place on the pages. */
	@Test
	public void everyStoryFitsItsBook()
	{
		FakeGame game = new FakeGame();
		game.knowEverything();
		StoryModels models = new StoryModels(game.getClient(), stories);
		for (Story story : stories.all())
		{
			List<StoryPiece> pieces = StoryLayout.lay(story, story.parts.size(), models::load);
			assertEquals(story.name, story.parts.size(), pieces.size());
			for (StoryPiece piece : pieces)
			{
				String what = story.name + " " + piece.part.key();
				assertTrue(what + " is off the book: " + piece.across, Math.abs(piece.across) < PAGE_REACH);
				assertTrue(what + " is off the page: " + piece.up, Math.abs(piece.up) < PAGE_REACH);
				assertTrue(what + " has no size", piece.tall > 0 && piece.scale() > 0);
			}
		}
	}

	/** The pieces some shows need are in their stories. */
	@Test
	public void theShowsFindTheirPieces()
	{
		assertTrue(stories.all().stream().anyMatch(story -> has(story, StoryEffect.STORM, StoryEffects.LIGHTNING_ROD)));
		assertTrue(stories.all().stream().anyMatch(story -> has(story, StoryEffect.CANNON, StoryEffects.DWARF_CANNON)));
	}

	/** Whether a story has a show and the scenery for it. */
	private static boolean has(Story story, StoryEffect effect, int scenery)
	{
		return story.effect == effect && story.parts.stream()
			.anyMatch(part -> part.kind == StoryPart.Kind.SCENERY && part.id == scenery);
	}

	/** Spelling doesn't matter, parts of a quest are found, and a later quest never gets an earlier one's story. */
	@Test
	public void questsFindTheirStory()
	{
		assertEquals("Cook's Assistant", stories.find("cooks assistant").name);
		assertEquals("Dragon Slayer I", stories.find("Dragon Slayer I").name);
		assertEquals("Dragon Slayer II", stories.find("Dragon Slayer II").name);
		assertSame("a quest from the future", Story.PLAIN_BOOK, stories.find("Dragon Slayer III"));
		assertSame(Story.PLAIN_BOOK, stories.find("A quest from next year"));
		assertSame(Story.PLAIN_BOOK, stories.find(null));
		assertEquals("Recipe for Disaster - Pirate Pete", stories.find("Freeing Pirate Pete").name);
		assertEquals("Recipe for Disaster - Evil Dave", stories.find("Recipe for Disaster: Evil Dave").name);
		assertEquals("Recipe for Disaster", stories.find("Recipe for Disaster").name);
		assertEquals("Shield of Arrav", stories.find("Shield of Arrav - Phoenix Gang").name);
	}

	/** Every quest RuneLite knows has a story of its own. */
	@Test
	public void everyQuestHasAStory()
	{
		StringBuilder missing = new StringBuilder();
		for (Quest quest : Quest.values())
		{
			if (stories.find(quest.getName()) == Story.PLAIN_BOOK)
			{
				missing.append(quest.getName()).append(", ");
			}
		}
		assertEquals("", missing.toString());
	}

	/** A story is made ready a little each frame, is kept, and a game without its models leaves it empty. */
	@Test
	public void storiesAreMadeReadyAndKept()
	{
		FakeGame game = new FakeGame();
		StoryStore store = new StoryStore(game.getClient());
		Story story = store.getStories().find("Dragon Slayer II");
		Cast empty = ready(store, story);
		assertTrue(empty.getPieces().isEmpty());
		game.knowEverything();
		Cast cast = ready(store, story);
		assertEquals(story.parts.size(), cast.getPieces().size());
		assertNotNull(cast.getPieces().get(0).getFigure());
		assertSame("it's kept", cast, store.cast(story, story.parts.size()));
		store.light(cast, 0xFFD84A);
		store.step();
		assertNotNull(cast.getGolden());
	}

	/** Makes a story ready. */
	private static Cast ready(StoryStore store, Story story)
	{
		Cast cast = store.cast(story, story.parts.size());
		assertFalse("not yet", cast.isLaid());
		for (int i = 0; i < MANY_FRAMES; i++)
		{
			store.step();
		}
		assertTrue(cast.isLaid());
		return cast;
	}

	/** Quest points decide the size. */
	@Test
	public void questPointsDecideTheSize()
	{
		assertEquals(0, QuestScene.stepOf(0));
		assertEquals(0, QuestScene.stepOf(1));
		assertEquals(1, QuestScene.stepOf(2));
		assertEquals(1, QuestScene.stepOf(3));
		assertEquals(2, QuestScene.stepOf(4));
		assertEquals(QuestScene.BIG_STEP, QuestScene.stepOf(10));
	}
}
