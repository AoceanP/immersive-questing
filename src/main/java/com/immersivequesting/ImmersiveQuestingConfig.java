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

	/**
	 * WHAT: How many particles the ceremony makes.
	 * FUNCTION: Each value has the label you see and a multiplier: 0.5, 1.0 or 1.8.
	 * WHY: Some like a big burst, some like it quiet.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Amount
	{
		SUBTLE("Subtle", 0.5), NORMAL("Normal", 1.0), LOTS("Lots", 1.8);

		private final String label;
		private final double scale;

		/**
		 * WHAT: Sets up one option.
		 * FUNCTION: It stores the values each option above is listed with.
		 * WHY: Each constant passes its own label and multiplier.
		 * PRE: scale is more than 0.
		 * POST: The option is ready to use.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Amount(String label, double scale)
		{
			this.label = label;
			this.scale = scale;
		}

		/**
		 * WHAT: How much this option scales the particles.
		 * FUNCTION: return scale; hands back the multiplier.
		 * WHY: Every burst in the ceremony is multiplied by it.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: 0.5, 1.0 or 1.8
		 * THROWS: Nothing.
		 */
		double getScale()
		{
			return scale;
		}

		/**
		 * WHAT: The text shown for this option.
		 * FUNCTION: return label; so the dropdown shows "Normal" instead of NORMAL.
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
	 * WHAT: How many particles the ceremony makes: Subtle, Normal or Lots.
	 * FUNCTION: RuneLite calls this to read what you picked. return Amount.NORMAL; is the default.
	 * WHY: Lets people dial the effect up or down.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "amount", name = "Effect amount", description = "How many particles the ceremony makes", position = 3)
	default Amount amount()
	{
		return Amount.NORMAL;
	}
}
