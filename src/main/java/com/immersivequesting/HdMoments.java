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

/** The small moments: a reward that comes to you, an XP lamp and an XP book. */
final class HdMoments
{
	/** How long a lamp's moment lasts before its words show, in seconds. */
	static final double LAMP_WORDS_AT = 1.42;
	/** How long the lamp's words show, in seconds. */
	static final double LAMP_WORDS_SECONDS = 1.7;
	/** How long an XP book's moment lasts before its words show, in seconds. */
	static final double TOME_WORDS_AT = 1.6;
	/** How long the book's words show, in seconds. */
	static final double TOME_WORDS_SECONDS = 1.5;
	/** The colour of a small XP book. */
	static final int TOME_RGB = 0x6A3A28;
	/** How high a small XP book floats. */
	static final double TOME_HEIGHT = 288.7;
	/** How big it is, next to a ceremony's. */
	static final double TOME_SIZE = 0.6;
	/** How long it's there, in seconds. */
	static final double TOME_SECONDS = 2.7;
	/** How high your heart is, where the light goes in. */
	static final double HEART_HEIGHT = 118;

	/** The building blocks. */
	private final HdBits bits;
	/** Sparks. */
	private final PageBits pages;
	/** Shows the rewards. */
	private final ItemShow items;
	/** Where you are. */
	private final You you;
	/** Which way the camera looks. */
	private final Camera camera;

	/** Joins the parts together. */
	HdMoments(HdBits bits, PageBits pages, ItemShow items, You you, Camera camera)
	{
		this.bits = Checks.notNull(bits, "bits");
		this.pages = Checks.notNull(pages, "pages");
		this.items = Checks.notNull(items, "items");
		this.you = Checks.notNull(you, "you");
		this.camera = Checks.notNull(camera, "camera");
	}

	/** A reward slips out from under the pages, swings round and glides into your hands. */
	void reward(int itemId, double side, double wide, int rgb)
	{
		RewardPath path = new RewardPath(bits, you, side);
		double push = Words.inside(wide, 0.5, 1.5);
		bits.flash(new Vec(you.getX(), you.getY(), RewardPath.START_HEIGHT), 0.35, 18 * push, 1, rgb);
		bits.light(new RideLight(bits, path, 0, RewardPath.FLIGHT_SECONDS, rgb));
		if (items.show(itemId, path, RewardPath.FLIGHT_SECONDS))
		{
			bits.light(new ItemGlow(path, RewardPath.FLIGHT_SECONDS, rgb));
		}
		bits.after(RewardPath.FLIGHT_SECONDS - 0.04, () ->
		{
			Vec hands = new Vec(you.getX(), you.getY(), RewardPath.END_HEIGHT);
			bits.flash(hands, 0.3, 17 * push, 1, rgb);
			pages.ball(8 * push, 100, 50, (speed, i) -> pages.spark(hands, speed, rgb));
		});
	}

	/** A curl of golden smoke winds out of a lamp and round you. */
	void lamp(double wide, int rgb)
	{
		double push = Words.inside(wide, 0.5, 1.5);
		bits.glow(you.getX(), you.getY(), 105 * wide, 2.2, 0.5, PoolLight.Shape.STEADY, rgb);
		bits.ring(you.getX(), you.getY(), 14 * wide, 95 * wide, 0.9, 0.6, 1.5, rgb);
		bits.flash(new Vec(you.getX(), you.getY(), 96), 0.4, 20 * push, 1, rgb);
		bits.light(new GenieLight(you, 0, 58 * Math.min(1.3, push), rgb));
		bits.light(new GenieLight(you, Math.PI, 58 * Math.min(1.3, push), HdBits.paler(rgb, 0.45)));
		bits.during(1.2, 20 * push, i ->
		{
			double curl = bits.between(-2, 2);
			bits.mote(new Vec(you.getX() + bits.between(-50, 50), you.getY() + bits.between(-50, 50),
				bits.between(5, 60)), new Vec(0, 0, bits.between(40, 90)), 0, 0, new Range(0.8, 1.3), 1.7,
				HdBits.paler(rgb, 0.3), 8).look(look -> look.curl = curl);
		});
		bits.after(1.4, () ->
		{
			Vec top = new Vec(you.getX(), you.getY(), GenieLight.END_HEIGHT);
			bits.flash(top, 0.45, 27 * push, 1, rgb);
			pages.ball(22 * push, 135, 20, (speed, i) -> pages.spark(top, speed, rgb));
		});
	}

	/** A small book opens, and its letters pour down into you. */
	void tome(double wide, int rgb)
	{
		double push = Words.inside(wide, 0.5, 1.5);
		bits.glow(you.getX(), you.getY(), 105 * wide, 2.8, 0.5, PoolLight.Shape.STEADY, rgb);
		BookLight book = new BookLight(bits, you, camera, TOME_SECONDS, TOME_SIZE
			* Math.min(HdCeremonies.BIGGEST_BOOK, push), TOME_HEIGHT, rgb, TOME_RGB);
		book.turnPages(2, 0.1);
		bits.light(book);
		bits.after(0.85, () -> bits.during(1, 26 * push, i -> bits.light(LetterLight.pouring(bits,
			book.spot(bits.between(-50, 50), bits.between(-30, 30), 4), you, HEART_HEIGHT, bits.between(8, 11),
			HdBits.paler(rgb, bits.between(0, 0.45))))));
		bits.after(TOME_WORDS_AT, () ->
		{
			bits.ring(you.getX(), you.getY(), 14 * wide, 100 * wide, 0.9, 0.65, 1.5, rgb);
			bits.flash(new Vec(you.getX(), you.getY(), HEART_HEIGHT), 0.5, 25 * push, 1, rgb);
		});
	}
}
