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

/** The little show each story plays on its open pages, such as the dragon's fire or falling snow. */
final class StoryEffects
{
	/** The scenery the lightning strikes in Creature of Fenkenstrain. */
	static final int LIGHTNING_ROD = 5177;
	/** The Dwarf multicannon. */
	static final int DWARF_CANNON = 6;
	/** The end of the cannon's barrel, on its own model. */
	private static final Vec CANNON_MOUTH = new Vec(-9, 103, 160);
	/** How much smaller the kit draws a grain of dust than the design did. */
	static final double DUST_SHARE = 0.55;
	/** The colours of falling leaves. */
	private static final int[] LEAF_COLOURS =
	{
		0x7F9A44, 0xC9A93A, 0x6F8F3A
	};
	/** The colours of falling petals. */
	private static final int[] PETAL_COLOURS =
	{
		0xF0B8C8, 0xFBE3EA, 0xE88FA8
	};
	/** The colours of sand. */
	private static final int[] SAND_COLOURS =
	{
		0xE3BE7A, 0xC99E58, 0xF2D79C
	};

	/** The building blocks. */
	private final HdBits bits;
	/** Sparks and scraps. */
	private final PageBits pages;

	/** Joins the parts together. */
	StoryEffects(HdBits bits, PageBits pages)
	{
		this.bits = Checks.notNull(bits, "bits");
		this.pages = Checks.notNull(pages, "pages");
	}

	/** Plays a story's show on a book for some seconds. amount is how much there is of it. */
	void play(BookLight book, Cast cast, double amount, double time, int rgb)
	{
		switch (cast.story.effect)
		{
			case KITCHEN:
				bits.during(time, 14 * amount, i -> bits.smoke(spot(book, -34, 34, 26, 26, 46, 46), rise(0, 26, 40),
					0.3, bits.between(0.9, 1.4), 5, 17, 0.28, 0xF4F0E4).look(look -> look.wobble = 14));
				break;
			case BANNERS:
				bits.during(time, 20 * amount, i -> pages.scrap(spot(book, -50, 50, 25, 25, 78, 78), rise(70, 40, 110),
					rgb, cast.story.effect.coverRgb));
				break;
			case FIRE:
				breatheFire(book, cast, amount, time);
				break;
			case EMBERS:
				bits.during(time, 20 * amount, i -> bits.ember(spot(book, -58, 58, -30, 30, 6, 6), rise(20, 40, 95),
					-10, 0.7, new Range(1, 1.8), 1.7, bits.pick(0xFF8A30, 0xFFB050), 8));
				break;
			case WATER:
				bits.during(time, 20 * amount, i -> bits.light(new DropLight(spot(book, -58, 58, -20, 24, 6, 6),
					rise(30, 60, 120), 330, 0.7, 1.6, 0xCFEAF4)));
				break;
			case MIST:
				fog(book, 0xB4D0BC, 15 * amount, time);
				break;
			case DARK:
				fog(book, 0x9A86B4, 14 * amount, time);
				break;
			case BLOOD:
				fog(book, 0xA04048, 12 * amount, time);
				motes(book, 10 * amount, time, 0xE04A50, 0xB02A38);
				break;
			case LEAVES:
				falling(book, HdKind.LEAF, 10 * amount, 6.4, time, LEAF_COLOURS);
				break;
			case PETALS:
				falling(book, HdKind.PETAL, 13 * amount, 4.6, time, PETAL_COLOURS);
				break;
			case SAND:
				bits.during(time, 42 * amount, i -> bits.add(HdKind.DUST, spot(book, -78, -78, -40, 40, 4, 50),
					pages.push(bits.between(110, 180), 0, bits.between(-6, 16)), bits.between(0.8, 1.2),
					bits.between(1.6, 2.6) * DUST_SHARE, bits.pick(SAND_COLOURS)).air(14, 0.4));
				break;
			case SNOW:
				bits.during(time, 22 * amount, i -> bits.light(new SnowFlake(spot(book, -76, 76, -44, 44, 108, 108),
					rise(0, -62, -38), new Drifter.Fall(0, 0, bits.between(1.4, 2.2), bits.between(10, 22)),
					bits.between(1.5, 2.1), bits.between(2.2, 3.8), bits.between(-1, 1), bits.anyAngle(), 0xBFE6FF)));
				break;
			case MAGIC:
				motes(book, 18 * amount, time, 0x7F9CFF, 0xBFD0FF, 0x9A7CF0);
				break;
			case CRYSTAL:
				motes(book, 18 * amount, time, 0x9FF0EE, 0xD8FFFA, 0x6FD0DA);
				break;
			case MOONS:
				motes(book, 18 * amount, time, 0xDDE6FF, 0xF6F2DC, 0xA9BCEB);
				break;
			case DUST:
				bits.during(time, 14 * amount, i -> bits.add(HdKind.DUST, spot(book, -60, 60, -30, 30, 4, 40),
					rise(16, 8, 26), bits.between(1, 1.6), bits.between(1.4, 2.2) * DUST_SHARE,
					bits.pick(0xE8D9B4, 0xCDB98C)).air(6, 0.8));
				break;
			case TEARS:
				bits.during(time, 22 * amount, i -> bits.light(new DropLight(spot(book, -50, 50, 30, 30, 50, 78),
					new Vec(0, 0, -10), 190, 0.8, 1.7, bits.pick(0x6FB8FF, 0x7FE0A0))));
				break;
			case STORM:
				fog(book, 0x8FA0B4, 12 * amount, time);
				bits.after(0.3, () -> strike(book, cast, rgb));
				bits.after(0.3 + time * 0.55, () -> strike(book, cast, rgb));
				break;
			case CANNON:
				bits.after(0.35, () -> shoot(book, cast, rgb));
				bits.after(0.35 + time * 0.5, () -> shoot(book, cast, rgb));
				break;
			case CAPE:
				bits.during(time, 30 * amount, i -> pages.scrap(spot(book, -60, 60, 20, 20, 90, 90), rise(80, 50, 130),
					rgb, cast.story.effect.coverRgb));
				bits.during(time, 12 * amount, i -> bits.glint(spot(book, -34, 34, -6, -6, 10, 52),
					bits.between(0.4, 0.8), bits.between(6, 11), 1, 0xFFF2B8));
				break;
			default:
				break;
		}
	}

