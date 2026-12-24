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

/** How far down the camera looks. */
final class Camera
{
	/** The height that looks the same from everywhere. */
	static final double LEVEL_HEIGHT = 200;
	/** How much of the height you see from the angle the show was made for. */
	static final double USUAL_SHARE = 0.83;
	/** Straight from above you'd see nothing of it. It's never less than this. */
	static final double LEAST_SHARE = 0.01;
	/** The most that heights are stretched. */
	static final double MOST_STRETCH = 2.2;

	/** How far down it looks until the game has said, in radians. */
	static final double FIRST_PITCH = 0.6;

	/** How far down it looks, in radians. */
	private double pitch = FIRST_PITCH;

	/** Notes how far down it looks, in radians. */
	void setPitch(double pitch)
	{
		this.pitch = Double.isFinite(pitch) ? pitch : 0;
	}

	/** How far the book leans towards you, so you always look at it from the same angle. */
	double tilt()
	{
		return Figure.LOOK_ANGLE - pitch;
	}

	/** How much of a height you see from here. */
	double upShare()
	{
		return Math.max(LEAST_SHARE, Math.cos(pitch));
	}

	/** Heights over your head look squashed from high up, so they're stretched to match. */
	double above(double height)
	{
		return LEVEL_HEIGHT + (height - LEVEL_HEIGHT) * Math.min(MOST_STRETCH, USUAL_SHARE / upShare());
	}
}
