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

/** One model of a story and its place on the pages. */
final class StoryPiece
{
	/** Which model it is. */
	final StoryPart part;
	/** What it looks like. */
	final GameShape shape;
	/** How far across the pages it stands. */
	final double across;
	/** How far up the pages it stands. */
	final double up;
	/** How tall it stands. */
	final double tall;
	/** How far it's turned, in radians. */
	final double turn;
	/** Its picture, or null while that's still being painted. */
	private Figure figure;

	/** Puts a model on the pages. */
	StoryPiece(StoryPart part, GameShape shape, double across, double up, double tall, double turn)
	{
		this.part = Checks.notNull(part, "part");
		this.shape = Checks.notNull(shape, "shape");
		this.across = across;
		this.up = up;
		this.tall = tall;
		this.turn = turn;
	}

	/** Paints its picture. */
	void paint()
	{
		figure = new Figure(shape, turn);
	}

	/** Its picture, or null while that's still being painted. */
	Figure getFigure()
	{
		return figure;
	}

	/** How big one of the model's own units is on the pages. */
	double scale()
	{
		return tall / shape.looksHigh();
	}

	/** Where a spot of the model is on the pages: across, up the page and off the page. */
	Vec spot(Vec at)
	{
		double cos = Math.cos(turn);
		double sin = Math.sin(turn);
		return new Vec(across + (at.x * cos - at.y * sin) * scale(), up + (at.x * sin + at.y * cos) * scale(),
			at.z * scale());
	}
}
