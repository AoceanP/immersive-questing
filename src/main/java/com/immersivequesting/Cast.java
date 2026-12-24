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
import java.util.Collections;
import java.util.List;

/** The models of one story, ready to stand on the pages. They come in bit by bit while they're being made ready. */
final class Cast
{
	/** The story. */
	final Story story;
	/** Its pieces, or null while they have no place yet. */
	private List<StoryPiece> pieces;
	/** The star turned to light, or null while it's not there. */
	private GoldenFigure golden;
	/** The colour of that light. */
	private int goldenRgb;

	/** Starts empty. */
	Cast(Story story)
	{
		this.story = Checks.notNull(story, "story");
	}

	/** Whether every piece has its place. */
	boolean isLaid()
	{
		return pieces != null;
	}

	/** Its pieces, the star first. */
	List<StoryPiece> getPieces()
	{
		return pieces == null ? Collections.emptyList() : pieces;
	}

	/** Gives every piece its place. */
	void setPieces(List<StoryPiece> laid)
	{
		pieces = Collections.unmodifiableList(Checks.notNull(laid, "laid"));
	}

	/** The star turned to light, or null while it's not there. */
	GoldenFigure getGolden()
	{
		return golden;
	}

	/** Turns the star to light of some colour. If the star itself couldn't be loaded, no one takes its place. */
	void light(int rgb)
	{
		boolean there = !getPieces().isEmpty() && getPieces().get(0).part == story.parts.get(0);
		Figure star = there ? getPieces().get(0).getFigure() : null;
		if (star != null && (golden == null || goldenRgb != rgb))
		{
			GoldenFigure lit = new GoldenFigure(star, rgb);
			golden = lit.isPainted() ? lit : null;
			goldenRgb = rgb;
		}
	}
}
