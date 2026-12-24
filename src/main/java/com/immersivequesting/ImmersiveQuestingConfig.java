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

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

/**
 * WHAT: Every setting Immersive Questing has, grouped into Ceremony, Look, Rewards and Messages.
 * FUNCTION: Each method is one setting, grouped into sections by @ConfigSection. The @ConfigItem above it gives its
 * keyName (how it's saved), its name and description (what you see) and its section, and the body, like
 * return true;, is the default. RuneLite builds the settings screen from this and saves your choices per player.
 * WHY: A few simple switches, so people can keep the parts they like and tune the look.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
@ConfigGroup(ImmersiveQuestingConfig.CONFIG_GROUP)
public interface ImmersiveQuestingConfig extends Config
{
	/** The name every setting is saved under. Never change it, or people lose their settings. */
	String CONFIG_GROUP = "immersivequesting";
	/** The smallest and biggest the Effect size slider goes, in percent. */
	int MIN_EFFECT_SIZE = 25;
	int MAX_EFFECT_SIZE = 300;

	/**
	 * WHAT: The ceremony styles you can pick from.
	 * FUNCTION: Each value has the label you see: Classic, Fireworks or Starfall. Ceremonies.play() draws each one,
	 * and HdCeremonies.play() does in the HD look.
	 * WHY: People like different looks; more styles can be added here later.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum EffectStyle
	{
		CLASSIC("Classic"), FIREWORKS("Fireworks"), STARFALL("Starfall");

		private final String label;

		/**
		 * WHAT: Sets up one style.
		 * FUNCTION: It stores the label shown in the settings and the panel.
		 * WHY: Each constant passes its own label.
		 * PRE: label is not null.
		 * POST: The style is ready to use.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		EffectStyle(String label)
		{
			this.label = label;
		}

		/**
		 * WHAT: The text shown for this style.
		 * FUNCTION: return label; so the dropdown shows "Fireworks" instead of FIREWORKS.
		 * WHY: It reads nicer in the settings.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the label
		 * THROWS: Nothing.
		 */
		@Override
		public String toString()
		{
			return label;
		}
	}

	/** Settings section: The quest complete ceremony and how big it is */
	@ConfigSection(name = "Ceremony", description = "The quest complete ceremony and how big it is", position = 0)
	String ceremonySection = "ceremony";

	/** Settings section: The ceremony's colour, the ring on the ground and the HD look */
	@ConfigSection(name = "Look",
		description = "The ceremony's colour, the ring on the ground and the HD look", position = 1)
	String lookSection = "look";

	/** Settings section: Rewards, XP, and lamps and books */
	@ConfigSection(name = "Rewards", description = "Rewards, XP, and lamps and books", position = 2)
	String rewardSection = "reward";

	/** Settings section: Milestone messages and the sidebar panel */
	@ConfigSection(name = "Messages and panel", description = "Milestone messages and the sidebar panel", position = 3)
	String messageSection = "message";

	/**
	 * WHAT: The quest complete ceremony: light, sparkles and the quest's name rising over you.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: Finishing a quest is a big moment; this makes it feel like one.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "ceremony", name = "Quest complete ceremony", description = "Golden light, sparkles and the quest's name rising over you when you finish a quest", section = ceremonySection, position = 0)
	default boolean ceremony()
	{
		return true;
	}

	/**
	 * WHAT: Bigger quests get a bigger ceremony.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: A one-point quest and Dragon Slayer II shouldn't feel the same; the Quest cape gets the biggest of all.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "scaleWithQuest", name = "Scale with the quest", description = "Quests that give more quest points get a bigger ceremony, and the Quest cape the biggest", section = ceremonySection, position = 1)
	default boolean scaleWithQuest()
	{
		return true;
	}

	/**
	 * WHAT: How big every effect is, from 25% to 300%. It's also a slider in the sidebar panel.
	 * FUNCTION: RuneLite calls this to read what you picked. return 100; is the default.
	 * WHY: Some like a huge celebration, some like it quiet; this lets anyone tune it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@Range(min = MIN_EFFECT_SIZE, max = MAX_EFFECT_SIZE)
	@Units(Units.PERCENT)
	@ConfigItem(keyName = "effectSize", name = "Effect size", description = "How big every effect is, from 25% to 300%. Also a slider in the sidebar panel.", section = ceremonySection, position = 2)
	default int effectSize()
	{
		return 100;
	}

	/**
	 * WHAT: The colour of the ceremony's light and ring. Gold unless you pick another.
	 * FUNCTION: RuneLite calls this to read what you picked. return new Color(0xFFD84A); is the default.
	 * WHY: Some people like their celebration in their own colour.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "ceremonyColour", name = "Ceremony colour", description = "The colour of the ceremony's light and ring", section = lookSection, position = 3)
	default Color ceremonyColour()
	{
		return new Color(0xFFD84A);
	}

	/**
	 * WHAT: The ring that spreads across the ground around you during a ceremony.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: Some people don't like the circles (it was asked for in Immersive Skilling too), so they can be hidden.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "groundRings", name = "Ground rings", description = "The ring that spreads across the ground around you. Turn off to hide it; everything else still plays.", section = lookSection, position = 4)
	default boolean groundRings()
	{
		return true;
	}

	/**
	 * WHAT: Your quest rewards fly down to you instead of just appearing in your pack.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: The reward is the payoff, so you get to see it arrive.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "rewardFlight", name = "Rewards fly to you", description = "Reward items float down out of the light and into your pack", section = rewardSection, position = 5)
	default boolean rewardFlight()
	{
		return true;
	}

	/**
	 * WHAT: Quest XP rises over you as pops, like "+1,350 Cooking XP".
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: XP is half of most quest rewards, so it gets its moment too.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "xpPops", name = "XP pops", description = "Quest XP rises over you, like +1,350 Cooking XP", section = rewardSection, position = 6)
	default boolean xpPops()
	{
		return true;
	}

	/**
	 * WHAT: Using an XP lamp or book gives a soft glow and an XP pop.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: Lots of quest and diary XP comes later from lamps and books, and that deserves a moment too.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "lampGlow", name = "Lamps and books glow", description = "Using an XP lamp or book gives a soft glow and an XP pop, like +20,000 Herblore XP", section = rewardSection, position = 7)
	default boolean lampGlow()
	{
		return true;
	}

	/**
	 * WHAT: A chat message when you reach a quest point milestone.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: Milestones like 32 quest points open new content, and they're worth a note.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "milestoneMessages", name = "Milestone messages", description = "A chat message when you reach a quest point milestone, such as unlocking the Champions' Guild", section = messageSection, position = 8)
	default boolean milestoneMessages()
	{
		return true;
	}

	/**
	 * WHAT: Shows the Immersive Questing panel in RuneLite's sidebar.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: The panel has the slider and buttons, but some people like a tidy sidebar.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "showPanel", name = "Sidebar panel", description = "Show the Immersive Questing panel, with the size slider, Preview, Report bug and Suggest", section = messageSection, position = 9)
	default boolean showPanel()
	{
		return true;
	}

	/**
	 * WHAT: Which look the effects have.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default: a storybook with each
	 * quest's own story. Off brings back the original look. It's also the button at the top of the panel.
	 * WHY: Some people like it how it was.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "hdLook",
		name = "HD look",
		description = "A storybook with each quest's own characters and items. Off brings back the original look",
		section = lookSection,
		position = 10
	)
	default boolean hdLook()
	{
		return true;
	}

	/**
	 * WHAT: Which ceremony style plays: Classic, Fireworks or Starfall.
	 * FUNCTION: RuneLite calls this to read what you picked. return EffectStyle.CLASSIC; is the default. It's also three
	 * buttons in the sidebar panel.
	 * WHY: People like different looks; the colour, size and ring settings work with every style.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "effectStyle", name = "Style", description = "How the ceremony looks: Classic, Fireworks or Starfall. Also buttons in the sidebar panel.", section = ceremonySection, position = 1)
	default EffectStyle effectStyle()
	{
		return EffectStyle.CLASSIC;
	}
}
