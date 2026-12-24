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

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Skill;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarPlayerID;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;

/**
 * WHAT: Tests the plugin itself in the HD look, with the game's messages coming in any order.
 * FUNCTION: A pretend game gives the plugin the scroll, the chat line, quest points, items and XP, tick by tick.
 * WHY: The messages arrive in no fixed order, and nothing may get lost or play twice.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Nothing.
 * THROWS: Nothing.
 */
public class PluginShowTest
{
	/** Where you stand. */
	private static final int YOUR_SPOT = 6464;
	/** The item you get. */
	private static final int REWARD_ITEM = 1540;
	/** Its model. */
	private static final int REWARD_MODEL = 2;
	/** Your quest points at first. */
	private static final int FIRST_POINTS = 40;
	/** Your XP at first. */
	private static final int FIRST_XP = 1000;

	/** The pretend game. */
	private final FakeGame game = new FakeGame();
	/** The plugin. */
	private final ImmersiveQuestingPlugin plugin = new ImmersiveQuestingPlugin();
	/** Your items. */
	private final List<Item> pack = new ArrayList<>();
	/** The tick it is. */
	private int tick = 100;
	/** Your quest points. */
	private int points = FIRST_POINTS;
	/** Whether the ceremony is on. */
	private boolean ceremony = true;
	/** The overlay. */
	private QuestOverlay overlay;

