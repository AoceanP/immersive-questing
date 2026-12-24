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
import com.immersivequesting.kit.hd.HdKind;
import com.immersivequesting.kit.paint.Colours;
import com.immersivequesting.kit.paint.Ramp;
import com.immersivequesting.kit.particles.Particles;

/** The storybook ceremony in each of its three styles. */
final class HdCeremonies
{
	/** How high the book floats at each step. */
	private static final double[] BOOK_HEIGHTS =
	{
		294, 300, 306, 312, 318
	};
	/** How big the book is at each step. */
	private static final double[] BOOK_SIZES =
	{
		0.98, 1.12, 1.24, 1.38, 1.42
	};
	/** How long the ceremony lasts at each step, in seconds. */
	private static final double[] SHOW_LENGTHS =
	{
		4, 4.6, 5.3, 6.1, 8.6
	};
	/** How many quills fly up at each step. */
	private static final int[] QUILL_COUNTS =
	{
		3, 4, 5, 7, 9
	};
	/** The biggest the size setting makes the book, so its story always fits on the screen. */
	static final double BIGGEST_BOOK = 1.35;
	/** How long a ceremony with rewards lasts at least, in seconds. */
	static final double GIFT_SECONDS = 5.6;
	/** How long before the end the story lies down, in seconds. */
	static final double FOLD_SECONDS = 1.05;
	/** When the open book throws out its light, in seconds. */
	static final double REVEAL_AT = 0.78;
	/** When the first quill flies up, in seconds. */
	static final double QUILLS_FROM = 1;
	/** How long after one quill the next flies up, in seconds. */
	static final double QUILL_GAP = 0.26;
	/** How long a quill flies, in seconds. */
	static final double QUILL_SECONDS = 0.5;
	/** How long the ceremony goes on after the last quill, in seconds. */
	static final double AFTER_QUILLS = 4.3;
	/** The stories the Quest cape's book flies through. */
	private static final String[] FLIGHT_STORIES =
	{
		"Dragon Slayer II", "Cabin Fever", "Desert Treasure I", "The Fremennik Isles"
	};
	/** How many models of each of those jump up. */
	static final int FLIGHT_MODELS = 3;

	/** A book that's playing, and when its story is up. */
	private static final class Opened
	{
		/** The book. */
		private final BookLight book;
		/** Its story's models. */
		private final Cast cast;
		/** When the story stands up, in seconds. */
		private final double up;
		/** When it lies down, in seconds. */
		private final double end;

		/** Holds the facts. */
		private Opened(BookLight book, Cast cast, double up, double end)
		{
			this.book = book;
			this.cast = cast;
			this.up = up;
			this.end = end;
		}
	}

	/** The building blocks. */
	private final HdBits bits;
	/** Sparks and scraps. */
	private final PageBits pages;
	/** The little shows on the pages. */
	private final StoryEffects effects;
	/** Makes the stories ready. */
	private final StoryStore store;
	/** Where you are. */
	private final You you;
	/** Which way the camera looks. */
	private final Camera camera;

	/** Joins the parts together. */
	HdCeremonies(HdBits bits, PageBits pages, StoryStore store, You you, Camera camera)
	{
		this.bits = Checks.notNull(bits, "bits");
		this.pages = Checks.notNull(pages, "pages");
		this.store = Checks.notNull(store, "store");
		this.you = Checks.notNull(you, "you");
		this.camera = Checks.notNull(camera, "camera");
		effects = new StoryEffects(bits, pages);
	}

	/** How long a ceremony lasts, in seconds. */
	static double seconds(ImmersiveQuestingConfig.EffectStyle style, int step, boolean gifts)
	{
		double time = SHOW_LENGTHS[step];
		if (style == ImmersiveQuestingConfig.EffectStyle.STARFALL)
		{
			time += 0.7;
		}
		if (style == ImmersiveQuestingConfig.EffectStyle.FIREWORKS)
		{
			time = lastQuill(step) + AFTER_QUILLS;
		}
		return gifts ? Math.max(time, GIFT_SECONDS) : time;
	}

	/** When the last and biggest quill flies up, in seconds. */
	private static double lastQuill(int step)
	{
		return QUILLS_FROM + QUILL_COUNTS[step] * QUILL_GAP + 0.2;
	}

