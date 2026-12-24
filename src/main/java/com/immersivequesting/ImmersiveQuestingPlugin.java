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

import com.google.inject.Provides;
import com.immersivequesting.kit.core.GameUnits;
import com.immersivequesting.kit.props.Prop;
import com.immersivequesting.kit.props.PropGroup;
import com.immersivequesting.kit.props.Props;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatColorType;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: Immersive Questing: a golden ceremony when you finish a quest, and chat messages at quest point milestones.
 * FUNCTION: When the game opens its "Quest complete!" scroll, onWidgetLoaded() calls ceremony(), which plays golden
 * light and sparkles around you and pops up "Quest complete!" and the quest's name. The name comes from the game's
 * own chat line, read in onChatMessage(). Reward items that land in your inventory around that moment float down
 * to you through flyReward(). With HD look on, HdShow plays all of it, with a book that opens to the quest's own
 * story. Separately, onVarbitChanged() watches your quest points and posts a chat message for
 * every milestone you pass, using Milestones.crossed().
 * WHY: Finishing a quest is one of the best moments in the game, and nothing on the Plugin Hub makes it feel big.
 * It only reacts to things the game already showed you, changes nothing, and only you can see it.
 * PRE: RuneLite starts and stops it; every game event arrives on the client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
@PluginDescriptor(
	name = "Immersive Questing",
	description = "Visual only: a storybook with the quest's own characters opens when you finish it, your rewards fly"
		+ " to you, and chat messages mark quest point milestones",
	tags = {"immersive", "quest", "quests", "questing", "visual", "cosmetic", "effects", "quest points", "milestones", "rewards"}
)
public class ImmersiveQuestingPlugin extends Plugin
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(ImmersiveQuestingPlugin.class);

	/** A tick that means "never", so an old value can't count as recent. */
	static final int NEVER = -100;
	/** At most this many reward items get a pop, so "Quest complete!" and the name are never pushed off. */
	static final int MAX_REWARD_POPS = 3;
	/** The size of the blank sidebar icon used if the real one can't be loaded. */
	static final int FALLBACK_ICON_PIXELS = 16;
	/** This release, for bug reports. A test keeps it equal to runelite-plugin.properties. */
	static final String PLUGIN_VERSION = "1.1.0";
	/** Where the sidebar button sits among the others; higher goes lower down. */
	static final int PANEL_PRIORITY = 9;
	/** The quests the Preview ceremony button cycles through, how many quest points each gives, and whether it's the
	 * Quest cape, so each click shows a different size. */
	static final String[] PREVIEW_QUESTS = {"Cook's Assistant", "Dragon Slayer II", "Every quest complete!"};
	static final int[] PREVIEW_POINTS = {1, 5, 5};
	static final boolean[] PREVIEW_CAPE = {false, false, true};
	/** XP from a lamp or book counts if it comes within this many ticks of the lamp leaving your pack. */
	static final int LAMP_TICKS = 2;
	/** The lamp glow: how big it is, how long it lasts, and how many glints and motes it makes. */
	static final float LAMP_GLOW_SIZE = 110f;
	static final double LAMP_GLOW_SECONDS = 1.0;
	static final int LAMP_GLINTS = 10;
	static final int LAMP_MOTES = 8;
	/** Item names that give XP when used: lamps and books. */
	private static final String[] XP_ITEMS = {"antique lamp", "lamp", "book of knowledge", "tome of experience"};
	/** Keeps only the red, green and blue of a colour, as 0xRRGGBB. */
	static final int RGB_MASK = 0xFFFFFF;
	static final int PREVIEW_REWARD_COINS = 500;
	/** How many ticks apart the chat line and the scroll can arrive and still belong to the same quest. */
	static final int NAME_WAIT_TICKS = 3;
	/** The longest the HD look waits for the quest's name and points, in ticks. */
	static final int STORY_WAIT_TICKS = 2;
	/** Items that arrive this many ticks either side of the scroll count as quest rewards. */
	static final int REWARD_TICKS = 3;
	/** At most this many reward items fly at once, so a big reward doesn't fill the screen. */
	static final int MAX_REWARDS = 6;
	/** A quest point jump bigger than any quest gives is the game loading your points, not a quest. */
	static final int MAX_POINT_JUMP = 10;
	/** The fewest quest points the game's "total" can be before it's trusted for the Quest cape line. */
	static final int MIN_TOTAL_POINTS = 300;
	/** Gold, for the ceremony's light and ring. */
	static final int GOLD_COLOUR = 0xFFD84A;
	/** How high above you the lamp glow sits. */
	static final int GLOW_HEIGHT = 120;
	/** How long after "Quest complete!" the quest's name rises, in seconds. */
	static final double NAME_DELAY_SECONDS = 0.05;
	/** Where rewards start: this high above you, spread out in a ring this wide. */
	static final int REWARD_START_HEIGHT = 260;
	static final int REWARD_SPREAD = 90;
	/** Height of your hands, where rewards fly to. */
	static final int HAND_HEIGHT = 80;
	/** How long each reward's flight takes, how far apart they start, and how fast they spin. */
	static final double REWARD_SECONDS = 0.8;
	static final double REWARD_STAGGER_SECONDS = 0.15;
	static final double REWARD_SPIN = 500;
	/** How much a reward grows in at the start and shrinks away at the end, in seconds. */
	static final double REWARD_GROW_SECONDS = 0.15;
	static final double REWARD_SHRINK_SECONDS = 0.15;
	/** How high a reward arcs on its way down. */
	static final double REWARD_ARC = 30;
	/** How many glints sparkle where each reward appears. */
	static final int REWARD_GLINTS = 6;
	/** The height the rewards' glints start at. */
	static final int REWARD_GLINT_HEIGHT = 240;
	/** At most this many XP pops per quest, so a quest that gives lots of skills stays readable. */
	static final int MAX_XP_POPS = 3;
	/** How far apart XP pops start, in seconds, so they rise one after another. */
	static final double XP_STAGGER_SECONDS = 0.05;
	/** How long after the ceremony starts the first XP pop rises, after "Quest complete!" and the name. */
	static final double XP_DELAY_SECONDS = 0.1;
	/** The XP the Preview ceremony button shows. */
	static final int PREVIEW_XP = 300;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ImmersiveQuestingConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private QuestOverlay overlay;

	@Inject
	private ChatMessageManager chatMessageManager;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ConfigManager configManager;

	private NavigationButton navButton;
	private QuestingPanel panel;

	// Your inventory last time, so new items can be spotted.
	private Map<Integer, Integer> lastInventory;
	// Items that arrived in the last few ticks, waiting to see if they're quest rewards.
	private final List<Reward> recent = new ArrayList<>();
	// When the quest scroll last opened, and how many rewards have flown for it.
	private int ceremonyTick = NEVER;
	private int rewardsFlown;
	// The last quest the game said you completed, when it said so, and whether its name has popped yet.
	private String questName;
	private int nameTick = NEVER;
	private boolean namePopped = true;
	// Your quest points last time, or -1 before the first reading.
	private int lastPoints = -1;
	// When a lamp or book last left your pack, and which preview the button shows next.
	private int lampTick = NEVER;
	// Whether the last quest the game named was a miniquest.
	private boolean miniquest;
	private int previewStep;
	// The quest points the last quest gave, when, whether that was every quest point, and whether the ceremony
	// has already been sized for it.
	private int lastGain;
	private int gainTick = NEVER;
	private boolean gainReachedAll;
	private boolean ceremonySized;
	/** Percent to a multiplier: the Effect size slider is in percent. */
	static final double PERCENT = 100.0;
	// Each skill's XP last time, and XP gained in the last few ticks, waiting to see if it's a quest reward.
	private final Map<Skill, Integer> lastXp = new EnumMap<>(Skill.class);
	private final List<XpGain> recentXp = new ArrayList<>();
	private int xpPopped;
	// Whether the HD look is waiting a moment for the quest's name, and whether the last XP item was a book.
	private boolean storyPending;
	private boolean lampIsBook;

	/**
	 * WHAT: One item that arrived, waiting to see if it's a quest reward.
	 * FUNCTION: It holds the item, how many, which tick it arrived on, and whether it has flown yet.
	 * WHY: Rewards can land just before or just after the scroll opens, so new items wait a few ticks.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final class Reward
	{
		final int itemId;
		final int quantity;
		final int tick;
		boolean flown;

		/**
		 * WHAT: Records an item that arrived.
		 * FUNCTION: It stores the item, the amount and the tick; flown starts false.
		 * WHY: Made in onItemContainerChanged().
		 * PRE: quantity is 1 or more.
		 * POST: The reward exists.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Reward(int itemId, int quantity, int tick)
		{
			this.itemId = itemId;
			this.quantity = quantity;
			this.tick = tick;
		}
	}

	/**
	 * WHAT: XP gained in one skill, waiting to see if it's a quest reward.
	 * FUNCTION: It holds the skill, how much XP, which tick, and whether it has popped yet.
	 * WHY: Quest XP can arrive just before or just after the scroll opens, like reward items.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final class XpGain
	{
		final Skill skill;
		final int amount;
		final int tick;
		boolean popped;

		/**
		 * WHAT: Records some XP gained.
		 * FUNCTION: It stores the skill, the amount and the tick; popped starts false.
		 * WHY: Made in onStatChanged().
		 * PRE: amount is more than 0.
		 * POST: The gain exists.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		XpGain(Skill skill, int amount, int tick)
		{
			this.skill = skill;
			this.amount = amount;
			this.tick = tick;
		}
	}

	/**
	 * WHAT: Runs a piece of the plugin and catches anything unexpected, so one surprise can't break the game client.
	 * FUNCTION: job.run() does the work inside a try. A RuntimeException (a bug, or game data that wasn't what we
	 * expected) is caught and logged at debug level with what, the name of the step, so it can be traced without
	 * filling anyone's log. Errors like running out of memory are not caught; those should never be hidden.
	 * WHY: Every event and button goes through here. It's a visual-only plugin, so the right response to a surprise is
	 * to skip that one effect and carry on.
	 * PRE: what names the step, for the log.
	 * POST: The job has run, or was skipped after an error.
	 * RETURN: Nothing.
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private static void safely(String what, Runnable job)
	{
		try
		{
			job.run();
		}
		catch (RuntimeException e)
		{
			LOG.debug("Skipped {} after an error", what, e);
		}
	}

	/**
	 * WHAT: Runs a piece of the plugin on the client thread, inside safely().
	 * FUNCTION: clientThread.invokeLater() moves the job to the client thread, where game data may be read, and
	 * safely() catches anything unexpected there.
	 * WHY: The panel's buttons run on Swing's thread, and shutting down tidies props that only the client thread may
	 * touch.
	 * PRE: Any thread.
	 * POST: The job is queued.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void onClientThread(String what, Runnable job)
	{
		clientThread.invokeLater(() -> safely(what, job));
	}

	/**
	 * WHAT: Whether two ticks are within a few ticks of each other.
	 * FUNCTION: If either is NEVER it's false. Otherwise Math.abs(a - b) <= window.
	 * WHY: Every "did these happen together?" check goes through here, so a remembered tick from before a hop (when
	 * the game's tick counter starts again) can never look recent.
	 * PRE: window is 0 or more.
	 * POST: Nothing changes.
	 * RETURN: true when they're close
	 * THROWS: Nothing.
	 */
	static boolean close(int a, int b, int window)
	{
		return a != NEVER && b != NEVER && Math.abs(a - b) <= window;
	}

	/**
	 * WHAT: Gives RuneLite the plugin's settings.
	 * FUNCTION: configManager.getConfig(ImmersiveQuestingConfig.class) makes the settings object, and @Provides lets
	 * RuneLite hand it to anything that asks.
	 * WHY: That's how the plugin reads your choices.
	 * PRE: Called by RuneLite's injector.
	 * POST: Nothing changes.
	 * RETURN: the settings
	 * THROWS: Nothing.
	 */
	@Provides
	ImmersiveQuestingConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ImmersiveQuestingConfig.class);
	}

	/**
	 * WHAT: The sidebar button's picture, or a blank one if it can't be loaded.
	 * FUNCTION: ImageUtil.loadImageResource(getClass(), "panel_icon.png") reads the picture from the plugin's jar. If that
	 * throws, or gives null, it logs at debug level and returns a blank FALLBACK_ICON_PIXELS square instead.
	 * WHY: A missing or broken picture should cost you the icon, not the whole plugin failing to start.
	 * PRE: Called from startUp().
	 * POST: Nothing changes.
	 * RETURN: the icon, never null
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private BufferedImage panelIcon()
	{
		try
		{
			BufferedImage icon = ImageUtil.loadImageResource(getClass(), "panel_icon.png");
			if (icon != null)
			{
				return icon;
			}
		}
		catch (RuntimeException e)
		{
			LOG.debug("Could not load the sidebar icon", e);
		}
		return new BufferedImage(FALLBACK_ICON_PIXELS, FALLBACK_ICON_PIXELS, BufferedImage.TYPE_INT_ARGB);
	}

	/**
	 * WHAT: Starts the plugin.
	 * FUNCTION: It clears the overlay, sets its rings and starts from a clean slate on the client thread, then builds
	 * the sidebar panel with its NavigationButton, which shows if config.showPanel() is on.
	 * WHY: RuneLite calls this when the plugin is turned on.
	 * PRE: Called by RuneLite.
	 * POST: The plugin is listening to game events.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	protected void startUp()
	{
		onClientThread("startUp", () ->
		{
			overlay.clear();
			overlay.setRings(config.groundRings());
			resetState();
		});
		overlayManager.add(overlay);
		BufferedImage icon = panelIcon();
		panel = new QuestingPanel(this, config, configManager);
		navButton = NavigationButton.builder()
			.tooltip("Immersive Questing")
			.icon(icon)
			.priority(PANEL_PRIORITY)
			.panel(panel)
			.build();
		if (config.showPanel())
		{
			clientToolbar.addNavigation(navButton);
		}
	}

	/**
	 * WHAT: Stops the plugin and removes everything it made.
	 * FUNCTION: It removes the overlay and the sidebar button, then clears the overlay, its models and
	 * everything it remembered on the client thread, the only thread allowed to touch them.
	 * WHY: Turning the plugin off must leave nothing behind.
	 * PRE: Called by RuneLite.
	 * POST: Nothing the plugin made is left showing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		if (navButton != null)
		{
			clientToolbar.removeNavigation(navButton);
		}
		onClientThread("shutDown", () ->
		{
			overlay.clear();
			overlay.getShow().shutDown();
			resetState();
		});
	}

	/**
	 * WHAT: Forgets everything the plugin had noticed.
	 * FUNCTION: It empties lastInventory, the waiting rewards and XP, and the quest name, sets every remembered tick
	 * back to NEVER (the game's tick counter starts again after a hop, so an old tick could look recent), and sets
	 * lastPoints back to -1 so the next reading is taken as a starting point rather than a jump.
	 * WHY: After logging out or hopping, nothing from before is still true.
	 * PRE: Client thread.
	 * POST: The plugin starts fresh.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void resetState()
	{
		lastInventory = null;
		recent.clear();
		recentXp.clear();
		lastXp.clear();
		ceremonyTick = NEVER;
		nameTick = NEVER;
		lampTick = NEVER;
		gainTick = NEVER;
		lastGain = 0;
		gainReachedAll = false;
		ceremonySized = true;
		miniquest = false;
		rewardsFlown = 0;
		xpPopped = 0;
		questName = null;
		namePopped = true;
		lastPoints = -1;
		storyPending = false;
	}

	/**
	 * WHAT: Clears effects when you log out, hop or load a new area.
	 * FUNCTION: LOGGED_IN does nothing. Anything else means old positions are useless, so overlay.clear()
	 * removes everything. LOADING (just a new area) stops there; a logout or hop also calls
	 * resetState().
	 * WHY: Effects only make sense in the area that was loaded.
	 * PRE: Client thread.
	 * POST: Effects are cleared, and state is reset unless only the map reloaded.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		safely("onGameStateChanged", () ->
		{
			GameState state = event.getGameState();
			if (state == GameState.LOGGED_IN)
			{
				return;
			}
			overlay.clear();
			if (state != GameState.LOADING)
			{
				resetState();
			}
		});
	}

	/**
	 * WHAT: Starts the ceremony when the game opens its "Quest complete!" scroll.
	 * FUNCTION: InterfaceID.QUESTSCROLL is the normal quest scroll and QUESTSCROLL_SPEEDRUN is the speedrun one;
	 * either calls ceremony().
	 * WHY: The scroll opening is the exact moment you finish a quest.
	 * PRE: Client thread.
	 * POST: The ceremony may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		safely("onWidgetLoaded", () ->
		{
			if (event.getGroupId() == InterfaceID.QUESTSCROLL || event.getGroupId() == InterfaceID.QUESTSCROLL_SPEEDRUN)
			{
				ceremony();
			}
		});
	}

	/**
	 * WHAT: Reads the quest's name from the game's "quest complete" chat line.
	 * FUNCTION: Only game messages are checked. Milestones.completedQuest() pulls the name out, and it's kept with the
	 * tick. If the scroll already opened within NAME_WAIT_TICKS, popName() shows it straight away.
	 * WHY: The chat line and the scroll can arrive in either order.
	 * PRE: Client thread.
	 * POST: The quest's name may be remembered and shown.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		safely("onChatMessage", () ->
		{
			if (event.getType() != ChatMessageType.GAMEMESSAGE)
			{
				return;
			}
			String name = Milestones.completedQuest(event.getMessage());
			if (name == null)
			{
				return;
			}
			questName = name;
			nameTick = client.getTickCount();
			miniquest = Milestones.isMiniquest(event.getMessage());
			if (close(nameTick, ceremonyTick, NAME_WAIT_TICKS) && !namePopped)
			{
				popName();
			}
		});
	}

	/**
	 * WHAT: Spots items arriving in your inventory, in case they're quest rewards.
	 * FUNCTION: counts() is compared with lastInventory, and every item with more than before is added to recent. If
	 * the scroll opened within REWARD_TICKS, flyRewards() sends it down. Old entries are dropped so the list stays
	 * short, but while the HD look waits to start, everything near the scroll is kept.
	 * WHY: Rewards can land just before or after the scroll, so both cases are covered.
	 * PRE: Client thread.
	 * POST: New items are remembered and may fly.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		safely("onItemContainerChanged", () ->
		{
			if (event.getContainerId() != InventoryID.INV)
			{
				return;
			}
			Map<Integer, Integer> now = counts(event.getItemContainer());
			Map<Integer, Integer> before = lastInventory;
			lastInventory = now;
			if (before == null)
			{
				return;
			}
			int tick = client.getTickCount();
			for (Map.Entry<Integer, Integer> e : before.entrySet())
			{
				if (now.getOrDefault(e.getKey(), 0) >= e.getValue())
				{
					continue;
				}
				String name = client.getItemDefinition(e.getKey()).getName();
				if (isXpItem(name))
				{
					lampTick = tick;
					lampIsBook = isXpBook(name);
				}
			}
			int around = storyPending ? ceremonyTick : tick;
			recent.removeIf(r -> !close(around, r.tick, REWARD_TICKS));
			for (Map.Entry<Integer, Integer> e : now.entrySet())
			{
				int gained = e.getValue() - before.getOrDefault(e.getKey(), 0);
				if (gained > 0)
				{
					recent.add(new Reward(e.getKey(), gained, tick));
				}
			}
			if (close(tick, ceremonyTick, REWARD_TICKS))
			{
				flyRewards();
			}
		});
	}

	/**
	 * WHAT: Spots XP gains: from a lamp or book, or as quest rewards.
	 * FUNCTION: lastXp.put() remembers each skill's XP. The first reading after logging in is your total, not a gain,
	 * so it's only stored. If a lamp or book left your pack within LAMP_TICKS, lampGlow() plays for it instead.
	 * Otherwise xp - before is the gain, and it's added to recentXp. If the scroll opened
	 * within REWARD_TICKS, popXp() shows it. Old gains are dropped so the list stays short, but while the HD look
	 * waits to start, every gain near the scroll is kept.
	 * WHY: Quest XP can land just before or after the scroll, like reward items.
	 * PRE: Client thread.
	 * POST: XP is remembered and may pop.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		safely("onStatChanged", () ->
		{
			Integer before = lastXp.put(event.getSkill(), event.getXp());
			if (before == null || event.getXp() <= before)
			{
				return;
			}
			int tick = client.getTickCount();
			if (close(tick, lampTick, LAMP_TICKS))
			{
				// XP from a lamp or book you just used: its own glow, not a quest reward.
				lampTick = NEVER;
				lampGlow(event.getSkill(), event.getXp() - before);
				return;
			}
			int around = storyPending ? ceremonyTick : tick;
			recentXp.removeIf(g -> !close(around, g.tick, REWARD_TICKS));
			recentXp.add(new XpGain(event.getSkill(), event.getXp() - before, tick));
			if (close(tick, ceremonyTick, REWARD_TICKS))
			{
				popXp();
			}
		});
	}

	/**
	 * WHAT: Watches your quest points for milestones.
	 * FUNCTION: event.getVarpId() == VarPlayerID.QP means your quest points changed, so checkMilestones() runs.
	 * WHY: Quest points only change when you finish a quest, so this is cheap.
	 * PRE: Client thread.
	 * POST: Milestone messages may be posted.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		safely("onVarbitChanged", () ->
		{
			if (event.getVarpId() == VarPlayerID.QP)
			{
				checkMilestones();
			}
		});
	}

	/**
	 * WHAT: Applies Ground rings and HD look at once, and shows or hides the sidebar button with "Sidebar panel".
	 * FUNCTION: It ignores other plugins' settings (CONFIG_GROUP). For groundRings, the particles' rings flag follows it
	 * and the panel's switch is updated on Swing's thread. For hdLook, everything stops and the panel's button is
	 * updated. For showPanel, clientToolbar.addNavigation() or removeNavigation() puts the button in or takes it out.
	 * WHY: The setting should work straight away, without restarting the plugin.
	 * PRE: Any thread.
	 * POST: The sidebar matches the setting.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		safely("onConfigChanged", () ->
		{
			if (!ImmersiveQuestingConfig.CONFIG_GROUP.equals(event.getGroup()))
			{
				return;
			}
			if ("groundRings".equals(event.getKey()))
			{
				// Applies at once: new rings stop, rings already showing vanish, and the panel's switch agrees.
				boolean on = config.groundRings();
				onClientThread("rings", () -> overlay.setRings(on));
				QuestingPanel shown = panel;
				if (shown != null)
				{
					SwingUtilities.invokeLater(() -> safely("ring switch", () -> shown.showRings(on)));
				}
				return;
			}
			if ("hdLook".equals(event.getKey()))
			{
				// Whatever is playing stops, so the two looks never mix, and the panel's button agrees.
				boolean on = config.hdLook();
				onClientThread("look", () ->
				{
					overlay.clear();
					storyPending = false;
				});
				QuestingPanel shown = panel;
				if (shown != null)
				{
					SwingUtilities.invokeLater(() -> safely("look button", () -> shown.showLook(on)));
				}
				return;
			}
			if (!"showPanel".equals(event.getKey()) || navButton == null)
			{
				return;
			}
			if (config.showPanel())
			{
				clientToolbar.addNavigation(navButton);
			}
			else
			{
				clientToolbar.removeNavigation(navButton);
			}
		});
	}

	/**
	 * WHAT: Plays the ceremony where you stand, a different size each click, for the panel's Preview button.
	 * FUNCTION: onClientThread() hops to the client thread, since the panel runs on Swing's. If you're logged in,
	 * previewStep picks the next of PREVIEW_QUESTS: a one-point quest, Dragon Slayer II (5 points) or the Quest
	 * cape. It plays burstAt() at that size with the pops, a sample reward of PREVIEW_REWARD_COINS coins and
	 * PREVIEW_XP Cooking XP. With HD look on, previewStory() plays it instead. It never touches the real ceremony's
	 * state, so items or XP you just got can't fly or pop during a preview.
	 * WHY: So you can see the whole ceremony without having to finish a quest.
	 * PRE: Any thread.
	 * POST: The ceremony plays when you're logged in.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewCeremony()
	{
		onClientThread("previewCeremony", () ->
		{
			Player player = client.getLocalPlayer();
			if (client.getGameState() != GameState.LOGGED_IN || player == null || player.getLocalLocation() == null)
			{
				return;
			}
			int step = previewStep++ % PREVIEW_QUESTS.length;
			WorldView wv = prepare(player);
			LocalPoint at = player.getLocalLocation();
			if (config.hdLook())
			{
				previewStory(at, step);
				return;
			}
			double now = QuestOverlay.seconds();
			if (config.ceremony())
			{
				double scale = config.scaleWithQuest() ? Milestones.ceremonyScale(PREVIEW_POINTS[step], PREVIEW_CAPE[step]) : 1.0;
				burstAt(at, effectSize() * scale);
				overlay.addPop(new QuestOverlay.Pop(-1, "Quest complete!", at.getX(), at.getY(), wv.getPlane(), now));
				overlay.addPop(new QuestOverlay.Pop(-1, PREVIEW_QUESTS[step], at.getX(), at.getY(), wv.getPlane(), now + NAME_DELAY_SECONDS));
			}
			if (config.rewardFlight())
			{
				flyReward(ItemID.COINS, PREVIEW_REWARD_COINS, 0, true);
			}
			if (config.xpPops())
			{
				overlay.addPop(new QuestOverlay.Pop(-1, xpText(Skill.COOKING, PREVIEW_XP), at.getX(), at.getY(), wv.getPlane(),
					now + XP_DELAY_SECONDS));
			}
		});
	}

	/**
	 * WHAT: The preview in the HD look.
	 * FUNCTION: The same quests as the original look's preview, by step, with the same reward and XP. With the
	 * ceremony off, only the reward and the XP play.
	 * WHY: What you see in a preview is what you'd get with your settings.
	 * PRE: Client thread. step is a place in PREVIEW_QUESTS.
	 * POST: The show is playing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewStory(LocalPoint at, int step)
	{
		boolean gifts = config.rewardFlight() || config.xpPops();
		if (config.ceremony())
		{
			startStory(at, PREVIEW_QUESTS[step], QuestScene.stepOf(PREVIEW_POINTS[step]), PREVIEW_CAPE[step], gifts);
		}
		else
		{
			overlay.readyShow(at).giftsOnly();
		}
		if (config.rewardFlight())
		{
			flyReward(ItemID.COINS, PREVIEW_REWARD_COINS, 0, true);
		}
		if (config.xpPops())
		{
			overlay.getShow().xp(xpText(Skill.COOKING, PREVIEW_XP), ceremonyColour());
		}
	}

	/**
	 * WHAT: Moves every prop, once a frame.
	 * FUNCTION: Props.update() moves the falling rewards along their paths, spins and shrinks them, and
	 * removes the ones that are done.
	 * WHY: Running every frame, not every tick, keeps them gliding smoothly.
	 * PRE: Client thread.
	 * POST: Props are in their new places.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		safely("onBeforeRender", () -> overlay.getProps().update(QuestOverlay.seconds()));
	}

	/**
	 * WHAT: Takes a first reading of your quest points after you log in, and starts a waiting HD ceremony.
	 * FUNCTION: While lastPoints is -1, client.getVarpValue(VarPlayerID.QP) becomes the starting point, so logging
	 * in never counts as reaching every milestone at once. playStory() runs once storyReady() says so.
	 * WHY: Without a starting point, the first change would look like a jump from 0.
	 * PRE: Client thread.
	 * POST: lastPoints holds your quest points.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onGameTick(GameTick event)
	{
		safely("onGameTick", () ->
		{
			if (lastPoints < 0 && client.getGameState() == GameState.LOGGED_IN)
			{
				lastPoints = client.getVarpValue(VarPlayerID.QP);
			}
			if (storyPending && storyReady())
			{
				playStory();
			}
		});
	}

	/**
	 * WHAT: Notes how many quest points a quest gave, and posts a chat message for every milestone you passed.
	 * FUNCTION: points is your quest points now. If there's no starting point yet, the points went down, or they jumped
	 * by more than MAX_POINT_JUMP (the game loading them at login), it just becomes the new starting point.
	 * Otherwise lastGain and gainTick remember the gain, so the ceremony can be sized by it; if the ceremony already
	 * started, encore() tops it up. Then Milestones.crossed(lastPoints, points, total) gives the lines, and each is
	 * posted with say(). total comes from VarPlayerID.QP_TOTAL and is only trusted when it's at least MIN_TOTAL_POINTS.
	 * WHY: Milestones like 32 quest points open new content, and they're worth knowing about the moment you reach them.
	 * PRE: Client thread.
	 * POST: lastPoints is updated; messages may be posted.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void checkMilestones()
	{
		int points = client.getVarpValue(VarPlayerID.QP);
		int before = lastPoints;
		lastPoints = points;
		if (before < 0 || points <= before || points - before > MAX_POINT_JUMP)
		{
			return;
		}
		int total = client.getVarpValue(VarPlayerID.QP_TOTAL);
		int trusted = total >= MIN_TOTAL_POINTS ? total : 0;
		lastGain = points - before;
		gainTick = client.getTickCount();
		gainReachedAll = trusted > 0 && before < trusted && points >= trusted;
		if (close(gainTick, ceremonyTick, NAME_WAIT_TICKS) && !ceremonySized)
		{
			encore();
		}
		if (!config.milestoneMessages())
		{
			return;
		}
		for (String line : Milestones.crossed(before, points, trusted))
		{
			say(line);
		}
	}

	/**
	 * WHAT: Posts a line in your chat box.
	 * FUNCTION: ChatMessageBuilder with ChatColorType.HIGHLIGHT colours the text, and chatMessageManager.queue() adds it
	 * to the chat box as a game message. It's only shown to you.
	 * WHY: Milestones are best as a short note in chat rather than something on screen.
	 * PRE: line is not null.
	 * POST: The line is queued for the chat box.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void say(String line)
	{
		String message = new ChatMessageBuilder().append(ChatColorType.HIGHLIGHT).append(line).build();
		chatMessageManager.queue(QueuedMessage.builder().type(ChatMessageType.GAMEMESSAGE).runeLiteFormattedMessage(message).build());
	}

	/**
	 * WHAT: The quest complete ceremony.
	 * FUNCTION: It notes ceremonyTick and resets rewardsFlown. size is the Effect size slider times questScale(), which
	 * is bigger for quests that gave more quest points (if that's known yet). If the ceremony is on, a gold GLOW and
	 * RIPPLE sized by it appear around you with bursts of GLINT, MOTE and SPARK, and "Quest complete!" pops up. If
	 * the game already said which quest it was (within NAME_WAIT_TICKS), popName() shows it too. Then flyRewards()
	 * sends down any items that arrived just before. With HD look on, playStory() plays it a moment later instead.
	 * WHY: It turns the end of a quest into a proper moment.
	 * PRE: Client thread.
	 * POST: Particles and pops may be added; rewards may fly.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void ceremony()
	{
		ceremonyTick = client.getTickCount();
		rewardsFlown = 0;
		xpPopped = 0;
		namePopped = false;
		boolean gainKnown = close(gainTick, ceremonyTick, NAME_WAIT_TICKS);
		ceremonySized = gainKnown;
		if (config.hdLook())
		{
			// The book needs to know whose story it tells, so it waits for the rest of this tick.
			ceremonySized = true;
			storyPending = true;
			return;
		}
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return;
		}
		WorldView wv = prepare(player);
		LocalPoint at = player.getLocalLocation();
		if (config.ceremony())
		{
			// A miniquest gives no quest points, so it gets the small ceremony.
			boolean mini = miniquest && close(nameTick, ceremonyTick, NAME_WAIT_TICKS);
			double size = effectSize() * (gainKnown ? questScale() : mini ? Milestones.SMALL_QUEST_SCALE : 1.0);
			burstAt(at, size);
			overlay.addPop(new QuestOverlay.Pop(-1, "Quest complete!", at.getX(), at.getY(), wv.getPlane(),
				QuestOverlay.seconds()));
		}
		if (questName != null && close(nameTick, ceremonyTick, NAME_WAIT_TICKS))
		{
			popName();
		}
		flyRewards();
		popXp();
	}

	/**
	 * WHAT: Whether the HD look knows enough to start.
	 * FUNCTION: The quest's name has to be known, and its quest points unless it's a miniquest. It never waits longer
	 * than STORY_WAIT_TICKS.
	 * WHY: The scroll, the chat line and the points arrive in any order, but nearly always in the same tick.
	 * PRE: Client thread. A quest scroll has opened.
	 * POST: Nothing changes.
	 * RETURN: true when it can start
	 * THROWS: Nothing.
	 */
	private boolean storyReady()
	{
		return isNamed() && (miniquest || close(gainTick, ceremonyTick, NAME_WAIT_TICKS))
			|| client.getTickCount() - ceremonyTick >= STORY_WAIT_TICKS;
	}

	/**
	 * WHAT: Whether the game has said which quest the scroll is for.
	 * FUNCTION: There's a name, and it came within NAME_WAIT_TICKS of the scroll.
	 * WHY: A name from an earlier quest must not be used for this one.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true when the name is known
	 * THROWS: Nothing.
	 */
	private boolean isNamed()
	{
		return questName != null && close(nameTick, ceremonyTick, NAME_WAIT_TICKS);
	}

	/**
	 * WHAT: The quest complete ceremony in the HD look.
	 * FUNCTION: It's sized by the quest points you got. If the game hasn't said, a miniquest is small and any other
	 * quest goes by the points in its story. Your rewards and XP follow. With the ceremony off, only those play.
	 * WHY: The book opens with the quest's own story.
	 * PRE: Client thread. storyReady() is true.
	 * POST: The show is playing, and nothing waits any more.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void playStory()
	{
		storyPending = false;
		Player player = client.getLocalPlayer();
		LocalPoint at = player == null ? null : player.getLocalLocation();
		if (at == null)
		{
			return;
		}
		prepare(player);
		if (config.ceremony())
		{
			String quest = isNamed() ? questName : null;
			boolean gainKnown = close(gainTick, ceremonyTick, NAME_WAIT_TICKS);
			boolean cape = gainKnown && gainReachedAll;
			int step = gainKnown ? QuestScene.stepOf(lastGain) : quest == null ? QuestScene.USUAL_STEP
				: QuestScene.stepOf(miniquest ? 0 : overlay.getShow().getStories().find(quest).points);
			namePopped = cape || quest != null;
			startStory(at, quest, step, cape, hasGifts());
		}
		else
		{
			overlay.readyShow(at).giftsOnly();
		}
		flyRewards();
		popXp();
	}

	/**
	 * WHAT: Whether rewards or XP that will be shown have come with this quest already.
	 * FUNCTION: Looks for items and XP within REWARD_TICKS of the scroll, for the settings that are on.
	 * WHY: The book stays open longer when there's something to give you.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true when there's something to show
	 * THROWS: Nothing.
	 */
	private boolean hasGifts()
	{
		return config.rewardFlight() && recent.stream().anyMatch(r -> close(r.tick, ceremonyTick, REWARD_TICKS))
			|| config.xpPops() && recentXp.stream().anyMatch(g -> close(g.tick, ceremonyTick, REWARD_TICKS));
	}

	/**
	 * WHAT: Opens the storybook.
	 * FUNCTION: It finds the quest's story and starts it in your style, size and colour. The Quest cape has a story
	 * of its own. With "Scale with the quest" off, every quest gets the usual step.
	 * WHY: The real ceremony and the preview start it the same way.
	 * PRE: Client thread. quest is null while its name isn't known.
	 * POST: The book is opening.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void startStory(LocalPoint at, String quest, int questStep, boolean cape, boolean gifts)
	{
		HdShow show = overlay.readyShow(at);
		int step = !config.scaleWithQuest() ? QuestScene.USUAL_STEP : cape ? QuestScene.CAPE_STEP : questStep;
		String name = cape ? Stories.CAPE_NAME : quest;
		show.ceremony(new QuestScene(show.getStories().find(name), step, effectSize(), ceremonyColour()),
			config.effectStyle(), cape ? "Every quest complete!" : "Quest complete!", name, gifts);
	}

	/**
	 * WHAT: Points the overlay at the worldview and floor you're on.
	 * FUNCTION: setView() gets both, and setRings() the Ground rings setting.
	 * WHY: Every effect starts in the right place with the setting you have now.
	 * PRE: Client thread. player is you.
	 * POST: The overlay draws on that worldview and floor.
	 * RETURN: the worldview you're in
	 * THROWS: Nothing.
	 */
	private WorldView prepare(Player player)
	{
		WorldView wv = viewOf(player);
		overlay.setView(wv.getId(), wv.getPlane());
		overlay.setRings(config.groundRings());
		return wv;
	}

	/**
	 * WHAT: The ceremony's light and particles, in your chosen style, at any size.
	 * FUNCTION: Ceremonies.play()
	 * draws the style you picked (Classic, Fireworks or Starfall) in ceremonyColour(), with motes and sparks, all
	 * sized by size.
	 * WHY: Shared by the ceremony and its encore, so both look the same.
	 * PRE: Client thread. at is where you stand; size is a multiplier, 1.0 being normal.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void burstAt(LocalPoint at, double size)
	{
		Particles p = overlay.getParticles();
		Ceremonies.play(config.effectStyle(), p, at.getX(), at.getY(), ceremonyColour(), size, Particles.Kind.MOTE,
			Particles.Kind.SPARK);
	}

	/**
	 * WHAT: Tops up a ceremony that started before the game said how many quest points the quest gave.
	 * FUNCTION: ceremonySized stops it running twice. If questScale() is more than 1, a second burstAt() plays with the
	 * extra part only (questScale() - 1), so a big quest swells into a bigger ceremony a moment after it starts.
	 * WHY: The quest points can arrive a tick after the scroll, and a big quest should still feel big.
	 * PRE: Client thread.
	 * POST: Extra particles may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void encore()
	{
		ceremonySized = true;
		double extra = questScale() - 1.0;
		Player player = client.getLocalPlayer();
		if (!config.ceremony() || extra <= 0 || player == null || player.getLocalLocation() == null)
		{
			return;
		}
		burstAt(player.getLocalLocation(), effectSize() * extra);
	}

	/**
	 * WHAT: How much bigger this quest's ceremony is, from the quest points it gave.
	 * FUNCTION: With "Scale with the quest" off it's always 1.0. Otherwise Milestones.ceremonyScale(lastGain,
	 * gainReachedAll) decides, from small (one point) up to the Quest cape.
	 * WHY: Kept in one place for the ceremony and the encore.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the multiplier, 1.0 being normal
	 * THROWS: Nothing.
	 */
	private double questScale()
	{
		return config.scaleWithQuest() ? Milestones.ceremonyScale(lastGain, gainReachedAll) : 1.0;
	}

	/**
	 * WHAT: The Effect size slider as a multiplier.
	 * FUNCTION: config.effectSize() is kept between MIN_EFFECT_SIZE and MAX_EFFECT_SIZE (a hand-edited settings file
	 * could hold anything), then / PERCENT turns 150% into 1.5.
	 * WHY: Every glow and burst is multiplied by it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the multiplier
	 * THROWS: Nothing.
	 */
	private double effectSize()
	{
		int clamped = Math.max(ImmersiveQuestingConfig.MIN_EFFECT_SIZE, Math.min(ImmersiveQuestingConfig.MAX_EFFECT_SIZE,
			config.effectSize()));
		return clamped / PERCENT;
	}

	/**
	 * WHAT: A soft glow and an XP pop when you use a lamp or book, like "+20,000 Herblore XP".
	 * FUNCTION: If Lamps and books glow is on, a small GLOW in ceremonyColour() (LAMP_GLOW_SIZE times the Effect size)
	 * appears over you with a few GLINT and MOTE, and xpText(skill, gained) rises as a pop.
	 * With HD look on, HdShow.lamp() plays it instead.
	 * WHY: Lots of quest and diary XP comes later from lamps and books; this gives it a moment too.
	 * PRE: Client thread. gained is the XP the lamp or book gave.
	 * POST: Particles and a pop may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void lampGlow(Skill skill, int gained)
	{
		Player player = client.getLocalPlayer();
		if (!config.lampGlow() || player == null || player.getLocalLocation() == null)
		{
			return;
		}
		WorldView wv = prepare(player);
		LocalPoint at = player.getLocalLocation();
		double size = effectSize();
		if (config.hdLook())
		{
			overlay.readyShow(at).lamp(lampIsBook, xpText(skill, gained), size, ceremonyColour());
			return;
		}
		Particles p = overlay.getParticles();
		p.single(Particles.Kind.GLOW, at.getX(), at.getY(), GLOW_HEIGHT, ceremonyColour(), (float) (LAMP_GLOW_SIZE * size), LAMP_GLOW_SECONDS);
		p.burst(Particles.Kind.GLINT, at.getX(), at.getY(), GLOW_HEIGHT, LAMP_GLINTS, size);
		p.burst(Particles.Kind.MOTE, at.getX(), at.getY(), 0, LAMP_MOTES, size);
		overlay.addPop(new QuestOverlay.Pop(-1, xpText(skill, gained), at.getX(), at.getY(), wv.getPlane(),
			QuestOverlay.seconds()));
	}

	/**
	 * WHAT: Whether an item is an XP lamp or book.
	 * FUNCTION: It lowercases the name and checks it against XP_ITEMS ("antique lamp", "lamp", "book of knowledge",
	 * "tome of experience"), so an oil lamp or a bullseye lamp doesn't count.
	 * WHY: Only lamps and books you use for XP should glow.
	 * PRE: name may be null.
	 * POST: Nothing changes.
	 * RETURN: true for an XP lamp or book
	 * THROWS: Nothing.
	 */
	static boolean isXpItem(String name)
	{
		String n = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT);
		for (String item : XP_ITEMS)
		{
			if (n.equals(item))
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * WHAT: Whether an XP item is a book and not a lamp.
	 * FUNCTION: Its name has "book" or "tome" in it.
	 * WHY: The HD look opens a small book for these, and a lamp gives golden smoke.
	 * PRE: isXpItem(name) is true.
	 * POST: Nothing changes.
	 * RETURN: true for a book
	 * THROWS: Nothing.
	 */
	static boolean isXpBook(String name)
	{
		String n = name.toLowerCase(java.util.Locale.ROOT);
		return n.contains("book") || n.contains("tome");
	}

	/**
	 * WHAT: The ceremony's colour, as 0xRRGGBB.
	 * FUNCTION: config.ceremonyColour().getRGB() & RGB_MASK keeps just the colour, dropping its see-through part. If
	 * no colour is set, GOLD_COLOUR is used.
	 * WHY: Gold by default, but anyone can pick their own.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the colour
	 * THROWS: Nothing.
	 */
	private int ceremonyColour()
	{
		java.awt.Color c = config.ceremonyColour();
		return c == null ? GOLD_COLOUR : c.getRGB() & RGB_MASK;
	}

	/**
	 * WHAT: Pops each quest XP reward over you, like "+1,350 Cooking XP".
	 * FUNCTION: Each gain in recentXp that came within REWARD_TICKS of the scroll and hasn't popped yet gets a pop.
	 * xpText() writes the text. The first rises XP_DELAY_SECONDS after the ceremony, after "Quest complete!" and the
	 * name, and each next one XP_STAGGER_SECONDS later, up to MAX_XP_POPS per quest.
	 * With HD look on, HdShow.xp() lists them instead.
	 * WHY: XP is half of most quest rewards, so it gets its moment too.
	 * PRE: Client thread.
	 * POST: XP pops may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void popXp()
	{
		Player player = client.getLocalPlayer();
		if (!config.xpPops() || storyPending || player == null || player.getLocalLocation() == null)
		{
			return;
		}
		LocalPoint at = player.getLocalLocation();
		int plane = viewOf(player).getPlane();
		for (XpGain g : recentXp)
		{
			if (g.popped || !close(g.tick, ceremonyTick, REWARD_TICKS) || xpPopped >= MAX_XP_POPS)
			{
				continue;
			}
			g.popped = true;
			if (config.hdLook())
			{
				xpPopped++;
				overlay.readyShow(at).xp(xpText(g.skill, g.amount), ceremonyColour());
				continue;
			}
			double start = QuestOverlay.seconds() + XP_DELAY_SECONDS + xpPopped++ * XP_STAGGER_SECONDS;
			overlay.addPop(new QuestOverlay.Pop(-1, xpText(g.skill, g.amount), at.getX(), at.getY(), plane, start));
		}
	}

	/**
	 * WHAT: The text for an XP pop, like "+1,350 Cooking XP".
	 * FUNCTION: String.format("%,d", amount) adds the thousands commas, and skill.getName() gives the skill's name.
	 * WHY: Kept on its own so it can be tested.
	 * PRE: skill is not null.
	 * POST: Nothing changes.
	 * RETURN: the text
	 * THROWS: Nothing.
	 */
	static String xpText(Skill skill, int amount)
	{
		return "+" + String.format("%,d", amount) + " " + skill.getName() + " XP";
	}

	/**
	 * WHAT: Pops the quest's name over you, just after "Quest complete!".
	 * FUNCTION: namePopped stops it showing twice. The pop starts NAME_DELAY_SECONDS later, so it rises in the next row
	 * up instead of on top of "Quest complete!". With HD look on, it's written under the title instead.
	 * WHY: Seeing the quest's name is what makes it feel personal.
	 * PRE: Client thread. questName is not null.
	 * POST: A pop may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void popName()
	{
		if (storyPending)
		{
			// The book hasn't opened yet. It takes the name with it when it does.
			return;
		}
		namePopped = true;
		if (config.hdLook())
		{
			overlay.getShow().nameQuest(questName);
			return;
		}
		Player player = client.getLocalPlayer();
		if (!config.ceremony() || player == null || player.getLocalLocation() == null)
		{
			return;
		}
		LocalPoint at = player.getLocalLocation();
		overlay.addPop(new QuestOverlay.Pop(-1, questName, at.getX(), at.getY(), viewOf(player).getPlane(),
			QuestOverlay.seconds() + NAME_DELAY_SECONDS));
	}

	/**
	 * WHAT: Sends every waiting reward down to you.
	 * FUNCTION: Each entry in recent that arrived within REWARD_TICKS of the scroll and hasn't flown yet goes to
	 * flyReward(), up to MAX_REWARDS for this quest.
	 * WHY: Called when the scroll opens (for items that came first) and when items arrive (for items that came after).
	 * In the HD look they wait until the book opens, so nothing is sent while storyPending is true.
	 * PRE: Client thread.
	 * POST: Rewards are marked as flown.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void flyRewards()
	{
		if (!config.rewardFlight() || storyPending)
		{
			return;
		}
		Iterator<Reward> it = recent.iterator();
		while (it.hasNext())
		{
			Reward r = it.next();
			if (r.flown || !close(r.tick, ceremonyTick, REWARD_TICKS) || rewardsFlown >= MAX_REWARDS)
			{
				continue;
			}
			r.flown = true;
			flyReward(r.itemId, r.quantity, rewardsFlown, rewardsFlown++ < MAX_REWARD_POPS);
		}
	}

	/**
	 * WHAT: One reward floats down out of the light and into your hands.
	 * FUNCTION: angle spreads each reward around a ring REWARD_SPREAD wide, REWARD_START_HEIGHT above you. The launch is
	 * delayed by index * REWARD_STAGGER_SECONDS so they come down one after another. It spins, grows in, and shrinks
	 * away as it reaches HAND_HEIGHT. A few glints sparkle where it appears, and for the first
	 * MAX_REWARD_POPS rewards (showPop) a "+5 Coins" style pop rises at the same moment. With HD look on,
	 * HdShow.reward() plays it instead.
	 * WHY: The reward is the payoff, so you see it arrive.
	 * PRE: Client thread. index is which reward this is, starting at 0.
	 * POST: A prop, particles and a pop are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void flyReward(int itemId, int quantity, int index, boolean showPop)
	{
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return;
		}
		WorldView wv = viewOf(player);
		LocalPoint at = player.getLocalLocation();
		String text = "+" + Math.max(1, quantity) + " " + client.getItemDefinition(itemId).getName();
		if (config.hdLook())
		{
			overlay.readyShow(at).reward(itemId, text, effectSize(), ceremonyColour());
			return;
		}
		double now = QuestOverlay.seconds() + index * REWARD_STAGGER_SECONDS;
		double angle = index * Math.PI * 2 / MAX_REWARDS;
		double fromX = at.getX() + Math.cos(angle) * REWARD_SPREAD;
		double fromY = at.getY() + Math.sin(angle) * REWARD_SPREAD;
		Props props = overlay.getProps();
		Prop p = props.launch(props.getModels().item(itemId, GameUnits.NORMAL_SCALE), PropGroup.FLOATING, wv.getPlane(),
			fromX, fromY, REWARD_START_HEIGHT, at.getX(), at.getY(), HAND_HEIGHT, REWARD_ARC, REWARD_SECONDS, false, 0, now);
		if (p != null)
		{
			p.spinPerSecond = REWARD_SPIN;
			p.expires = now + REWARD_SECONDS;
			p.resize(itemId, GameUnits.NORMAL_SCALE, REWARD_GROW_SECONDS, REWARD_SHRINK_SECONDS);
		}
		overlay.getParticles().burst(Particles.Kind.GLINT, fromX, fromY, REWARD_GLINT_HEIGHT, REWARD_GLINTS,
			effectSize());
		if (showPop)
		{
			overlay.addPop(new QuestOverlay.Pop(itemId, text, at.getX(), at.getY(), wv.getPlane(), now));
		}
	}

	/**
	 * WHAT: How many of each item a container holds.
	 * FUNCTION: counts.merge(id, quantity, Integer::sum) adds up stacks of the same item, skipping empty slots.
	 * WHY: Comparing two of these is how new items are found.
	 * PRE: container may be null.
	 * POST: Nothing changes.
	 * RETURN: item id to count; empty when there's no container
	 * THROWS: Nothing.
	 */
	private static Map<Integer, Integer> counts(ItemContainer container)
	{
		Map<Integer, Integer> counts = new HashMap<>();
		if (container == null)
		{
			return counts;
		}
		for (Item item : container.getItems())
		{
			if (item.getId() > 0 && item.getQuantity() > 0)
			{
				counts.merge(item.getId(), item.getQuantity(), Integer::sum);
			}
		}
		return counts;
	}

	/**
	 * WHAT: The worldview you're in: the main world, or your Sailing boat.
	 * FUNCTION: player.getWorldView(), or client.getTopLevelWorldView() if that's missing.
	 * WHY: On a boat, positions belong to the boat.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the worldview
	 * THROWS: Nothing.
	 */
	private WorldView viewOf(Player player)
	{
		WorldView wv = player == null ? null : player.getWorldView();
		return wv != null ? wv : client.getTopLevelWorldView();
	}
}