	/** Starts the plugin's world: you've been logged in for a moment. */
	@Before
	public void logIn() throws ReflectiveOperationException
	{
		game.standAt(YOUR_SPOT, YOUR_SPOT, 0);
		game.knowEverything();
		game.addItem(REWARD_ITEM, REWARD_MODEL, null, null);
		Client client = FakeGame.fake(Client.class, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "getTickCount":
					return tick;
				case "getGameState":
					return GameState.LOGGED_IN;
				case "getVarpValue":
					return (Integer) args[0] == VarPlayerID.QP ? points : 0;
				default:
					try
					{
						return method.invoke(game.getClient(), args);
					}
					catch (InvocationTargetException e)
					{
						throw e.getCause();
					}
			}
		});
		overlay = new QuestOverlay(client, null);
		set("client", client);
		set("overlay", overlay);
		set("config", new ImmersiveQuestingConfig()
		{
			@Override
			public boolean ceremony()
			{
				return ceremony;
			}

			@Override
			public boolean milestoneMessages()
			{
				return false;
			}
		});
		plugin.onGameTick(new GameTick());
		sendPack();
		sendXp(FIRST_XP);
	}

	/** Gives the plugin something RuneLite would give it. */
	private void set(String name, Object value) throws ReflectiveOperationException
	{
		Field field = ImmersiveQuestingPlugin.class.getDeclaredField(name);
		field.setAccessible(true);
		field.set(plugin, value);
	}

	/** Ends the tick, and starts the next. */
	private void endTick()
	{
		tick++;
		plugin.onGameTick(new GameTick());
	}

	/** Opens the scroll. */
	private void sendScroll()
	{
		WidgetLoaded event = new WidgetLoaded();
		event.setGroupId(InterfaceID.QUESTSCROLL);
		plugin.onWidgetLoaded(event);
	}

	/** Says which quest it was. */
	private void sendName(String quest)
	{
		ChatMessage event = new ChatMessage();
		event.setType(ChatMessageType.GAMEMESSAGE);
		event.setMessage("Congratulations, you've completed a quest: <col=0000ff>" + quest + "</col>");
		plugin.onChatMessage(event);
	}

	/** Gives quest points. */
	private void sendPoints(int gained)
	{
		points += gained;
		VarbitChanged event = new VarbitChanged();
		event.setVarpId(VarPlayerID.QP);
		plugin.onVarbitChanged(event);
	}

	/** Shows what's in your pack. */
	private void sendPack()
	{
		Item[] items = pack.toArray(new Item[0]);
		ItemContainer container = FakeGame.fake(ItemContainer.class, (proxy, method, args) ->
		{
			if ("getItems".equals(method.getName()))
			{
				return items;
			}
			throw new UnsupportedOperationException(method.getName());
		});
		plugin.onItemContainerChanged(new ItemContainerChanged(InventoryID.INVENTORY.getId(), container));
	}

	/** Gives an item. */
	private void sendItem()
	{
		pack.add(new Item(REWARD_ITEM, 1));
		sendPack();
	}

	/** Sets your Cooking XP. */
	private void sendXp(int xp)
	{
		plugin.onStatChanged(new StatChanged(Skill.COOKING, xp, 1, 1));
	}

	/** Lets the show play for a while. */
	private void play(double seconds)
	{
		for (double at = 0; at < seconds; at += 0.02)
		{
			overlay.getShow().update(0.02);
		}
	}

	/** How many lines the list has after a while. */
	private int linesAfter(double seconds)
	{
		play(seconds);
		return overlay.getShow().getWords().getRows().size();
	}

	@Test
	public void theBookWaitsForTheNameAndThePoints()
	{
		sendScroll();
		assertFalse("it waits", overlay.getShow().isCelebrating());
		sendName("Cook's Assistant");
		sendPoints(1);
		endTick();
		assertTrue("then it opens", overlay.getShow().isCelebrating());
		play(1);
		assertEquals("Cook's Assistant", overlay.getShow().getWords().getName());
	}

	@Test
	public void itNeverWaitsForEver()
	{
		sendScroll();
		endTick();
		assertFalse(overlay.getShow().isCelebrating());
		endTick();
		assertTrue("it opens without a name", overlay.getShow().isCelebrating());
		sendName("Cook's Assistant");
		play(1);
		assertEquals("a late name is still written", "Cook's Assistant", overlay.getShow().getWords().getName());
	}

	@Test
	public void rewardsCountBeforeAndAfterTheScroll()
	{
		sendItem();
		sendXp(FIRST_XP + 300);
		tick++;
		sendScroll();
		sendName("Cook's Assistant");
		sendPoints(1);
		endTick();
		sendItem();
		assertEquals("two items and one skill", 3, linesAfter(4));
	}

	@Test
	public void anEarlyRewardIsKeptWhileTheBookWaits()
	{
		sendItem();
		sendXp(FIRST_XP + 300);
		tick += 3;
		sendScroll();
		tick++;
		sendItem();
		sendXp(FIRST_XP + 600);
		endTick();
		assertEquals("nothing was dropped", 4, linesAfter(4));
	}

	@Test
	public void withTheCeremonyOffOnlyTheRewardsPlay()
	{
		ceremony = false;
		sendItem();
		sendScroll();
		sendName("Cook's Assistant");
		sendPoints(1);
		endTick();
		assertFalse("no book", overlay.getShow().isCelebrating());
		assertEquals("the reward is listed once it lands", 1, linesAfter(2));
		assertNull("no title", overlay.getShow().getWords().getTitle());
	}

	@Test
	public void thePreviewFollowsTheCeremonySetting()
	{
		LocalPoint here = new LocalPoint(YOUR_SPOT, YOUR_SPOT, WorldView.TOPLEVEL);
		ceremony = false;
		plugin.previewStory(here, 0);
		assertFalse("no book", overlay.getShow().isCelebrating());
		assertTrue("the reward still comes", linesAfter(0.1) > 0);
		overlay.getShow().clear();
		ceremony = true;
		plugin.previewStory(here, 0);
		assertTrue("the book opens", overlay.getShow().isCelebrating());
	}

	@Test
	public void aSeeThroughStarStillFillsItsGoldenPicture()
	{
		int[] ghost = new int[100];
		for (int i = 0; i < ghost.length; i++)
		{
			ghost[i] = i % 10 == 5 ? 0xC8406040 : 0x47406040;
		}
		assertEquals("the usual pixel counts, not the most solid one", 0x47, GoldenFigure.usualAlpha(ghost));
		assertEquals("nothing painted", GoldenFigure.FULL_ALPHA, GoldenFigure.usualAlpha(new int[4]));
	}
}
