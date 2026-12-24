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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.immersivequesting.kit.hd.HdEffects;
import com.immersivequesting.kit.paint.HdPainter;
import com.immersivequesting.kit.props.PropPose;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import org.junit.Test;

/** Tests the parts of the HD look on their own: the waiting list, the reward's path, the words and the look button. */
public class HdPartsTest
{
	/** One frame at 50 a second. */
	private static final double FRAME_STEP = 0.02;
	/** How close two numbers must be. */
	private static final double SMALL_ERROR = 0.001;
	/** The furthest the reward may move in one frame, in local units. */
	private static final double LONGEST_STEP = 16;
	/** How long the test title shows, in seconds. */
	private static final double SHOW_SECONDS = 3;
	/** An item no pretend game has. */
	private static final int NO_SUCH_ITEM = 99;
	/** Where you stand: the middle of a tile. */
	private static final int YOUR_SPOT = 6464;
	/** An item in the pretend game. */
	private static final int RING_ID = 5;

	/** What waits comes in order of time, even when it's added out of order or from another one. */
	@Test
	public void cuesComeInOrder()
	{
		Cues cues = new Cues();
		List<String> seen = new ArrayList<>();
		cues.after(0.05, () -> seen.add("last"));
		cues.after(0.01, () ->
		{
			seen.add("first");
			cues.after(0.02, () -> seen.add("middle"));
		});
		cues.after(0, () ->
		{
			throw new IllegalStateException("broken on purpose");
		});
		for (int i = 0; i < 4; i++)
		{
			cues.update(FRAME_STEP);
		}
		assertEquals(Arrays.asList("first", "middle", "last"), seen);
		assertEquals(0, cues.count());
	}

	/** The reward starts under the book, never jumps, and ends in your hands, almost gone. */
	@Test
	public void theRewardNeverJumps()
	{
		You you = new You();
		HdBits bits = new HdBits(new HdEffects(new HdPainter((x, y, z) -> new Point2D.Double(x, y))), new Lights(),
			new Cues());
		RewardPath path = new RewardPath(bits, you, 1);
		PropPose now = new PropPose();
		path.at(0, now);
		assertEquals(RewardPath.START_HEIGHT, now.z, SMALL_ERROR);
		assertEquals("it grows from nothing", 0, now.size, SMALL_ERROR);
		PropPose before = new PropPose();
		for (double age = FRAME_STEP; age < RewardPath.FLIGHT_SECONDS; age += FRAME_STEP)
		{
			path.at(age - FRAME_STEP, before);
			path.at(age, now);
			double moved = Math.hypot(Math.hypot(now.x - before.x, now.y - before.y), now.z - before.z);
			assertTrue("it jumps " + moved + " at " + age, moved < LONGEST_STEP);
		}
		path.at(RewardPath.FLIGHT_SECONDS, now);
		assertEquals(you.getX(), now.x, SMALL_ERROR);
		assertEquals(RewardPath.END_HEIGHT, now.z, SMALL_ERROR);
		assertEquals(1 - RewardPath.SHRINK_SHARE, now.size, SMALL_ERROR);
	}

	/** Small items are shown bigger, big ones smaller, and a missing one is left out. */
	@Test
	public void rewardsAreShownAtAGoodSize()
	{
		FakeGame game = new FakeGame();
		game.addBox(RING_ID, 6, 6, 4, 1);
		game.addBox(RING_ID + 1, 90, 90, 60, 1);
		CentredModels models = new CentredModels(game.getClient());
		assertEquals(CentredModels.BIGGEST_REWARD, models.rewardSize(RING_ID), SMALL_ERROR);
		assertEquals(CentredModels.SMALLEST_REWARD, models.rewardSize(RING_ID + 1), SMALL_ERROR);
		assertEquals(1, models.rewardSize(NO_SUCH_ITEM), SMALL_ERROR);
		assertNull(models.item(NO_SUCH_ITEM, 1));
		models.item(RING_ID, 1);
		int loads = game.loadCount();
		models.item(RING_ID, 2);
		assertEquals("a kept model isn't loaded again", loads, game.loadCount());
	}

