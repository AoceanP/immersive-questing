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
import com.immersivequesting.kit.hd.HdEffects;
import com.immersivequesting.kit.paint.HdPainter;
import com.immersivequesting.kit.paint.Projector;
import com.immersivequesting.kit.particles.Particles;
import com.immersivequesting.kit.props.Props;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.function.DoubleSupplier;
import java.util.function.IntFunction;
import net.runelite.api.Client;

/** The whole HD look: it starts the shows, moves everything on each frame and draws it. */
final class HdShow
{
	/** When the title pops in, in seconds. */
	static final double TITLE_AFTER = 0.75;
	/** How much shorter the title shows than the ceremony, in seconds. */
	static final double TITLE_SHORTER = 1;
	/** When the first reward slips out of the book, in seconds. */
	static final double REWARDS_FROM = 1.45;
	/** How long after one reward the next comes, in seconds. */
	static final double REWARD_GAP = 0.4;
	/** When the first XP is listed, in seconds. */
	static final double XP_FROM = 3.6;
	/** How long after one kind of XP the next is listed, in seconds. */
	static final double XP_GAP = 0.22;
	/** A reward on its own swings this far, next to the furthest. */
	static final double LONE_SWING = 0.55;
	/** Rewards swing this far, one after another. */
	private static final double[] SWING_SIDES =
	{
		-LONE_SWING, LONE_SWING, -1, 1, -0.75, 0.75
	};

	/** Where you are. */
	private final You you = new You();
	/** Which way the camera looks. */
	private final Camera camera = new Camera();
	/** What happens a moment from now. */
	private final Cues cues = new Cues();
	/** The lights Questing draws itself. */
	private final Lights lights = new Lights();
	/** The words. */
	private final Words words = new Words(you, camera);
	/** The particles. */
	private final HdEffects hd;
	/** The ceremonies. */
	private final HdCeremonies ceremonies;
	/** The rewards, lamps and books. */
	private final HdMoments moments;
	/** Shows the rewards. */
	private final ItemShow items;
	/** Makes the stories ready. */
	private final StoryStore store;
	/** How long ago the last ceremony began, in seconds. */
	private double sinceStart = Double.MAX_VALUE;
	/** How long that ceremony lasts, in seconds. */
	private double length;
	/** When its first reward comes, and when its first XP is listed, in seconds. */
	private double rewardsFrom;
	private double xpFrom;
	/** The quest's name, or null while it isn't known. */
	private String questName;
	/** How many rewards have come since then. */
	private int rewardCount;
	/** How many kinds of XP have been listed since then. */
	private int xpCount;

	/** Joins every part together. */
	HdShow(Projector projector, Client client, Props props, DoubleSupplier clock)
	{
		hd = new HdEffects(new HdPainter(Checks.notNull(projector, "projector")));
		store = new StoryStore(client);
		items = new ItemShow(props, new CentredModels(client), clock);
		HdBits bits = new HdBits(hd, lights, cues);
		PageBits pages = new PageBits(bits);
		ceremonies = new HdCeremonies(bits, pages, store, you, camera);
		moments = new HdMoments(bits, pages, items, you, camera);
	}

	/** Every quest's story. */
	Stories getStories()
	{
		return store.getStories();
	}

	/** Celebrates a quest. It takes the place of whatever is playing, so two never overlap. */
	void ceremony(QuestScene scene, ImmersiveQuestingConfig.EffectStyle style, String title, String quest,
		boolean gifts)
	{
		Checks.notNull(scene, "scene");
		ImmersiveQuestingConfig.EffectStyle shown = style == null ? ImmersiveQuestingConfig.EffectStyle.CLASSIC : style;
		begin(REWARDS_FROM, XP_FROM);
		questName = quest;
		length = HdCeremonies.seconds(shown, scene.step, gifts);
		ceremonies.play(shown, scene, length);
		cues.after(TITLE_AFTER, () -> words.show(title, questName, length - TITLE_SHORTER, scene.rgb));
	}

	/** Gets ready for the rewards of a quest without its ceremony. */
	void giftsOnly()
	{
		begin(0, 0);
	}

	/** Stops everything and starts counting from here. */
	private void begin(double rewards, double xp)
	{
		clear();
		sinceStart = 0;
		rewardCount = 0;
		xpCount = 0;
		rewardsFrom = rewards;
		xpFrom = xp;
	}

