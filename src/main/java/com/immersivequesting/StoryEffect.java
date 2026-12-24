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

/** The little show that plays on the pages of a story, and the colour of its book. */
enum StoryEffect
{
	/** Steam from the pots. */
	KITCHEN(0x9A4A32),
	/** Coloured scraps, as at a feast. */
	BANNERS(0x35507E),
	/** Breaths of fire from the story's star. */
	FIRE(0x7A2A24),
	/** Glowing embers. */
	EMBERS(0x8A3A24),
	/** Splashes of water. */
	WATER(0x2F6478),
	/** Green mist. */
	MIST(0x3F5A48),
	/** Purple mist. */
	DARK(0x4A3560),
	/** Falling leaves. */
	LEAVES(0x3F6A38),
	/** Falling petals. */
	PETALS(0x7A4A62),
	/** Sand on the wind. */
	SAND(0x9A6A2E),
	/** Falling snow. */
	SNOW(0x4C6A80),
	/** Pale blue lights. */
	CRYSTAL(0x357A7A),
	/** Blue and purple lights. */
	MAGIC(0x45488E),
	/** Shots from the cannon. */
	CANNON(0x5A4A3E),
	/** Dust in the air. */
	DUST(0x6A5236),
	/** The lightning that woke Fenkenstrain's creature. */
	STORM(0x46506A),
	/** Blue and green tears. */
	TEARS(0x2E5A7A),
	/** Moonlight. */
	MOONS(0x39406E),
	/** Red mist. */
	BLOOD(0x6E1F28),
	/** The Quest cape's own show. */
	CAPE(0x2E4C8C),
	/** Nothing but the open book, for a quest this version doesn't know. */
	PLAIN(0x6A3A28);

	/** The colour of the book. */
	final int coverRgb;

	/** Holds the colour. */
	StoryEffect(int coverRgb)
	{
		this.coverRgb = coverRgb;
	}
}