	/** Plays one in a style. */
	void play(ImmersiveQuestingConfig.EffectStyle style, QuestScene scene, double time)
	{
		frame(scene, time);
		switch (style)
		{
			case FIREWORKS:
				fireworks(scene, time);
				break;
			case STARFALL:
				starfall(scene, time);
				break;
			default:
				classic(scene, time);
				break;
		}
	}

	/** Gold gathers over you, and at the end the book drops into you as light. */
	private void frame(QuestScene scene, double time)
	{
		int rgb = scene.rgb;
		bits.glow(you.getX(), you.getY(), 165 * scene.reach(), time, 0.36, PoolLight.Shape.STEADY, rgb);
		Vec middle = new Vec(you.getX(), you.getY(), camera.above(BOOK_HEIGHTS[scene.step]));
		long lights = Math.round(12 * scene.amount());
		for (int i = 0; i < lights; i++)
		{
			double angle = i * Particles.FULL_CIRCLE / lights;
			int shade = HdBits.paler(rgb, i % 3 * 0.25);
			bits.after(bits.between(0, 0.12), () -> bits.light(new GatherLight(middle, angle, bits.between(80, 130),
				middle.z + bits.between(-110, 80), bits.between(0.3, 0.42), shade)));
		}
		bits.after(time - 0.06, () ->
		{
			Vec heart = new Vec(you.getX(), you.getY(), 125);
			bits.flash(heart, 0.45, 34 * scene.push(), 1, rgb);
			bits.glow(heart.x, heart.y, 150 * scene.reach(), 1, 0.65, PoolLight.Shape.FALL, rgb);
			bits.ring(heart.x, heart.y, 18 * scene.reach(), 150 * scene.reach(), 0.9, 0.7, 1.8, rgb);
			pages.ball(20 * scene.amount(), 130, 60, (speed, i) ->
			{
				if (i % 3 == 0)
				{
					pages.spark(heart, speed, rgb);
				}
				else
				{
					bits.mote(heart, speed, 40, 1.6, new Range(0.8, 1.4), 1.9, HdBits.paler(rgb, i % 4 * 0.2), 9);
				}
			});
		});
	}

	/** Opens the book. Its story stands up at from, or once its pages have turned if that's below 0. */
	private Opened open(QuestScene scene, double time, double share, double gap, double letters, double from)
	{
		int step = scene.step;
		boolean cape = step == QuestScene.CAPE_STEP;
		double size = BOOK_SIZES[step] * share * Math.min(BIGGEST_BOOK, scene.gentle());
		double height = BOOK_HEIGHTS[step] + 14 * (size - 1) + 30 * Math.max(0, size - BOOK_SIZES[step]);
		BookLight book = new BookLight(bits, you, camera, time, size, height, scene.rgb, scene.story.effect.coverRgb);
		int turns = cape ? 15 : 2 + step;
		double turnGap = cape ? 0.13 : 0.1;
		book.turnPages(turns, turnGap);
		book.letters(letters * (0.7 + 0.3 * step));
		double up = BookLight.OPENS_AT + BookLight.TURN_SECONDS + (turns - 1) * turnGap;
		double end = time - FOLD_SECONDS;
		Cast cast = store.cast(scene.story, scene.story.parts.size());
		book.show(cast, from < 0 ? up : from, gap, end);
		bits.light(book);
		return new Opened(book, cast, up, end);
	}

	/** The moment the book is open: light, a ring, sparks and pages thrown out to the sides. */
	private void reveal(QuestScene scene, Vec at, double share, double amount, int loose)
	{
		int rgb = scene.rgb;
		double push = scene.push() * share;
		double reach = scene.reach() * share;
		bits.flash(at, 0.4, 32 * push, 0.7, rgb);
		bits.ring(you.getX(), you.getY(), 24 * reach, 205 * reach, 1, 0.85, 2.2, HdBits.paler(rgb, 0.35));
		bits.glow(you.getX(), you.getY(), 160 * reach, 1, 0.5, PoolLight.Shape.FALL, rgb);
		pages.ball(26 * scene.amount() * amount, 190 * push, 40, (speed, i) -> pages.spark(at, speed, rgb));
		int count = 2 + (int) Math.round(loose * 1.5);
		for (int i = 0; i < count; i++)
		{
			int side = i % 2 == 0 ? -1 : 1;
			Vec speed = pages.push(side * bits.between(210, 420) * push, bits.between(-60, 160), bits.between(60, 190));
			pages.loosePage(bits.beside(at.x, at.y, at.z + 10, side * 50, 0), speed, 3.4);
		}
	}

