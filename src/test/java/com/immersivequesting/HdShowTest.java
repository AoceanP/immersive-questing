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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.immersivequesting.ImmersiveQuestingConfig.EffectStyle;
import com.immersivequesting.kit.hd.HdKind;
import com.immersivequesting.kit.hd.HdLook;
import com.immersivequesting.kit.particles.Particle;
import com.immersivequesting.kit.props.Props;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.function.DoubleConsumer;
import org.junit.Before;
import org.junit.Test;

/** Plays the whole HD look frame by frame in a pretend game, and checks that it fits, shows what it should and ends. */
public class HdShowTest
{
	/** The width and height of the test picture, in pixels. */
	private static final int PICTURE_SIZE = 160;
	/** How many pixels one local unit covers. */
	private static final double PIXELS_PER_UNIT = 0.25;
	/** One frame at 50 a second. */
	private static final double FRAME_STEP = 0.02;
	/** Everything moves every frame, but only one frame in this many is drawn, to keep the test quick. */
	private static final int DRAW_EVERY = 10;
	/** Longer than anything lasts, in seconds. */
	private static final double LONG_ENOUGH = 14;
	/** The Effect sizes to try: the smallest, the normal and the biggest. */
	private static final double[] EFFECT_SIZES =
	{
		0.25, 1, 3
	};
	/** Sizes all along the slider. */
	private static final double[] SLIDER_SIZES =
	{
		0.25, 0.5, 1.5, 2, 3
	};
	/** How close two numbers must be. */
	private static final double SMALL_ERROR = 0.001;
	/** Where you stand: the middle of a tile. */
	private static final double YOUR_SPOT = 6464;
	/** The colour of the light. */
	private static final int GOLD_RGB = 0xFFD84A;
	/** The pretend reward. */
	private static final int COIN_ID = 1_000_000;
	/** The most pieces the kit keeps at once. */
	private static final int MOST_PIECES = 400;
	/** The most rewards that come with one quest. */
	private static final int MOST_REWARDS = 6;
	/** The most kinds of XP listed with one quest. */
	private static final int MOST_XP = 3;

	/** The pretend game. */
	private FakeGame game;
	/** The HD look under test. */
	private HdShow show;
	/** The models in the world. */
	private Props props;
	/** The time, in seconds. */
	private double clock;
	/** How many frames have been played. */
	private int frames;
	/** The most models seen at once since the last look. */
	private int mostShown;
	/** The most rings seen at once since the last look. */
	private int mostRings;
	/** Draws on the test picture. */
	private Graphics2D brush;

	/** Makes an empty show in a game where everything exists. */
	@Before
	public void setUp()
	{
		FakeGame full = new FakeGame();
		full.knowEverything();
		start(full);
		brush = new BufferedImage(PICTURE_SIZE, PICTURE_SIZE, BufferedImage.TYPE_INT_ARGB).createGraphics();
	}

	/** Makes an empty show in a game. */
	private void start(FakeGame newGame)
	{
		game = newGame;
		clock = 1;
		props = new Props(game.getClient());
		show = new HdShow((x, y, z) -> new Point2D.Double(PICTURE_SIZE / 2.0 + (x - YOUR_SPOT) * PIXELS_PER_UNIT,
			PICTURE_SIZE + (YOUR_SPOT - y - z) * PIXELS_PER_UNIT), game.getClient(), props, () -> clock);
		show.moveYou(YOUR_SPOT, YOUR_SPOT);
	}

	/** A quest plays in every style, at every step and size, without running out of room, and ends. */
	@Test
	public void everyCeremonyFitsAndEnds()
	{
		for (EffectStyle style : EffectStyle.values())
		{
			for (int step = 0; step <= QuestScene.CAPE_STEP; step++)
			{
				for (double size : EFFECT_SIZES)
				{
					ceremony("Dragon Slayer II", style, step, size, false);
					assertPlaysAndEnds(style + " step " + step + " at " + size);
				}
			}
		}
	}

	/** Every little show plays at its biggest, in every style, together with as many gifts as there can be. */
	@Test
	public void everyLittleShowFitsAndEnds()
	{
		for (StoryEffect effect : StoryEffect.values())
		{
			Story story = show.getStories().all().stream().filter(s -> s.effect == effect).findFirst().orElse(null);
			if (story == null)
			{
				continue;
			}
			for (EffectStyle style : EffectStyle.values())
			{
				ceremony(story.name, style, QuestScene.CAPE_STEP, 3, true);
				gifts(3);
				assertPlaysAndEnds(story.name + " " + style);
				assertTrue("rewards show", mostShown > 0);
			}
		}
	}

	/** A quest nobody has heard of, in a game without any models, still plays. */
	@Test
	public void missingModelsAreLeftOut()
	{
		start(new FakeGame());
		for (EffectStyle style : EffectStyle.values())
		{
			ceremony("Dragon Slayer II", style, 2, 1, true);
			show.reward(COIN_ID, "+500 Coins", 1, GOLD_RGB);
			assertPlaysAndEnds("a game without its models");
			assertEquals("no model ever shows", 0, mostShown);
			ceremony("A quest from next year", style, 2, 1, false);
			assertPlaysAndEnds("a new quest");
		}
	}

