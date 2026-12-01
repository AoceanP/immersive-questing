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

import java.util.Arrays;
import java.util.Collections;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * WHAT: Tests the milestone messages and the quest name reading, without a game client.
 * FUNCTION: Each test feeds Milestones plain numbers or chat lines and checks what comes back.
 * WHY: This is the part most likely to go wrong silently, like a milestone posting twice.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Nothing.
 * THROWS: Nothing.
 */
public class QuestingTest
{
	@Test
	public void unlockMilestonesHaveTheirOwnLines()
	{
		assertTrue(Milestones.message(32).contains("Champions' Guild"));
		assertTrue(Milestones.message(55).contains("Heroes' Quest"));
		assertTrue(Milestones.message(107).contains("Legends' Quest"));
		assertEquals("You've reached 100 quest points!", Milestones.message(100));
		assertNull("not a milestone", Milestones.message(33));
		assertNull(Milestones.message(0));
	}

	@Test
	public void aBigQuestCanPassMoreThanOneMilestone()
	{
		assertEquals("31 to 32", 1, Milestones.crossed(31, 32, 0).size());
		assertEquals("49 to 55 passes 50 and 55", Arrays.asList("You've reached 50 quest points!",
			"55 quest points! You can now start Heroes' Quest."), Milestones.crossed(49, 55, 0));
		assertEquals("no milestone between", Collections.emptyList(), Milestones.crossed(33, 36, 0));
		assertEquals("points going down never counts", Collections.emptyList(), Milestones.crossed(60, 40, 0));
	}

	@Test
	public void everyQuestPointGetsItsOwnLine()
	{
		assertTrue(Milestones.crossed(312, 315, 315).get(0).contains("Quest cape"));
		assertEquals("unknown total", Collections.emptyList(), Milestones.crossed(312, 315, 0));
		assertEquals("already had them all", Collections.emptyList(), Milestones.crossed(315, 316, 315));
	}

	@Test
	public void biggerQuestsGetABiggerCeremony()
	{
		assertTrue(Milestones.ceremonyScale(1, false) < Milestones.ceremonyScale(2, false));
		assertTrue(Milestones.ceremonyScale(2, false) < Milestones.ceremonyScale(4, false));
		assertTrue(Milestones.ceremonyScale(4, false) < Milestones.ceremonyScale(5, false));
		assertEquals(Milestones.ceremonyScale(5, false), Milestones.ceremonyScale(8, false), 0);
		assertTrue("the Quest cape is the biggest", Milestones.ceremonyScale(1, true) > Milestones.ceremonyScale(8, false));
	}

	@Test
	public void xpPopsReadNaturally()
	{
		assertEquals("+1,350 Cooking XP", ImmersiveQuestingPlugin.xpText(net.runelite.api.Skill.COOKING, 1350));
		assertEquals("+75 Magic XP", ImmersiveQuestingPlugin.xpText(net.runelite.api.Skill.MAGIC, 75));
	}

	@Test
	public void groundRingsCanBeHidden()
	{
		assertTrue("on by default", new ImmersiveQuestingConfig() { }.groundRings());
		Particles p = new Particles(1);
		p.rings = false;
		p.single(Particles.Kind.RIPPLE, 0, 0, 0, 0xFFFFFF, 100, 1);
		assertTrue("the ring is skipped", p.getLive().isEmpty());
		p.single(Particles.Kind.GLOW, 0, 0, 0, 0xFFFFFF, 100, 1);
		assertEquals("everything else still plays", 1, p.getLive().size());
	}

	@Test
	public void onlyXpLampsAndBooksGlow()
	{
		assertTrue(ImmersiveQuestingPlugin.isXpItem("Antique lamp"));
		assertTrue(ImmersiveQuestingPlugin.isXpItem("Lamp"));
		assertTrue(ImmersiveQuestingPlugin.isXpItem("Book of knowledge"));
		assertTrue(!ImmersiveQuestingPlugin.isXpItem("Oil lamp"));
		assertTrue(!ImmersiveQuestingPlugin.isXpItem("Bullseye lamp"));
		assertTrue(!ImmersiveQuestingPlugin.isXpItem(null));
	}

	@Test
	public void previewCyclesThroughEverySize()
	{
		assertEquals(ImmersiveQuestingPlugin.PREVIEW_QUESTS.length, ImmersiveQuestingPlugin.PREVIEW_POINTS.length);
		assertEquals(ImmersiveQuestingPlugin.PREVIEW_QUESTS.length, ImmersiveQuestingPlugin.PREVIEW_CAPE.length);
		assertTrue("the last preview is the Quest cape", ImmersiveQuestingPlugin.PREVIEW_CAPE[ImmersiveQuestingPlugin.PREVIEW_CAPE.length - 1]);
	}

	@Test
	public void everyStyleDrawsSomething()
	{
		for (ImmersiveQuestingConfig.EffectStyle style : ImmersiveQuestingConfig.EffectStyle.values())
		{
			Particles p = new Particles(3);
			Ceremonies.play(style, p, 0, 0, 0xFFD84A, 1.0, Particles.Kind.MOTE, Particles.Kind.SPARK);
			assertTrue(style + " draws straight away", !p.getLive().isEmpty());
		}
		assertEquals(ImmersiveQuestingConfig.EffectStyle.CLASSIC, new ImmersiveQuestingConfig() { }.effectStyle());
	}

	@Test
	public void fireworksKeepGoingOff()
	{
		Particles p = new Particles(3);
		Ceremonies.fireworks(p, 0, 0, 0xFFD84A, 1.0, Particles.Kind.GLINT);
		int first = p.getLive().size();
		for (int i = 0; i < 60; i++)
		{
			p.update(1 / 60.0);
		}
		assertTrue("later shells add more particles", p.getLive().size() > first);
		p.clear();
		assertTrue("clear also drops waiting shells", p.getLive().isEmpty());
	}

	@Test
	public void miniquestsAreRecognised()
	{
		assertTrue(Milestones.isMiniquest("Congratulations, you've completed a miniquest: Bear Your Soul."));
		assertTrue(!Milestones.isMiniquest("Congratulations, you've completed a quest: Cook's Assistant"));
		assertTrue(!Milestones.isMiniquest(null));
	}

	@Test
	public void oldTicksNeverCountAsRecent()
	{
		assertTrue(ImmersiveQuestingPlugin.close(100, 102, 3));
		assertTrue(!ImmersiveQuestingPlugin.close(100, 110, 3));
		assertTrue("never is never recent", !ImmersiveQuestingPlugin.close(ImmersiveQuestingPlugin.NEVER, -98, 3));
	}

	@Test
	public void bugReportsCarryTheVersion()
	{
		String link = QuestingPanel.bugLink();
		assertTrue(link, link.startsWith("https://github.com/AoceanP/immersive-questing/issues/new?labels=bug&body="));
		assertTrue(link, link.contains("Plugin%20version%3A%20" + ImmersiveQuestingPlugin.PLUGIN_VERSION));
		assertEquals("a%20b%0A", QuestingPanel.encode("a b\n"));
	}

	@Test
	public void theQuestNameComesFromTheGamesMessage()
	{
		assertEquals("Cook's Assistant",
			Milestones.completedQuest("Congratulations, you've completed a quest: <col=ef1020>Cook's Assistant</col>"));
		assertEquals("Bear Your Soul", Milestones.completedQuest("Congratulations, you've completed a miniquest: Bear Your Soul."));
		assertNull(Milestones.completedQuest("Welcome to Old School RuneScape."));
		assertNull(Milestones.completedQuest(null));
	}
}