	/** What's playing stays while you walk, and stops when you go to another floor. */
	@Test
	public void anotherFloorStopsTheShow()
	{
		FakeGame game = new FakeGame();
		game.standAt(YOUR_SPOT, YOUR_SPOT, 0);
		QuestOverlay overlay = new QuestOverlay(game.getClient(), null);
		overlay.setView(WorldView.TOPLEVEL, 0);
		QuestScene scene = new QuestScene(Story.PLAIN_BOOK, 1, 1, 0);
		overlay.readyShow(new LocalPoint(YOUR_SPOT, YOUR_SPOT, WorldView.TOPLEVEL)).ceremony(scene,
			ImmersiveQuestingConfig.EffectStyle.CLASSIC, "Quest complete!", null, false);
		Graphics2D brush = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB).createGraphics();
		overlay.render(brush);
		game.standAt(YOUR_SPOT + 128, YOUR_SPOT, 0);
		overlay.render(brush);
		assertFalse("it goes on while you walk", overlay.getShow().isQuiet());
		game.standAt(YOUR_SPOT + 128, YOUR_SPOT, 1);
		overlay.render(brush);
		assertTrue("it stops upstairs", overlay.getShow().isQuiet());
	}

	/** A boat's turn is read from where its own east points. */
	@Test
	public void theBoatTurnIsReadFromItsEast()
	{
		LocalPoint from = new LocalPoint(0, 0, WorldView.TOPLEVEL);
		assertEquals(0, QuestOverlay.turnBetween(from, new LocalPoint(128, 0, WorldView.TOPLEVEL)), SMALL_ERROR);
		assertEquals(Math.PI / 2, QuestOverlay.turnBetween(from, new LocalPoint(0, 128, WorldView.TOPLEVEL)),
			SMALL_ERROR);
		assertEquals("no boat, no turn", 0, QuestOverlay.turnBetween(null, from), SMALL_ERROR);
	}

	/** The list never gets too long, stays while the title shows, and is gone soon after. */
	@Test
	public void theListStaysWithTheTitle()
	{
		Words words = new Words(new You(), new Camera());
		words.show("Quest complete!", "Cook's Assistant", SHOW_SECONDS, 0);
		for (int i = 0; i <= Words.MOST_ROWS; i++)
		{
			words.list("+" + i + " Coins", RING_ID, 0);
		}
		assertEquals(Words.MOST_ROWS, words.getRows().size());
		assertEquals("the oldest goes first", "+1 Coins", words.getRows().get(0).text);
		wait(words, Words.ROW_SECONDS + FRAME_STEP);
		assertEquals("still there", Words.MOST_ROWS, words.getRows().size());
		wait(words, SHOW_SECONDS - Words.ROW_SECONDS);
		assertTrue(words.isQuiet());
		words.list("+300 Cooking XP", 0, 0);
		wait(words, Words.ROW_SECONDS - FRAME_STEP * 2);
		assertFalse("a late one gets its time", words.isQuiet());
		wait(words, FRAME_STEP * 4);
		assertTrue(words.isQuiet());
	}

	/** Lets some seconds go by. */
	private static void wait(Words words, double seconds)
	{
		for (double time = 0; time < seconds; time += FRAME_STEP)
		{
			words.update(FRAME_STEP);
		}
	}

	/** A line of words is kept inside the game, and one that's too wide goes in the middle. */
	@Test
	public void messagesStayInsideTheGame()
	{
		assertEquals(10, Words.inside(-5, 10, 90), SMALL_ERROR);
		assertEquals(50, Words.inside(50, 10, 90), SMALL_ERROR);
		assertEquals(90, Words.inside(500, 10, 90), SMALL_ERROR);
		assertEquals(50, Words.inside(500, 90, 10), SMALL_ERROR);
	}

	/** A book opens a book, and a lamp doesn't. */
	@Test
	public void booksAreToldFromLamps()
	{
		assertTrue(ImmersiveQuestingPlugin.isXpBook("Book of knowledge"));
		assertTrue(ImmersiveQuestingPlugin.isXpBook("Tome of experience"));
		assertFalse(ImmersiveQuestingPlugin.isXpBook("Antique lamp"));
	}

	/** The look button says what it will change to. */
	@Test
	public void theLookButtonSaysWhatItDoes()
	{
		assertEquals("Use original look", QuestingPanel.lookText(true));
		assertEquals("Use HD look", QuestingPanel.lookText(false));
	}

	/** The size of a piece must stay steady while it drifts and the camera turns, though the game rounds to pixels. */
	@Test
	public void sizesStaySteadyWhenTheScreenRounds()
	{
		double perUnit = 1.4;
		for (int step = 0; step < 200; step++)
		{
			double yaw = step * 0.05;
			double across = Math.cos(yaw);
			double deep = Math.sin(yaw);
			HdPainter steady = new HdPainter((x, y, z) -> new Point2D.Double(
				Math.floor(400 + (x * across + y * deep) * perUnit), Math.floor(300 - z * perUnit)));
			steady.setCameraSide(across, deep);
			double x = step * 0.37;
			double y = step * 0.21;
			Point2D at = steady.project(x, y, 20);
			assertEquals(10 * perUnit, steady.pixels(x, y, 20, at.getX(), at.getY(), 10), 0.2);
		}
	}
}
