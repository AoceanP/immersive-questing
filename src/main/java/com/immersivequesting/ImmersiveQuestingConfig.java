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

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

/**
 * WHAT: Every setting Immersive Questing has.
 * FUNCTION: Each method is one setting. The @ConfigItem above it gives its keyName (how it's saved), its name and
 * description (what you see), and the body, like return true;, is the default. RuneLite builds the settings
 * screen from this and saves your choices per player.
 * WHY: A few simple switches, so people can keep the parts they like.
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
	 * WHAT: The quest complete ceremony: golden light, sparkles and the quest's name rising over you.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: Finishing a quest is a big moment; this makes it feel like one.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "ceremony", name = "Quest complete ceremony", description = "Golden light, sparkles and the quest's name rising over you when you finish a quest", position = 0)
	default boolean ceremony()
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
	@ConfigItem(keyName = "rewardFlight", name = "Rewards fly to you", description = "Reward items float down out of the light and into your pack", position = 1)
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
	@ConfigItem(keyName = "xpPops", name = "XP pops", description = "Quest XP rises over you, like +1,350 Cooking XP", position = 5)
	default boolean xpPops()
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
	@ConfigItem(keyName = "milestoneMessages", name = "Milestone messages", description = "A chat message when you reach a quest point milestone, such as unlocking the Champions' Guild", position = 2)
	default boolean milestoneMessages()
	{
		return true;
	}

	/**
	 * WHAT: Shows the Immersive Questing panel in RuneLite's sidebar.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: The panel has the Preview, Report bug and Suggest buttons, but some people like a tidy sidebar.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "showPanel", name = "Sidebar panel", description = "Show the Immersive Questing panel, with Preview, Report bug and Suggest buttons", position = 4)
	default boolean showPanel()
	{
		return true;
	}

	/**
	 * WHAT: How big every effect is, from 25% to 300%. It's a slider in the sidebar panel.
	 * FUNCTION: RuneLite calls this to read what you picked. return 100; is the default. The @Range keeps it between
	 * MIN_EFFECT_SIZE and MAX_EFFECT_SIZE, and the plugin multiplies every glow and burst by it.
	 * WHY: Some like a huge celebration, some like it quiet; this lets anyone tune it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice, in percent
	 * THROWS: Nothing.
	 */
	@Range(min = MIN_EFFECT_SIZE, max = MAX_EFFECT_SIZE)
	@Units(Units.PERCENT)
	@ConfigItem(keyName = "effectSize", name = "Effect size", description = "How big every effect is, from 25% to 300%. Also a slider in the sidebar panel.", position = 3)
	default int effectSize()
	{
		return 100;
	}

	/**
	 * WHAT: Bigger quests get a bigger ceremony.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: A one-point quest and Dragon Slayer shouldn't feel the same; the Quest cape gets the biggest of all.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "scaleWithQuest", name = "Scale with the quest", description = "Quests that give more quest points get a bigger ceremony, and the Quest cape the biggest", position = 6)
	default boolean scaleWithQuest()
	{
		return true;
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
	@ConfigItem(keyName = "groundRings", name = "Ground rings", description = "The ring that spreads across the ground around you. Turn off to hide it; everything else still plays.", position = 7)
	default boolean groundRings()
	{
		return true;
	}
}