	/** Writes a quest's name that came late. */
	void nameQuest(String quest)
	{
		questName = quest;
		if (isCelebrating() && words.getTitle() != null)
		{
			words.write(quest);
		}
	}

	/** Whether a ceremony is playing. */
	boolean isCelebrating()
	{
		return sinceStart < length;
	}

	/** Sends you a reward, after the ones already on their way. */
	void reward(int itemId, String text, double wide, int rgb)
	{
		double side = SWING_SIDES[rewardCount % SWING_SIDES.length];
		double wait = Math.max(0, rewardsFrom + rewardCount * REWARD_GAP - sinceStart);
		rewardCount++;
		cues.after(wait, () -> moments.reward(itemId, side, wide, rgb));
		cues.after(wait + RewardPath.FLIGHT_SECONDS, () -> words.list(text, itemId, rgb));
	}

	/** Lists some XP, after the first few rewards. */
	void xp(String text, int rgb)
	{
		double wait = Math.max(0, xpFrom + xpCount * XP_GAP - sinceStart);
		xpCount++;
		cues.after(wait, () -> words.list(text, 0, rgb));
	}

	/** Plays an XP lamp or an XP book. During a ceremony only its words are listed. */
	void lamp(boolean book, String text, double wide, int rgb)
	{
		if (isCelebrating())
		{
			words.list(text, 0, rgb);
			return;
		}
		clear();
		if (book)
		{
			moments.tome(wide, rgb);
		}
		else
		{
			moments.lamp(wide, rgb);
		}
		cues.after(book ? HdMoments.TOME_WORDS_AT : HdMoments.LAMP_WORDS_AT, () -> words.show(text, null,
			book ? HdMoments.TOME_WORDS_SECONDS : HdMoments.LAMP_WORDS_SECONDS, rgb));
	}

	/** Notes where you are. */
	void moveYou(double x, double y)
	{
		you.moveTo(x, y);
	}

	/** Notes the floor you're on. */
	void setPlane(int plane)
	{
		items.setPlane(plane);
	}

	/** Notes which way the camera is turned and how far down it looks, in radians. */
	void setCamera(double angle, double pitch)
	{
		hd.getPainter().setCameraSide(Math.cos(angle), Math.sin(angle));
		camera.setPitch(pitch);
	}

	/** Turns the rings on the ground on or off. */
	void setRings(boolean shown)
	{
		hd.getParticles().setRings(shown);
		if (!shown)
		{
			hd.getParticles().getLive().stream().filter(p -> p.kind.isRing()).forEach(p -> p.endSoon(0));
		}
	}

	/** Moves everything on by one frame. */
	void update(double dt)
	{
		double step = dt > 0 ? Math.min(dt, Particles.MAX_STEP) : 0;
		sinceStart += step;
		store.step();
		cues.update(dt);
		hd.update(dt);
		lights.update(dt);
		words.update(dt);
	}

	/** Draws the light: what's on the ground first, then what's in the air. */
	void drawLight(Graphics2D g)
	{
		lights.drawGround(g, hd.getPainter());
		lights.drawAir(g, hd.getPainter());
		hd.draw(g);
	}

	/** Draws the words. */
	void drawWords(Graphics2D g, Font font, IntFunction<BufferedImage> icons, Rectangle game)
	{
		words.draw(g, hd.getPainter(), font, icons, game);
	}

	/** Whether nothing is playing. */
	boolean isQuiet()
	{
		return cues.count() == 0 && lights.getLive().isEmpty() && words.isQuiet()
			&& hd.getParticles().getLive().isEmpty();
	}

	/** Stops everything and takes the models away. */
	void clear()
	{
		sinceStart = Double.MAX_VALUE;
		length = 0;
		cues.clear();
		lights.clear();
		words.clear();
		hd.clear();
		items.clear();
	}

	/** Stops everything for good. */
	void shutDown()
	{
		clear();
		store.clear();
		items.shutDown();
	}

	/** The particles. */
	HdEffects getHd()
	{
		return hd;
	}

	/** The lights Questing draws itself. */
	Lights getLights()
	{
		return lights;
	}

	/** What happens a moment from now. */
	Cues getCues()
	{
		return cues;
	}

	/** The words. */
	Words getWords()
	{
		return words;
	}
}