	/** The title comes with the quest's name, and everything you got is listed and stays until the title goes. */
	@Test
	public void theWordsSayWhatYouGot()
	{
		ceremony("Cook's Assistant", EffectStyle.CLASSIC, 0, 1, true);
		gifts(1);
		play(HdShow.TITLE_AFTER + FRAME_STEP * 2);
		assertEquals("Quest complete!", show.getWords().getTitle());
		assertEquals("Cook's Assistant", show.getWords().getName());
		int most = 0;
		while (show.getWords().getTitle() != null)
		{
			frame();
			most = Math.max(most, show.getWords().getRows().size());
		}
		assertEquals(MOST_REWARDS + MOST_XP, most);
		assertPlaysAndEnds("the end of the list");
	}

	/** A name that comes late is written then, whether the title is there already or not. */
	@Test
	public void aLateNameIsStillWritten()
	{
		ceremony(null, EffectStyle.CLASSIC, 1, 1, false);
		show.nameQuest("Druidic Ritual");
		play(HdShow.TITLE_AFTER + FRAME_STEP * 2);
		assertEquals("Druidic Ritual", show.getWords().getName());
		ceremony(null, EffectStyle.CLASSIC, 1, 1, false);
		play(HdShow.TITLE_AFTER + FRAME_STEP * 2);
		assertNull(show.getWords().getName());
		show.nameQuest("Druidic Ritual");
		assertEquals("Druidic Ritual", show.getWords().getName());
	}

	/** Rewards still come one after another when the ceremony is turned off. */
	@Test
	public void giftsComeWithoutACeremony()
	{
		show.giftsOnly();
		gifts(1);
		play(HdShow.REWARD_GAP / 2);
		assertEquals("only the first is on its way", 1, game.shownCount());
		assertPlaysAndEnds("gifts on their own");
		assertTrue("they overlap a little", mostShown > 1 && mostShown < MOST_REWARDS);
	}

	/** A lamp and a book play at every size and end. During a ceremony only their words are listed. */
	@Test
	public void lampsAndBooksFitAndEnd()
	{
		for (double size : EFFECT_SIZES)
		{
			show.lamp(false, "+500 Magic XP", size, GOLD_RGB);
			assertPlaysAndEnds("a lamp at " + size);
			show.lamp(true, "+500 Magic XP", size, GOLD_RGB);
			assertPlaysAndEnds("a book at " + size);
		}
		ceremony("Cook's Assistant", EffectStyle.CLASSIC, 0, 1, false);
		int waiting = show.getCues().count();
		show.lamp(false, "+500 Magic XP", 1, GOLD_RGB);
		assertEquals("nothing new waits", waiting, show.getCues().count());
		assertEquals(1, show.getWords().getRows().size());
	}

	/** A new ceremony takes the place of the old one. */
	@Test
	public void ceremoniesNeverOverlap()
	{
		ceremony("Dragon Slayer II", EffectStyle.CLASSIC, 3, 1, true);
		gifts(1);
		play(2);
		assertTrue(game.shownCount() > 0);
		ceremony("Cook's Assistant", EffectStyle.CLASSIC, 0, 1, false);
		assertEquals("the old rewards are gone", 0, game.shownCount());
		assertEquals("only one book is there", 1, books());
		assertPlaysAndEnds("a second ceremony");
	}

	/** With Ground rings off there's no ring at all, and rings already there vanish. */
	@Test
	public void ringsCanBeTurnedOff()
	{
		for (EffectStyle style : EffectStyle.values())
		{
			show.setRings(true);
			assertTrue("rings are on to begin with", ringsSeen(style) > 0);
			show.setRings(false);
			assertEquals(0, ringsSeen(style));
		}
		show.setRings(true);
		ceremony("Dragon Slayer II", EffectStyle.CLASSIC, 3, 1, false);
		for (double time = 0; time < LONG_ENOUGH && rings() == 0; time += FRAME_STEP)
		{
			frame();
		}
		assertTrue("a ring shows", rings() > 0);
		show.setRings(false);
		frame();
		assertEquals(0, rings());
	}

	/** The Effect size slider changes every ring over its whole range, in every style, for a lamp and for a book. */
	@Test
	public void theSizeSettingCountsAllTheWay()
	{
		for (EffectStyle style : EffectStyle.values())
		{
			assertGrows(style.toString(), size -> ceremony("Cook's Assistant", style, 0, size, false));
		}
		assertGrows("a lamp", size -> show.lamp(false, "+500 Magic XP", size, GOLD_RGB));
		assertGrows("a book", size -> show.lamp(true, "+500 Magic XP", size, GOLD_RGB));
	}