	/** The book opens, and its story stands up. */
	private void classic(QuestScene scene, double time)
	{
		int step = scene.step;
		int rgb = scene.rgb;
		Opened opened = open(scene, time, 1, 0.09, 11, -1);
		BookLight book = opened.book;
		double up = opened.up;
		double end = opened.end;
		if (step == QuestScene.CAPE_STEP)
		{
			flight(book);
		}
		bits.after(REVEAL_AT, () -> reveal(scene, book.spot(0, 0, 14), 1, 1, step));
		live(scene, opened, up + 0.35, 0.6);
		bits.after(up + 0.1, () -> bits.during(end - up, 5 + step * 5, i -> bits.glint(book.spot(bits.between(-80, 80),
			bits.between(-30, 40), bits.between(20, 100)), bits.between(0.5, 0.9), bits.between(5, 9),
			bits.between(-1, 1), HdBits.paler(rgb, 0.6))));
		if (step >= QuestScene.BIG_STEP)
		{
			bits.after(up + 0.9, () -> reveal(scene, book.spot(0, 0, 40), 1.1, 0.7, 1));
		}
		if (step == QuestScene.CAPE_STEP)
		{
			bits.after(up + 0.6, () -> halo(scene, end - up - 0.4));
			bits.after(up + 1.9, () -> reveal(scene, book.spot(0, 0, 40), 1.15, 0.6, 1));
		}
	}

	/** Lights circle the Quest cape's book. */
	private void halo(QuestScene scene, double seconds)
	{
		double reach = 125 * Math.min(BIGGEST_BOOK, scene.gentle());
		for (int i = 0; i < 5; i++)
		{
			bits.light(new HaloLight(you, camera.above(345), i * Particles.FULL_CIRCLE / 5,
				i % 2 * HaloLight.OTHER_LEAN, reach, seconds, HdBits.paler(scene.rgb, 0.45)));
		}
	}

	/** The Quest cape flies through other stories first. Each one jumps up for a blink. */
	private void flight(BookLight book)
	{
		for (int i = 0; i < FLIGHT_STORIES.length; i++)
		{
			double start = BookLight.OPENS_AT + BookLight.TURN_SECONDS + i * 0.46;
			book.show(store.cast(store.getStories().find(FLIGHT_STORIES[i]), FLIGHT_MODELS), start, 0.03, start + 0.34);
		}
	}

	/** Plays the story's little show while the book is open. */
	private void live(QuestScene scene, Opened opened, double from, double shorter)
	{
		bits.after(from, () -> effects.play(opened.book, opened.cast, Math.min(1.7, scene.amount()),
			Math.max(0.6, opened.end - opened.up - shorter), scene.rgb));
	}

	/** Quills fly up and burst into paper and sparks. The last one draws the star of the story in the sky. */
	private void fireworks(QuestScene scene, double time)
	{
		double last = lastQuill(scene.step);
		Opened opened = open(scene, time, 0.82, 0.05, 12, last + 2);
		store.light(opened.cast, scene.rgb);
		bits.after(REVEAL_AT, () -> reveal(scene, opened.book.spot(0, 0, 14), 0.8, 0.5, 0));
		for (int i = 0; i < QUILL_COUNTS[scene.step]; i++)
		{
			int side = i % 2 == 0 ? -1 : 1;
			bits.after(QUILLS_FROM + i * QUILL_GAP, () -> quill(scene, opened.book, side * bits.between(105, 160)
				* Math.min(1.1, scene.push()), bits.between(270, 385), bits.between(0.72, 0.95), false, opened.cast));
		}
		bits.after(last, () -> quill(scene, opened.book, 0, 410, 1.15, true, opened.cast));
	}