	/** Any spot on the book: across, up the page and off the page, each from low to high. */
	private Vec spot(BookLight book, double left, double right, double near, double far, double low, double high)
	{
		return book.spot(bits.between(left, right), bits.between(near, far), bits.between(low, high));
	}

	/** Any speed up, and a little to any side. */
	private Vec rise(double side, double slow, double fast)
	{
		return new Vec(bits.between(-side, side), bits.between(-side, side), bits.between(slow, fast));
	}

	/** Mist over the pages. */
	private void fog(BookLight book, int rgb, double count, double time)
	{
		bits.during(time, count, i -> bits.smoke(spot(book, -60, 60, -30, 20, 6, 6), rise(14, 2, 8), 0,
			bits.between(1.2, 1.9), 10, 29, 0.2, rgb).look(look ->
			{
				look.fadeIn = 0.3;
				look.fadeOutFrom = 0.5;
			}));
	}

	/** Points of light that curl up from the pages. */
	private void motes(BookLight book, double count, double time, int... colours)
	{
		bits.during(time, count, i ->
		{
			double curl = bits.between(-2.5, 2.5);
			bits.mote(spot(book, -50, 50, -20, 20, 8, 50), rise(0, 20, 55), 0, 0, new Range(1, 1.6), 1.9,
				bits.pick(colours), 9).look(look -> look.curl = curl);
		});
	}

	/** Leaves or petals that flutter down over the pages. */
	private void falling(BookLight book, HdKind kind, double count, double size, double time, int... colours)
	{
		bits.during(time, count, i -> bits.leaf(kind, spot(book, -62, 62, 0, 30, 56, 84), rise(30, 8, 8), 130, 2.2,
			bits.between(2.2, 3), bits.between(size, size * 1.4), bits.pick(colours)));
	}

	/** Three breaths of fire from the star's mouth. */
	private void breatheFire(BookLight book, Cast cast, double amount, double time)
	{
		for (int breath = 0; breath < 3; breath++)
		{
			bits.after(0.25 + time * 0.35 * breath, () ->
			{
				StoryPiece star = piece(cast, cast.story.parts.get(0));
				if (star == null)
				{
					return;
				}
				Vec mouth = star.spot(star.shape.mouth());
				double right = Math.sin(star.turn);
				double deep = -Math.cos(star.turn) * 0.55;
				bits.during(0.5, 30 * amount, i ->
				{
					double fast = bits.between(90, 150);
					double tall = bits.between(6, 10);
					bits.add(HdKind.FLAME, book.spot(mouth.x, mouth.y, mouth.z), pages.push(right * fast, deep * fast,
						bits.between(-50, -5)), bits.between(0.35, 0.65), 1, Colours.WHITE_RGB).air(-70, 1.4)
						.look(look -> look.startRadius = tall);
				});
				bits.during(0.5, 18 * amount, i ->
				{
					double fast = bits.between(70, 190);
					bits.ember(book.spot(mouth.x, mouth.y, mouth.z), pages.push(right * fast, deep * fast,
						bits.between(-30, 60)), 20, 0.9, new Range(0.8, 1.6), 1.7, 0xFF8A30, 9);
				});
			});
		}
	}

	/** Lightning strikes the rod on the castle. */
	private void strike(BookLight book, Cast cast, int rgb)
	{
		StoryPiece rod = scenery(cast, LIGHTNING_ROD);
		if (rod == null)
		{
			return;
		}
		Vec top = rod.spot(new Vec(0, 0, rod.shape.high));
		Vec at = book.spot(top.x, top.y, top.z);
		bits.flash(at, 0.3, 26, 1, 0xBFD8FF);
		for (int i = 0; i < 14; i++)
		{
			pages.spark(at, rise(150, 20, 170), rgb);
		}
	}

	/** The cannon fires. */
	private void shoot(BookLight book, Cast cast, int rgb)
	{
		StoryPiece cannon = scenery(cast, DWARF_CANNON);
		if (cannon == null)
		{
			return;
		}
		Vec end = cannon.spot(CANNON_MOUTH);
		Vec at = book.spot(end.x, end.y, end.z);
		bits.flash(at, 0.22, 15, 1, 0xFFC060);
		for (int i = 0; i < 7; i++)
		{
			bits.smoke(at, pages.push(bits.between(40, 130), 0, bits.between(16, 70)), 2.4, bits.between(0.6, 1.1), 4,
				17, 0.36, 0xB8B0A6);
		}
		for (int i = 0; i < 12; i++)
		{
			pages.spark(at, pages.push(bits.between(90, 260), 0, bits.between(30, 150)), rgb);
		}
	}

	/** The piece that shows a part of the story, or null if it isn't there. */
	private static StoryPiece piece(Cast cast, StoryPart part)
	{
		return cast.getPieces().stream().filter(piece -> piece.part == part).findFirst().orElse(null);
	}

	/** The piece that shows some scenery, or null if it isn't there. */
	private static StoryPiece scenery(Cast cast, int id)
	{
		return cast.getPieces().stream()
			.filter(piece -> piece.part.kind == StoryPart.Kind.SCENERY && piece.part.id == id).findFirst().orElse(null);
	}
}