	/** Clearing stops everything at once, and nothing comes back. */
	@Test
	public void clearStopsEverything()
	{
		for (EffectStyle style : EffectStyle.values())
		{
			ceremony("Dragon Slayer II", style, QuestScene.CAPE_STEP, 1, true);
			gifts(1);
			play(2);
			show.clear();
			assertTrue(show.isQuiet());
			assertEquals(0, game.shownCount());
			play(1);
			assertTrue(show.isQuiet());
		}
	}

	/** Bigger quests get longer ceremonies, and one with rewards lasts long enough to see them. */
	@Test
	public void biggerQuestsLastLonger()
	{
		for (EffectStyle style : EffectStyle.values())
		{
			for (int step = 1; step <= QuestScene.CAPE_STEP; step++)
			{
				assertTrue(HdCeremonies.seconds(style, step, false) > HdCeremonies.seconds(style, step - 1, false));
			}
			assertTrue(HdCeremonies.seconds(style, 0, true) >= HdCeremonies.GIFT_SECONDS);
		}
	}

	/** Starts a ceremony. */
	private void ceremony(String quest, EffectStyle style, int step, double size, boolean gifts)
	{
		show.ceremony(new QuestScene(show.getStories().find(quest), step, size, GOLD_RGB), style, "Quest complete!",
			quest, gifts);
	}

	/** Sends as many rewards and as much XP as one quest can give. */
	private void gifts(double size)
	{
		for (int i = 0; i < MOST_REWARDS; i++)
		{
			show.reward(COIN_ID + i, "+500 Coins", size, GOLD_RGB);
		}
		for (int i = 0; i < MOST_XP; i++)
		{
			show.xp("+300 Cooking XP", GOLD_RGB);
		}
	}

	/** Plays something at every size and checks that its widest ring grows by just as much. */
	private void assertGrows(String what, DoubleConsumer start)
	{
		double normal = widestRing(start, 1);
		assertTrue(what + " has a ring", normal > 0);
		for (double size : SLIDER_SIZES)
		{
			assertEquals(what + " at " + size, normal * size, widestRing(start, size), SMALL_ERROR);
		}
	}

	/** How far the widest ring reaches while something plays at a size. */
	private double widestRing(DoubleConsumer start, double size)
	{
		show.clear();
		start.accept(size);
		double widest = 0;
		do
		{
			frame();
			for (Particle<HdKind> p : show.getHd().getParticles().getLive())
			{
				if (p.kind.isRing())
				{
					HdLook look = (HdLook) p.extra;
					widest = Math.max(widest, Math.max(look.startRadius, look.endRadius));
				}
			}
		}
		while (!show.isQuiet());
		return widest;
	}

	/** The most rings at once while a big quest plays. */
	private int ringsSeen(EffectStyle style)
	{
		ceremony("Dragon Slayer II", style, 3, 1, false);
		assertPlaysAndEnds("the ring test");
		return mostRings;
	}

	/** How many rings show now. */
	private int rings()
	{
		return (int) show.getHd().getParticles().getLive().stream().filter(p -> p.kind.isRing()).count();
	}

	/** How many books show now. */
	private int books()
	{
		return (int) show.getLights().getLive().stream().filter(light -> light instanceof BookLight).count();
	}

	/** Plays until it's over and checks that there was always room. */
	private void assertPlaysAndEnds(String what)
	{
		mostShown = 0;
		mostRings = 0;
		boolean played = false;
		for (double time = 0; time < LONG_ENOUGH; time += FRAME_STEP)
		{
			frame();
			int pieces = show.getHd().getParticles().getLive().size();
			played |= pieces > 0;
			assertTrue(what + " has too many pieces: " + pieces, pieces < MOST_PIECES);
			int lights = show.getLights().getLive().size();
			assertTrue(what + " has too many lights: " + lights, lights < Lights.MAX_LIGHTS);
			assertTrue(what + " has too much waiting", show.getCues().count() < Cues.MAX_WAITING);
			mostShown = Math.max(mostShown, game.shownCount());
			mostRings = Math.max(mostRings, rings());
			if (show.isQuiet() && game.shownCount() == 0)
			{
				break;
			}
		}
		assertTrue(what + " never showed", played);
		assertTrue(what + " never ends", show.isQuiet());
		assertEquals(what + " leaves models behind", 0, game.shownCount());
	}

	/** Plays for some seconds. */
	private void play(double seconds)
	{
		for (double time = 0; time < seconds; time += FRAME_STEP)
		{
			frame();
		}
	}

	/** Plays one frame, and draws it now and then. */
	private void frame()
	{
		clock += FRAME_STEP;
		show.setCamera(clock, 0.8);
		show.update(FRAME_STEP);
		props.update(clock);
		if (frames++ % DRAW_EVERY == 0)
		{
			show.drawLight(brush);
			show.drawWords(brush, new Font(Font.SANS_SERIF, Font.BOLD, 16), id -> null,
				new Rectangle(0, 0, PICTURE_SIZE, PICTURE_SIZE));
		}
	}
}