	/** Sends up one quill, which bursts. */
	private void quill(QuestScene scene, BookLight book, double side, double height, double power, boolean draws,
		Cast cast)
	{
		int rgb = scene.rgb;
		Vec from = book.spot(Words.inside(side / 200 + 0.5, 0, 1) * 60 - 30, 0, 10);
		Vec to = bits.beside(you.getX(), you.getY(), camera.above(height), side, 0);
		bits.flash(from, 0.25, 12, 1, rgb);
		bits.light(new QuillLight(bits, from, to, QUILL_SECONDS, rgb));
		bits.after(QUILL_SECONDS - 0.01, () ->
		{
			bits.flash(to, 0.35, 28 * power, 1, HdBits.paler(rgb, 0.3));
			bits.glow(to.x, to.y, 110 * power, 0.7, 0.5, PoolLight.Shape.FALL, rgb);
			if (draws)
			{
				sign(scene, to, cast);
			}
			else
			{
				shell(scene, to, power);
			}
		});
	}

	/** One burst of sparks and paper. */
	private void shell(QuestScene scene, Vec at, double power)
	{
		int rgb = scene.rgb;
		Ramp cooling = new Ramp(Colours.WHITE_RGB).then(0.22, HdBits.paler(rgb, 0.45)).then(0.6, rgb)
			.then(1, Colours.shade(rgb, 0.4));
		pages.ball(30 * power, 185 * power, 14, (speed, i) -> bits.add(HdKind.SPARK, at, speed, bits.between(0.8, 1.2),
			1.9, rgb).air(110, 1.9).look(look -> look.ramp = cooling));
		pages.ball(16 * power, 150 * power, 20, (speed, i) -> pages.scrap(at, speed, rgb,
			scene.story.effect.coverRgb));
	}

	/** Draws the star of the story in the sky. A story without one bursts like the others. */
	private void sign(QuestScene scene, Vec at, Cast cast)
	{
		bits.ring(you.getX(), you.getY(), 24 * scene.reach(), 210 * scene.reach(), 1, 0.85, 2.2,
			HdBits.paler(scene.rgb, 0.35));
		GoldenFigure golden = cast.getGolden();
		if (golden == null)
		{
			shell(scene, at, 1.15);
			return;
		}
		double radius = 46 * Math.min(1.1, scene.push());
		bits.light(new SignLight(golden, at, radius, scene.rgb));
		for (Vec spot : golden.edge)
		{
			bits.light(new ShapeLight(bits, at, spot.x * radius, spot.z * radius, bits.anyAngle(), scene.rgb));
		}
		pages.ball(22 * scene.amount(), 210, 10, (speed, i) -> pages.scrap(at, speed, scene.rgb,
			scene.story.effect.coverRgb));
	}

	/** A star falls for every model, and the model stands up where it lands. */
	private void starfall(QuestScene scene, double time)
	{
		int rgb = scene.rgb;
		int step = scene.step;
		Opened opened = open(scene, time, 1, 0.2, 11, -1);
		BookLight book = opened.book;
		bits.after(REVEAL_AT, () -> reveal(scene, book.spot(0, 0, 14), 0.85, 0.4, 0));
		book.announce(one ->
		{
			Vec land = book.spot(one.piece.across, one.piece.up, 6);
			Vec from = bits.beside(land.x, land.y, land.z + 175, -110, 0);
			bits.light(FallingStar.toBook(bits, from, land, 0.45, 9, rgb));
			bits.after(0.44, () ->
			{
				bits.flash(land, 0.35, 17, 1, rgb);
				pages.ball(7, 95, 60, (speed, i) -> pages.spark(land, speed, rgb));
			});
		});
		bits.during(time - 1.7, 8 + step * 6, i ->
		{
			double reach = (0.55 + 0.45 * (i * 7 % 10) / 10) * 165 * scene.reach();
			double landX = you.getX() + Math.cos(i * PageBits.GOLDEN_TURN) * reach;
			double landY = you.getY() + Math.sin(i * PageBits.GOLDEN_TURN) * reach;
			Vec from = bits.beside(landX, landY, bits.between(340, 410), -120, 0);
			bits.light(FallingStar.toGround(bits, from, landX, landY, bits.between(0.75, 1), bits.between(5, 8), rgb));
		});
		bits.during(time - 2, 3 + step * 2, i -> pages.loosePage(new Vec(you.getX() + bits.between(-120, 120)
			* scene.push(), you.getY() + bits.between(-90, 90) * scene.push(), bits.between(300, 360)),
			new Vec(0, 0, -30), 3.8));
		live(scene, opened, opened.up + 0.8, 1);
	}
}
